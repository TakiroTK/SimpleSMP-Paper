package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;

/**
 * Single presentation core for all SimpleSMP surfaces.
 * Uses native Minecraft text/particles only; no packet hooks, resource pack or per-frame task.
 */
final class VisualEngine {
    private static final Map<String, Palette> THEMES = Map.ofEntries(
            Map.entry("crimson", new Palette("§4", "§c", "§6", "§f", "§8")),
            Map.entry("eclipse", new Palette("§4", "§c", "§6", "§f", "§8")),
            Map.entry("obsidian", new Palette("§8", "§7", "§c", "§f", "§0")),
            Map.entry("gold", new Palette("§6", "§e", "§c", "§f", "§8")),
            Map.entry("amethyst", new Palette("§5", "§d", "§c", "§f", "§8")),
            Map.entry("ocean", new Palette("§3", "§b", "§f", "§9", "§8")),
            Map.entry("forest", new Palette("§2", "§a", "§e", "§f", "§8")),
            Map.entry("rose", new Palette("§5", "§d", "§c", "§f", "§8")),
            Map.entry("midnight", new Palette("§8", "§7", "§4", "§f", "§0")),
            Map.entry("ash", new Palette("§8", "§7", "§c", "§f", "§0")),
            Map.entry("ice", new Palette("§3", "§b", "§f", "§9", "§8")),
            Map.entry("polar", new Palette("§3", "§b", "§e", "§f", "§8"))
    );
    private static final String[] SYMBOLS = {"✦", "◆", "◇", "❖", "⚝", "⌁", "⟡", "▰"};
    private final SimpleSmp plugin;

    VisualEngine(SimpleSmp plugin) { this.plugin = plugin; }

    Palette palette() {
        String id = plugin.theme == null ? "crimson" : plugin.theme.toLowerCase(Locale.ROOT);
        Palette base = THEMES.getOrDefault(id, THEMES.get("crimson"));
        if (!id.equals("custom")) return base;
        org.bukkit.configuration.ConfigurationSection section = plugin.getConfig().getConfigurationSection("visual.custom");
        if (section == null) return base;
        return new Palette(color(section.getString("primary"), base.primary),
                color(section.getString("accent"), base.accent),
                color(section.getString("highlight"), base.highlight),
                color(section.getString("text"), base.text),
                color(section.getString("muted"), base.muted));
    }

    String font(String input) {
        if (input == null || input.isEmpty()) return "";
        String mode = plugin.font == null ? "smallcaps" : plugin.font;
        if (mode.equals("clean") || mode.equals("normal") || mode.equals("default")) return input;
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length();) {
            char c = input.charAt(i);
            if (c == '§' && i + 1 < input.length()) { out.append(c).append(input.charAt(i + 1)); i += 2; continue; }
            int cp = input.codePointAt(i); i += Character.charCount(cp);
            if (cp >= 'a' && cp <= 'z') {
                int n = cp - 'a';
                switch (mode) {
                    case "bold" -> out.appendCodePoint(0x1D41A + n);
                    case "italic" -> out.appendCodePoint(0x1D44E + n);
                    case "mono", "monospace" -> out.appendCodePoint(0x1D68A + n);
                    case "runic" -> out.append("ᚨᛒᚲᛞᛖᚠᚷᚺᛁᛃᚲᛚᛗᚾᛟᛈᛩᚱᛊᛏᚢᚡᚹᛪᛦᛉ".charAt(n));
                    case "smallcaps", "small-caps" -> out.append("ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ".charAt(n));
                    default -> out.appendCodePoint(cp);
                }
            } else if ((mode.equals("bold") || mode.equals("mono") || mode.equals("monospace")) && cp >= '0' && cp <= '9') {
                out.appendCodePoint((mode.equals("bold") ? 0x1D7CE : 0x1D7F6) + cp - '0');
            } else out.appendCodePoint(cp);
        }
        return out.toString();
    }

    String gradient(String input) {
        Palette p = palette();
        String[] colors = {p.primary, p.accent, p.highlight, p.accent};
        StringBuilder out = new StringBuilder();
        int index = 0;
        for (int i = 0; i < input.length();) {
            char c = input.charAt(i++);
            if (c == '§' && i < input.length()) { out.append(c).append(input.charAt(i++)); continue; }
            if (!Character.isWhitespace(c)) out.append(colors[index++ % colors.length]);
            out.append(c);
        }
        return out.toString();
    }

    String symbol(int index) { return SYMBOLS[Math.floorMod(index, SYMBOLS.length)]; }

    private String color(String configured, String fallback) {
        if (configured == null || configured.isBlank()) return fallback;
        String value = configured.replace("&", "§");
        return value.matches("§[0-9a-fk-or]") ? value : fallback;
    }

    void render(Player player) {
        if (!plugin.isAuthed(player)) { renderLogin(player); return; }
        PlayerProfile profile = plugin.profile(player);
        Palette p = palette();
        if (profile.hud || profile.frozen) {
            String bar = p.primary + "◆ " + p.text + plugin.stylize(plugin.rankMiniProgress(profile), plugin.font)
                    + " " + p.muted + "│ " + p.accent + "✦ " + p.text + profile.balance;
            if (profile.clan != null) bar += " " + p.muted + "│ " + p.accent + "❖ " + font(profile.clan);
            if (profile.vanished) bar += " " + p.muted + "│ §5◈ VANISH";
            if (profile.frozen) bar = p.accent + "❄ " + font("CONGELADO — AGUARDE A STAFF") + " ❄";
            player.sendActionBar(bar);
        }
        boolean beta = plugin.getConfig().getBoolean("beta.visual.enabled", true);
        String title = beta ? p.primary + "❄ " + gradient(font("SIMPLESMP")) + " ❄ " + p.highlight + "CR BETA"
                : p.primary + "✦ " + gradient(font("SIMPLESMP")) + " ✦";
        String header = "\n" + title + "\n" + p.accent + font(beta ? "POLAR CHANNEL • EXPERIMENTAL" : "SMP • CLÃS • ECONOMIA • EVENTOS")
                + "\n" + p.muted + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
        if (!plugin.eventNameIsEmpty()) header += "\n" + p.highlight + "❖ " + font(plugin.eventName);
        String pingColor = player.getPing() <= 70 ? "§a" : player.getPing() <= 150 ? "§6" : "§c";
        String footer = "\n" + p.muted + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                + p.accent + "♛ " + font("ONLINE") + " " + p.text + Bukkit.getOnlinePlayers().size()
                + "/" + Bukkit.getMaxPlayers() + p.muted + "  •  " + p.accent + "⚡ " + font("PING")
                + " " + pingColor + player.getPing() + "ms\n" + p.accent + "◉ " + font("TPS")
                + " " + p.text + String.format(Locale.ROOT, "%.1f", Bukkit.getTPS()[0]);
        if (beta) footer += "\n" + p.highlight + font("❄ 1.2.0_CR • BETA ATIVA");
        player.setPlayerListHeader(header);
        player.setPlayerListFooter(footer);
    }

    void renderLogin(Player player) {
        Palette p = palette();
        player.setPlayerListName(" ");
        player.setPlayerListHeader("\n" + p.primary + "❄ " + gradient(font("SIMPLESMP")) + " ❄ " + p.highlight + "CR BETA\n"
                + p.accent + font("ACESSO PROTEGIDO • CANAL BETA") + "\n" + p.muted + "━━━━━━━━━━━━━━━━━━━━");
        player.setPlayerListFooter("\n" + p.accent + font("AUTENTICAÇÃO OBRIGATÓRIA") + "\n"
                + p.text + font(plugin.authPrompt(player)) + "\n" + p.highlight + "1.2.0_CR • PRE-RELEASE"
                + "\n" + p.muted + "Sua conta está protegida");
        player.sendActionBar(p.accent + "🔒 " + font(plugin.authPrompt(player)) + " " + p.muted + "• CR BETA");
        player.sendTitle(p.primary + "❄ " + gradient(font("SIMPLESMP")) + " ❄ " + p.highlight + "CR BETA",
                p.accent + font(plugin.authPrompt(player)), 0, 45, 5);
    }

    void ambient3d(Player player, long tick) {
        if (tick % 4 != 0 || !player.isOnline()) return;
        Location center = player.getLocation().add(0, 1.15, 0);
        double phase = (tick % 80) * Math.PI / 40.0;
        for (int i = 0; i < 4; i++) {
            double angle = phase + i * Math.PI / 2.0;
            player.spawnParticle(Particle.END_ROD, center.clone().add(Math.cos(angle) * 0.55,
                    Math.sin(phase * 0.5) * 0.12, Math.sin(angle) * 0.55), 1, 0, 0, 0, 0);
        }
    }

    record Palette(String primary, String accent, String highlight, String text, String muted) { }
}
