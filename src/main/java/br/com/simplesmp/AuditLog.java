package br.com.simplesmp;

import org.bukkit.Bukkit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compact, paginated audit trail. Credentials and private message bodies are never stored. */
final class AuditLog {
    private static final int MEMORY_LIMIT = 600;
    private static final int PAGE_SIZE = 8;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
    private final SimpleSmp plugin;
    private final Path file;
    private final ArrayDeque<String> recent = new ArrayDeque<>();
    private final ArrayDeque<String> pending = new ArrayDeque<>();
    private boolean flushing;

    AuditLog(SimpleSmp plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("logs").resolve("audit.log");
        try {
            if (Files.exists(file)) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                int from = Math.max(0, lines.size() - MEMORY_LIMIT);
                for (int i = from; i < lines.size(); i++) recent.addLast(lines.get(i));
            }
        } catch (IOException ex) {
            plugin.getLogger().warning("Não foi possível carregar audit.log: " + ex.getMessage());
        }
    }

    void record(String type, String actor, String detail) {
        String line = TIME.format(LocalDateTime.now()) + " [" + type.toUpperCase(Locale.ROOT) + "] "
                + safe(actor) + ": " + safe(detail);
        synchronized (this) {
            recent.addLast(line);
            while (recent.size() > MEMORY_LIMIT) recent.removeFirst();
            pending.addLast(line);
            if (flushing) return;
            flushing = true;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::flushPending);
    }

    private void flushPending() {
        while (true) {
            List<String> batch = new ArrayList<>();
            synchronized (this) {
                while (!pending.isEmpty()) batch.add(pending.removeFirst());
                if (batch.isEmpty()) {
                    flushing = false;
                    return;
                }
            }
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, batch, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                plugin.getLogger().warning("Falha ao gravar audit.log: " + ex.getMessage());
            }
        }
    }

    synchronized List<String> page(String category, int page) {
        String filter = category.toLowerCase(Locale.ROOT);
        List<String> selected = recent.stream().filter(line -> switch (filter) {
            case "commands", "comandos" -> line.contains("[COMMAND]");
            case "security", "seguranca" -> line.contains("[SECURITY]") || line.contains("[ANTICHEAT]");
            case "chat" -> line.contains("[CHAT]");
            default -> true;
        }).toList();
        int pages = Math.max(1, (selected.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.max(1, Math.min(page, pages));
        List<String> output = new ArrayList<>();
        output.add("§4§lSIMPLESMP §8» §6LOG §7" + filter + " §8• §fPágina " + safePage + "/" + pages
                + " §8• §7" + selected.size() + " registros");
        for (int i = selected.size() - 1 - (safePage - 1) * PAGE_SIZE;
             i >= Math.max(0, selected.size() - safePage * PAGE_SIZE); i--) {
            output.add("§7" + selected.get(i));
        }
        if (output.size() == 1) output.add("§7Nenhum registro nesta categoria.");
        output.add("§8Use /log <all|commands|security|chat> <página>");
        return output;
    }

    static String sanitizeCommand(String raw) {
        String input = raw == null ? "" : raw.trim();
        if (input.startsWith("/")) input = input.substring(1);
        String[] parts = input.split("\\s+", 4);
        if (parts.length == 0) return "/";
        String label = parts[0].toLowerCase(Locale.ROOT);
        int namespace = label.indexOf(':');
        if (namespace >= 0) label = label.substring(namespace + 1);
        if (List.of("register", "reg", "login", "l", "2fa", "pin", "changepass").contains(label))
            return "/" + label + " [credenciais ocultas]";
        if (label.equals("autologin") && parts.length > 1
                && List.of("on", "ativar", "ligar").contains(parts[1].toLowerCase(Locale.ROOT)))
            return "/autologin on [credenciais ocultas]";
        if (List.of("msg", "tell", "w", "reply", "r", "c", "cchat").contains(label)) {
            String target = parts.length > 1 ? " " + parts[1] : "";
            return "/" + label + target + (parts.length > 2 ? " [mensagem ocultada]" : "");
        }
        return "/" + input;
    }

    private static String safe(String value) {
        if (value == null) return "-";
        return value.replaceAll("[\\r\\n\\t]", " ").replaceAll("§.", "").trim();
    }
}
