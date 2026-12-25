package br.com.simplesmp;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Uses a real client-side bitmap font supplied by the required SimpleSMP pack.
 * Text is deliberately not remapped into mathematical Unicode alphabets: normal
 * Latin glyphs retain their natural width and Portuguese accents remain intact.
 */
final class FontEngine {
    private static final Key UI_FONT = Key.key("simplesmp", "ui");
    private final SimpleSmp plugin;

    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    String transform(String input) {
        return input == null ? "" : input;
    }

    Component component(String input) {
        return LegacyComponentSerializer.legacySection()
            .deserialize(input == null ? "" : input)
            .font(UI_FONT);
    }

    void generatePack() { }
    void forget(org.bukkit.entity.Player player) { }
    void offerPack(org.bukkit.entity.Player player) {
        if (plugin.resourcePackServer != null) plugin.resourcePackServer.offerPack(player);
    }
}
