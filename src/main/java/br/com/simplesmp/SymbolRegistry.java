package br.com.simplesmp;

import java.util.Map;

/** Semantic icon registry shared by TAB, login, scorebar, menus and command feedback. */
final class SymbolRegistry {
    private final SimpleSmp plugin;
    SymbolRegistry(SimpleSmp plugin) { this.plugin = plugin; }
    private boolean enabled() { return plugin.configCache == null || plugin.configCache.iconsEnabled; }
    private static final Map<String,String> ICONS = Map.ofEntries(
        Map.entry("brand","✦"), Map.entry("online","♛"), Map.entry("ping","⚡"),
        Map.entry("tps","⚙"), Map.entry("rank","♛"), Map.entry("money","✦"),
        Map.entry("clan","❖"), Map.entry("security","🛡"), Map.entry("success","✔"),
        Map.entry("warning","⚠"), Map.entry("error","✖"), Map.entry("separator","•"),
        Map.entry("star","✧"), Map.entry("shield","⬡"), Map.entry("arrow","›"),
        Map.entry("home","⌂"), Map.entry("shop","▣"), Map.entry("kit","⚒"),
        Map.entry("event","✺"), Map.entry("settings","⚙"), Map.entry("vault","▤"),
        Map.entry("key","⚿"), Map.entry("lock","▣"), Map.entry("unlock","▢"),
        Map.entry("heart","♥"), Map.entry("mana","✧"), Map.entry("xp","✦"),
        Map.entry("sword","⚔"), Map.entry("pickaxe","⛏"), Map.entry("compass","⊙"),
        Map.entry("clock","◷"), Map.entry("calendar","▦"), Map.entry("medal","♜"),
        Map.entry("crown","♛"), Map.entry("player","♟"), Map.entry("staff","✥"),
        Map.entry("vanish","◈"), Map.entry("freeze","❄"), Map.entry("chat","▰"),
        Map.entry("mail","✉"), Map.entry("link","⌁"), Map.entry("world","◎"),
        Map.entry("nether","♨"), Map.entry("end","◉"), Map.entry("refresh","⟳"),
        Map.entry("plus","＋"), Map.entry("minus","－"), Map.entry("check","✔"),
        Map.entry("close","✖"), Map.entry("info","ⓘ"), Map.entry("question","?")
    );

    String get(String key) { return enabled() ? ICONS.getOrDefault(key, "•") : ""; }

    String at(int index) {
        if (!enabled()) return "";
        return switch (Math.floorMod(index, 12)) {
            case 0 -> "✦"; case 1 -> "◆"; case 2 -> "◇"; case 3 -> "❖";
            case 4 -> "⚝"; case 5 -> "⌁"; case 6 -> "⟡"; case 7 -> "▰";
            case 8 -> "✧"; case 9 -> "⬡"; case 10 -> "◈"; default -> "✺";
        };
    }
}
