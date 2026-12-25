package br.com.simplesmp;

import java.util.Locale;
import java.util.Map;

/**
 * Scarlet-first palette resolver. Every automatic palette keeps a deep red base;
 * secondary accents may adapt to weather, dimension and time without recoloring
 * the entire interface away from the SimpleSMP identity.
 */
final class ThemeEngine {
    private static final Map<String, VisualEngine.Palette> THEMES = Map.ofEntries(
        Map.entry("crimson", p("§4","§c","§6","§f","§8")),
        Map.entry("eclipse", p("§4","§c","§5","§f","§8")),
        Map.entry("obsidian", p("§8","§c","§4","§f","§0")),
        Map.entry("gold", p("§4","§c","§6","§f","§8")),
        Map.entry("amethyst", p("§4","§c","§d","§f","§8")),
        Map.entry("ocean", p("§4","§c","§b","§f","§8")),
        Map.entry("forest", p("§4","§c","§a","§f","§8")),
        Map.entry("rose", p("§4","§c","§d","§f","§8")),
        Map.entry("midnight", p("§8","§c","§4","§f","§0")),
        Map.entry("ash", p("§8","§c","§7","§f","§0")),
        Map.entry("ice", p("§4","§c","§b","§f","§8")),
        Map.entry("scarlet", p("§4","§c","§6","§f","§8"))
    );

    private final SimpleSmp plugin;
    ThemeEngine(SimpleSmp plugin) { this.plugin = plugin; }

    VisualEngine.Palette palette() {
        String id = plugin.theme == null ? "crimson" : plugin.theme.toLowerCase(Locale.ROOT);
        ConfigCache cache = plugin.configCache;
        if (cache != null && cache.customThemes.containsKey(id)) return cache.customThemes.get(id);
        if (id.equals("custom") && cache != null) {
            VisualEngine.Palette base = THEMES.get("crimson");
            return p(color(cache.customPrimary, base.primary()), color(cache.customAccent, base.accent()),
                color(cache.customHighlight, base.highlight()), color(cache.customText, base.text()),
                color(cache.customMuted, base.muted()));
        }
        return THEMES.getOrDefault(id, THEMES.get("crimson"));
    }

    String gradient(String input) {
        if (input == null || input.isEmpty()) return "";
        VisualEngine.Palette palette = palette();
        String[] colors = {palette.primary(), palette.accent(), palette.highlight(), palette.accent()};
        StringBuilder out = new StringBuilder(input.length() * 3);
        int n = 0;
        for (int i = 0; i < input.length();) {
            char c = input.charAt(i++);
            if (c == '§' && i < input.length()) { out.append(c).append(input.charAt(i++)); continue; }
            if (!Character.isWhitespace(c)) out.append(colors[n++ % colors.length]);
            out.append(c);
        }
        return out.toString();
    }

    private static VisualEngine.Palette p(String a, String b, String c, String d, String e) {
        return new VisualEngine.Palette(a, b, c, d, e);
    }
    private static String color(String value, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String v = value.replace('&', '§');
        return v.matches("§[0-9a-fk-or]") ? v : fallback;
    }
}
