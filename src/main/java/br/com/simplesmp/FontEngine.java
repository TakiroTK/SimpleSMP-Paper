package br.com.simplesmp;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Locale;

/**
 * Selects a real client-side bitmap family from the required SimpleSMP pack.
 * All families share the same glyph map and natural-width metrics.
 */
final class FontEngine {
    private static final Key UI_FONT = Key.key("simplesmp", "ui");
    private static final Key ELEGANT_FONT = Key.key("simplesmp", "elegant");
    private static final Key MONO_FONT = Key.key("simplesmp", "mono");
    private static final Key TECHNO_FONT = Key.key("simplesmp", "techno");
    private static final Key CLEAN_FONT = Key.key("simplesmp", "clean");
    private static final Key ITALIC_FONT = Key.key("simplesmp", "italic");
    private static final Key SERIF_FONT = Key.key("simplesmp", "serif");
    private final SimpleSmp plugin;

    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    String transform(String input) {
        return input == null ? "" : input;
    }

    private Key selectedFont() {
        String id = plugin.font == null ? "pixel" : plugin.font.toLowerCase(Locale.ROOT);
        return switch (id) {
            case "elegant" -> ELEGANT_FONT;
            case "mono", "monospace" -> MONO_FONT;
            case "techno", "bold", "smallcaps" -> TECHNO_FONT;
            case "clean", "normal", "custom" -> CLEAN_FONT;
            case "italic" -> ITALIC_FONT;
            case "serif", "runic" -> SERIF_FONT;
            default -> UI_FONT; // pixel and legacy bitmap settings
        };
    }

    Component component(String input) {
        return LegacyComponentSerializer.legacySection()
            .deserialize(input == null ? "" : input)
            .font(selectedFont());
    }

    void generatePack() { }
    void forget(org.bukkit.entity.Player player) { }
    void offerPack(org.bukkit.entity.Player player) {
        if (plugin.resourcePackServer != null) plugin.resourcePackServer.offerPack(player);
    }
}
