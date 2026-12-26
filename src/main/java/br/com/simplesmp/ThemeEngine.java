package br.com.simplesmp;

import java.util.Locale;
import java.util.Map;

/** Paper port of the PumpkinMC palette: same five palettes, aliases and RGB identity. */
final class ThemeEngine {
    private static final Map<String, RgbPalette> THEMES = Map.ofEntries(
        Map.entry("obsidian", new RgbPalette(225,29,72, 157,78,221, 245,196,81, 88,60,114)),
        Map.entry("royal", new RgbPalette(225,29,72, 157,78,221, 245,196,81, 88,60,114)),
        Map.entry("simplesmp", new RgbPalette(225,29,72, 157,78,221, 245,196,81, 88,60,114)),
        Map.entry("crimson", new RgbPalette(255,36,76, 124,18,72, 255,209,102, 98,26,62)),
        Map.entry("scarlet", new RgbPalette(255,36,76, 124,18,72, 255,209,102, 98,26,62)),
        Map.entry("eclipse", new RgbPalette(255,36,76, 124,18,72, 255,209,102, 98,26,62)),
        Map.entry("gold", new RgbPalette(245,196,81, 225,29,72, 254,240,138, 92,66,48)),
        Map.entry("gilded", new RgbPalette(245,196,81, 225,29,72, 254,240,138, 92,66,48)),
        Map.entry("amethyst", new RgbPalette(168,85,247, 225,29,72, 245,208,120, 88,42,128)),
        Map.entry("purple", new RgbPalette(168,85,247, 225,29,72, 245,208,120, 88,42,128)),
        Map.entry("ash", new RgbPalette(239,68,68, 139,92,246, 251,191,36, 71,61,84)),
        Map.entry("crimsonash", new RgbPalette(239,68,68, 139,92,246, 251,191,36, 71,61,84)),
        // Legacy Paper theme names remain valid aliases to the closest PumpkinMC palette.
        Map.entry("ocean", new RgbPalette(255,36,76, 124,18,72, 255,209,102, 98,26,62)),
        Map.entry("forest", new RgbPalette(225,29,72, 157,78,221, 245,196,81, 88,60,114)),
        Map.entry("rose", new RgbPalette(255,36,76, 124,18,72, 255,209,102, 98,26,62)),
        Map.entry("midnight", new RgbPalette(239,68,68, 139,92,246, 251,191,36, 71,61,84)),
        Map.entry("ice", new RgbPalette(255,36,76, 124,18,72, 255,209,102, 98,26,62))
    );

    private final SimpleSmp plugin;
    ThemeEngine(SimpleSmp plugin) { this.plugin = plugin; }

    VisualEngine.Palette palette() {
        String id = plugin.theme == null ? "obsidian" : plugin.theme.toLowerCase(Locale.ROOT);
        ConfigCache cache = plugin.configCache;
        if (cache != null && cache.customThemes.containsKey(id)) return cache.customThemes.get(id);
        if (id.equals("custom") && cache != null) {
            VisualEngine.Palette base = THEMES.get("obsidian").legacy();
            return new VisualEngine.Palette(color(cache.customPrimary, base.primary()),
                color(cache.customAccent, base.accent()), color(cache.customHighlight, base.highlight()),
                color(cache.customText, base.text()), color(cache.customMuted, base.muted()));
        }
        return THEMES.getOrDefault(id, THEMES.get("obsidian")).legacy();
    }

    String gradient(String input) {
        return shimmer(input, (int)(System.currentTimeMillis() / 1000L));
    }

    /** Same moving RGB gradient and gold shimmer phase used by PumpkinMC. */
    String shimmer(String input, int phase) {
        if (input == null || input.isEmpty()) return "";
        String id = plugin.theme == null ? "obsidian" : plugin.theme.toLowerCase(Locale.ROOT);
        RgbPalette p = THEMES.getOrDefault(id, THEMES.get("obsidian"));
        if (plugin.configCache != null && plugin.configCache.customThemes.containsKey(id)) {
            VisualEngine.Palette custom = plugin.configCache.customThemes.get(id);
            int[] a = parseRgb(custom.primary(), new int[]{225, 29, 72});
            int[] b = parseRgb(custom.accent(), new int[]{157, 78, 221});
            int[] g = parseRgb(custom.highlight(), new int[]{245, 196, 81});
            int[] m = parseRgb(custom.muted(), new int[]{88, 60, 114});
            p = new RgbPalette(a[0], a[1], a[2], b[0], b[1], b[2],
                    g[0], g[1], g[2], m[0], m[1], m[2]);
        }
        StringBuilder out = new StringBuilder(input.length() * 14);
        int total = (int) input.codePoints().filter(cp -> cp != '§' && !Character.isWhitespace(cp)).count();
        int visible = 0;
        double shift = Math.floorMod(phase, 14) / 14.0;
        for (int i = 0; i < input.length();) {
            int cp = input.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '§' && i < input.length()) { out.append('§').append(input.charAt(i++)); continue; }
            if (Character.isWhitespace(cp)) { out.appendCodePoint(cp); continue; }
            double pos = total <= 1 ? 0.0 : (double) visible / (total - 1);
            double w = Math.abs(((pos + shift) % 1.0) - 0.5) * 2.0;
            int red = blend(p.ar,p.br,w), green = blend(p.ag,p.bg,w), blue = blend(p.ab,p.bb,w);
            if (phase > 0 && Math.floorMod(visible + phase, Math.max(1,total)) == 0) {
                red = (red + p.gr) / 2; green = (green + p.gg) / 2; blue = (blue + p.gb) / 2;
            }
            out.append(hex(red,green,blue)).appendCodePoint(cp);
            visible++;
        }
        return out.toString();
    }

    private static int[] parseRgb(String value, int[] fallback) {
        if (value == null) return fallback;
        String raw = value.replace('&', '§');
        if (!raw.matches("(?i)§x(§[0-9a-f]){6}")) return fallback;
        StringBuilder hex = new StringBuilder(6);
        for (int i = 2; i < raw.length(); i += 2) hex.append(raw.charAt(i + 1));
        try {
            int color = Integer.parseInt(hex.toString(), 16);
            return new int[]{(color >> 16) & 255, (color >> 8) & 255, color & 255};
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int blend(int a,int b,double w){return (int)Math.round(a+(b-a)*w);}
    private static String hex(int r,int g,int b){return String.format(Locale.ROOT,"§x§%x§%x§%x§%x§%x§%x",(r>>4)&15,r&15,(g>>4)&15,g&15,(b>>4)&15,b&15);}
    private static VisualEngine.Palette p(String a,String b,String c,String d,String e){return new VisualEngine.Palette(a,b,c,d,e);}
    private static String color(String v, String fallback) {
        if (v == null || v.isBlank()) return fallback;
        String raw = v.trim();
        if (raw.matches("#[0-9a-fA-F]{6}")) return rgb(raw.substring(1));
        if (raw.matches("(?i)&#[0-9a-f]{6}")) return rgb(raw.substring(2));
        String x = raw.replace('&', '§');
        if (x.matches("(?i)§#[0-9a-f]{6}")) return rgb(x.substring(2));
        if (x.matches("(?i)§[0-9a-fk-or]")) return x;
        if (x.matches("(?i)§x(§[0-9a-f]){6}")) return x;
        return fallback;
    }

    private static String rgb(String hex) {
        String value = hex.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder("§x");
        for (int i = 0; i < value.length(); i++) out.append('§').append(value.charAt(i));
        return out.toString();
    }

    private record RgbPalette(int ar,int ag,int ab,int br,int bg,int bb,int gr,int gg,int gb,int fr,int fg,int fb) {
        VisualEngine.Palette legacy(){return p(hex(ar,ag,ab),hex(br,bg,bb),hex(gr,gg,gb),"§f",hex(fr,fg,fb));}
    }
}
