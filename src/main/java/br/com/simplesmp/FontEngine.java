package br.com.simplesmp;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;\nimport java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Owns the actual client-side bitmap font families. The resource pack is generated
 * locally; a public HTTPS URL is required only for automatic server distribution.
 */
final class FontEngine {
    private static final Map<String, Font> FAMILIES = Map.of(
        "pixel", new Font(Font.MONOSPACED, Font.BOLD, 8),
        "elegant", new Font(Font.SERIF, Font.PLAIN, 8),
        "techno", new Font(Font.SANS_SERIF, Font.BOLD, 8),
        "mono", new Font(Font.MONOSPACED, Font.PLAIN, 8)
    );
    private final SimpleSmp plugin;
    private final Set<UUID> packSent = new HashSet<>();
    private boolean generated;\n    private byte[] generatedPackHash;

    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    String transform(String input) {
        if (input == null || input.isEmpty()) return "";
        String mode = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        if (FAMILIES.containsKey(mode) || mode.equals("custom") || mode.equals("clean") || mode.equals("default")) return input;
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length();) {
            char c = input.charAt(i);
            if (c == '§' && i + 1 < input.length()) {
                out.append(c).append(input.charAt(i + 1)); i += 2; continue;
            }
            int cp = input.codePointAt(i); i += Character.charCount(cp);
            if (cp >= 'a' && cp <= 'z') {
                int n = cp - 'a';
                switch (mode) {
                    case "bold" -> out.appendCodePoint(0x1D41A + n);
                    case "italic" -> out.appendCodePoint(0x1D44E + n);
                    case "monospace" -> out.appendCodePoint(0x1D68A + n);
                    case "smallcaps" -> out.append("ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ".charAt(n));
                    case "runic" -> out.append("ᚨᛒᚲᛞᛖᚠᚷᚺᛁᛃᚲᛚᛗᚾᛟᛈᚱᛊᛏᚢᚡᚹᛪᛃᛉᛋ".charAt(n));
                    default -> out.appendCodePoint(cp);
                }
            } else out.appendCodePoint(cp);
        }
        return out.toString();
    }

    Component component(String input) {
        Component component = LegacyComponentSerializer.legacySection().deserialize(input == null ? "" : input);
        String mode = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        String family = mode.equals("custom") ? "elegant" : mode;
        if (FAMILIES.containsKey(family)) component = component.font(Key.key("simplesmp", family));
        return component;
    }

    void generatePack() {
        if (generated) return;
        try {
            Path root = plugin.getDataFolder().toPath().resolve("generated-pack");
            for (var entry : FAMILIES.entrySet()) generateFamily(root, entry.getKey(), entry.getValue());
            int format = plugin.configCache == null ? 64 : plugin.configCache.resourcePackFormat;
            Files.writeString(root.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":" + format + ",\"description\":\"SimpleSMP Custom Typeface Collection\"}}",
                StandardCharsets.UTF_8);
            Path zip = plugin.getDataFolder().toPath().resolve("SimpleSMP-ResourcePack.zip");
            try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(zip));
                 var stream = Files.walk(root)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = root.relativize(file).toString().replace('\\', '/');
                    output.putNextEntry(new ZipEntry(name));
                    Files.copy(file, output);
                    output.closeEntry();
                }
            }
            generated = true;
            plugin.getLogger().info("Resource pack com 4 famílias bitmap gerado: " + zip);
        } catch (Exception ex) {
            plugin.getLogger().warning("Falha ao gerar resource pack de fontes: " + ex.getMessage());
        }
    }

    private void generateFamily(Path root, String family, Font font) throws Exception {
        Path texture = root.resolve("assets/simplesmp/textures/font/" + family + ".png");
        Path jsonPath = root.resolve("assets/simplesmp/font/" + family + ".json");
        Files.createDirectories(texture.getParent());
        Files.createDirectories(jsonPath.getParent());
        BufferedImage atlas = new BufferedImage(128, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = atlas.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        graphics.setFont(font);
        graphics.setColor(java.awt.Color.WHITE);
        StringBuilder rows = new StringBuilder("[");
        for (int row = 0; row < 6; row++) {
            if (row > 0) rows.append(',');
            rows.append('"');
            for (int col = 0; col < 16; col++) {
                int code = 32 + row * 16 + col;
                char glyph = (char) code;
                char safeGlyph = (glyph == '"' || glyph == '\\' || code == 127) ? ' ' : glyph;
                rows.append(safeGlyph);
                if (!Character.isWhitespace(glyph) && safeGlyph == glyph) {
                    graphics.drawString(String.valueOf(glyph), col * 8, row * 8 + 7);
                }
            }
            rows.append('"');
        }
        rows.append(']');
        graphics.dispose();
        ImageIO.write(atlas, "png", texture.toFile());
        String json = "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"simplesmp:font/" + family
            + ".png\",\"ascent\":7,\"height\":8,\"chars\":" + rows + "}]}";
        Files.writeString(jsonPath, json, StandardCharsets.UTF_8);
    }

    void offerPack(Player player) {
        generatePack();
        var config = plugin.configCache;
        if (config == null || !packSent.add(player.getUniqueId())) return;
        String url = config.resourcePackUrl == null ? "" : config.resourcePackUrl.trim();
        if (url.isBlank() && plugin.resourcePackServer != null) url = plugin.resourcePackServer.publicUrl();
        if (url.isBlank()) return;
        try {
            if (!url.startsWith("https://")) throw new IllegalArgumentException("A URL de distribuição do resource pack deve usar HTTPS.");
            if (generatedPackHash == null) {
                Path zip = plugin.getDataFolder().toPath().resolve("SimpleSMP-ResourcePack.zip");
                generatedPackHash = MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(zip));
            }
            player.setResourcePack(java.util.UUID.randomUUID(), url, generatedPackHash,
                config.resourcePackRequired, Component.text("SimpleSMP • Fontes e interface personalizadas"));
        } catch (Exception ex) {
            packSent.remove(player.getUniqueId());
            plugin.getLogger().warning("Não foi possível enviar o resource pack para " + player.getName() + ": " + ex.getMessage());
        }
    }ge br.com.simplesmp;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;\nimport java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Owns the actual client-side bitmap font families. The resource pack is generated
 * locally; a public HTTPS URL is required only for automatic server distribution.
 */
final class FontEngine {
    private static final Map<String, Font> FAMILIES = Map.of(
        "pixel", new Font(Font.MONOSPACED, Font.BOLD, 8),
        "elegant", new Font(Font.SERIF, Font.PLAIN, 8),
        "techno", new Font(Font.SANS_SERIF, Font.BOLD, 8),
        "mono", new Font(Font.MONOSPACED, Font.PLAIN, 8)
    );
    private final SimpleSmp plugin;
    private final Set<UUID> packSent = new HashSet<>();
    private boolean generated;\n    private byte[] generatedPackHash;

    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    String transform(String input) {
        if (input == null || input.isEmpty()) return "";
        String mode = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        if (FAMILIES.containsKey(mode) || mode.equals("custom") || mode.equals("clean") || mode.equals("default")) return input;
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length();) {
            char c = input.charAt(i);
            if (c == '§' && i + 1 < input.length()) {
                out.append(c).append(input.charAt(i + 1)); i += 2; continue;
            }
            int cp = input.codePointAt(i); i += Character.charCount(cp);
            if (cp >= 'a' && cp <= 'z') {
                int n = cp - 'a';
                switch (mode) {
                    case "bold" -> out.appendCodePoint(0x1D41A + n);
                    case "italic" -> out.appendCodePoint(0x1D44E + n);
                    case "monospace" -> out.appendCodePoint(0x1D68A + n);
                    case "smallcaps" -> out.append("ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ".charAt(n));
                    case "runic" -> out.append("ᚨᛒᚲᛞᛖᚠᚷᚺᛁᛃᚲᛚᛗᚾᛟᛈᚱᛊᛏᚢᚡᚹᛪᛃᛉᛋ".charAt(n));
                    default -> out.appendCodePoint(cp);
                }
            } else out.appendCodePoint(cp);
        }
        return out.toString();
    }

    Component component(String input) {
        Component component = LegacyComponentSerializer.legacySection().deserialize(input == null ? "" : input);
        String mode = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        String family = mode.equals("custom") ? "elegant" : mode;
        if (FAMILIES.containsKey(family)) component = component.font(Key.key("simplesmp", family));
        return component;
    }

    void generatePack() {
        if (generated) return;
        try {
            Path root = plugin.getDataFolder().toPath().resolve("generated-pack");
            for (var entry : FAMILIES.entrySet()) generateFamily(root, entry.getKey(), entry.getValue());
            int format = plugin.configCache == null ? 64 : plugin.configCache.resourcePackFormat;
            Files.writeString(root.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":" + format + ",\"description\":\"SimpleSMP Custom Typeface Collection\"}}",
                StandardCharsets.UTF_8);
            Path zip = plugin.getDataFolder().toPath().resolve("SimpleSMP-ResourcePack.zip");
            try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(zip));
                 var stream = Files.walk(root)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = root.relativize(file).toString().replace('\\', '/');
                    output.putNextEntry(new ZipEntry(name));
                    Files.copy(file, output);
                    output.closeEntry();
                }
            }
            generated = true;
            plugin.getLogger().info("Resource pack com 4 famílias bitmap gerado: " + zip);
        } catch (Exception ex) {
            plugin.getLogger().warning("Falha ao gerar resource pack de fontes: " + ex.getMessage());
        }
    }

    private void generateFamily(Path root, String family, Font font) throws Exception {
        Path texture = root.resolve("assets/simplesmp/textures/font/" + family + ".png");
        Path jsonPath = root.resolve("assets/simplesmp/font/" + family + ".json");
        Files.createDirectories(texture.getParent());
        Files.createDirectories(jsonPath.getParent());
        BufferedImage atlas = new BufferedImage(128, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = atlas.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        graphics.setFont(font);
        graphics.setColor(java.awt.Color.WHITE);
        StringBuilder rows = new StringBuilder("[");
        for (int row = 0; row < 6; row++) {
            if (row > 0) rows.append(',');
            rows.append('"');
            for (int col = 0; col < 16; col++) {
                int code = 32 + row * 16 + col;
                char glyph = (char) code;
                char safeGlyph = (glyph == '"' || glyph == '\\' || code == 127) ? ' ' : glyph;
                rows.append(safeGlyph);
                if (!Character.isWhitespace(glyph) && safeGlyph == glyph) {
                    graphics.drawString(String.valueOf(glyph), col * 8, row * 8 + 7);
                }
            }
            rows.append('"');
        }
        rows.append(']');
        graphics.dispose();
        ImageIO.write(atlas, "png", texture.toFile());
        String json = "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"simplesmp:font/" + family
            + ".png\",\"ascent\":7,\"height\":8,\"chars\":" + rows + "}]}";
        Files.writeString(jsonPath, json, StandardCharsets.UTF_8);
    }

    void offerPack(Player player) {
        generatePack();
        String url = plugin.configCache == null ? "" : plugin.configCache.resourcePackUrl;
        if (url == null || url.isBlank() || !packSent.add(player.getUniqueId())) return;
        try {
            player.setResourcePack(url);
        } catch (IllegalArgumentException ex) {
            packSent.remove(player.getUniqueId());
            plugin.getLogger().warning("URL de resource pack inválida: " + ex.getMessage());
        }
    }
}
