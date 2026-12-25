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
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Bitmap font pack generator and Unicode fallback catalog. */
final class FontEngine {
    private final SimpleSmp plugin;
    private final Set<UUID> packSent = new HashSet<>();
    private boolean generated;

    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    String transform(String input) {
        if (input == null || input.isEmpty()) return "";
        String mode = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        if (mode.equals("pixel") || mode.equals("custom") || mode.equals("clean") || mode.equals("default")) return input;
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
                    case "monospace", "mono" -> out.appendCodePoint(0x1D68A + n);
                    case "smallcaps", "small-caps" -> out.append("ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ".charAt(n));
                    default -> out.appendCodePoint(cp);
                }
            } else out.appendCodePoint(cp);
        }
        return out.toString();
    }

    Component component(String input) {
        Component component = LegacyComponentSerializer.legacySection().deserialize(input == null ? "" : input);
        String mode = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        if (mode.equals("pixel") || mode.equals("custom")) component = component.font(Key.key("simplesmp", "default"));
        return component;
    }

    void generatePack() {
        if (generated) return;
        try {
            Path dir = plugin.getDataFolder().toPath().resolve("generated-pack");
            Path texture = dir.resolve("assets/simplesmp/textures/font/pixel.png");
            Path fontJson = dir.resolve("assets/simplesmp/font/default.json");
            Files.createDirectories(texture.getParent());
            Files.createDirectories(fontJson.getParent());

            BufferedImage atlas = new BufferedImage(128, 48, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = atlas.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 8));
            graphics.setColor(java.awt.Color.WHITE);

            StringBuilder rows = new StringBuilder("[");
            for (int row = 0; row < 6; row++) {
                if (row > 0) rows.append(',');
                rows.append('"');
                for (int col = 0; col < 16; col++) {
                    int code = 32 + row * 16 + col;
                    char original = (char) code;
                    char mapped = (original == '"' || original == '\\' || code == 127) ? ' ' : original;
                    rows.append(mapped);
                    if (!Character.isWhitespace(original) && mapped == original) {
                        graphics.drawString(String.valueOf(original), col * 8, row * 8 + 7);
                    }
                }
                rows.append('"');
            }
            rows.append(']');
            graphics.dispose();
            ImageIO.write(atlas, "png", texture.toFile());

            String json = "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"simplesmp:font/pixel.png\",\"ascent\":7,\"height\":8,\"chars\":" + rows + "}]}";
            Files.writeString(fontJson, json, StandardCharsets.UTF_8);

            int format = plugin.configCache == null ? 64 : plugin.configCache.resourcePackFormat;
            Path meta = dir.resolve("pack.mcmeta");
            Files.writeString(meta, "{\"pack\":{\"pack_format\":" + format + ",\"description\":\"SimpleSMP Pixel Font\"}}", StandardCharsets.UTF_8);

            Path zip = plugin.getDataFolder().toPath().resolve("SimpleSMP-ResourcePack.zip");
            try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(zip));
                 var stream = Files.walk(dir)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = dir.relativize(file).toString().replace('\\', '/');
                    output.putNextEntry(new ZipEntry(name));
                    Files.copy(file, output);
                    output.closeEntry();
                }
            }
            generated = true;
            plugin.getLogger().info("Resource pack bitmap gerado: " + zip);
        } catch (Exception ex) {
            plugin.getLogger().warning("Falha ao gerar resource pack de fontes: " + ex.getMessage());
        }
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
