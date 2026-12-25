package br.com.simplesmp;

import java.util.Map;

/** Stable symbol catalog; keeps icon semantics consistent across every UI surface. */
final class SymbolRegistry {
    private static final Map<String,String> ICONS = Map.ofEntries(
        Map.entry("brand","✦"), Map.entry("online","♟"), Map.entry("ping","⚡"),
        Map.entry("tps","◉"), Map.entry("rank","♛"), Map.entry("money","◆"),
        Map.entry("clan","❖"), Map.entry("security","🔒"), Map.entry("success","✓"),
        Map.entry("warning","⚠"), Map.entry("error","✕"), Map.entry("separator","│"),
        Map.entry("star","✧"), Map.entry("shield","⬡"), Map.entry("arrow","➜")
    );
    String get(String key){return ICONS.getOrDefault(key,"•");}
    String at(int index){return switch(Math.floorMod(index,8)){case 0->"✦";case 1->"◆";case 2->"◇";case 3->"❖";case 4->"⚝";case 5->"⌁";case 6->"⟡";default->"▰";};}
}
