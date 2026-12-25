package br.com.simplesmp;

import java.util.Locale;
import java.util.Map;

/** Palette resolver. Built-ins are stable; server owners can add unlimited named palettes in config.yml. */
final class ThemeEngine {
    private static final Map<String, VisualEngine.Palette> THEMES = Map.ofEntries(
        Map.entry("crimson", p("§4","§c","§6","§f","§8")),
        Map.entry("eclipse", p("§4","§c","§6","§f","§8")),
        Map.entry("obsidian", p("§8","§7","§c","§f","§0")),
        Map.entry("gold", p("§6","§e","§c","§f","§8")),
        Map.entry("amethyst", p("§5","§d","§c","§f","§8")),
        Map.entry("ocean", p("§3","§b","§f","§9","§8")),
        Map.entry("forest", p("§2","§a","§e","§f","§8")),
        Map.entry("rose", p("§5","§d","§c","§f","§8")),
        Map.entry("midnight", p("§8","§7","§4","§f","§0")),
        Map.entry("ash", p("§8","§7","§c","§f","§0")),
        Map.entry("ice", p("§3","§b","§f","§9","§8"))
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
        VisualEngine.Palette palette = palette();
        String[] colors = {palette.primary(), palette.accent(), palette.highlight(), palette.accent()};
        StringBuilder out = new StringBuilder();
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
