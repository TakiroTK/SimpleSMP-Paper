package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.Locale;

/** PumpkinMC-style animated TAB panel, retaining Paper ping/TPS/player data. */
final class TabRenderer {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry icons;

    TabRenderer(SimpleSmp p, ThemeEngine t, FontEngine f, SymbolRegistry i) {
        plugin=p; themes=t; fonts=f; icons=i;
    }

    void render(Player player) {
        plugin.refreshPlayerListName(player);
        var c = themes.palette();
        long frame = System.currentTimeMillis() / 250L;
        String title = switch (plugin.logo == null ? "simple" : plugin.logo.toLowerCase(Locale.ROOT)) {
            case "eclipse", "crown" -> "⚔ ECLIPSE ROYAL ⚔";
            case "arcane", "roxo" -> "❖ ARCANO & OURO ❖";
            default -> "♛ SIMPLESMP ♛";
        };
        String[] ornaments = {"✦", "◈", "❖"};
        int shift = (int)Math.floorMod(frame, 3);
        String left = ornaments[shift] + " " + ornaments[(shift+1)%3] + " " + ornaments[(shift+2)%3];
        String right = ornaments[(shift+2)%3] + " " + ornaments[(shift+1)%3] + " " + ornaments[shift];
        String line = c.muted() + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
        String header = "\n" + c.highlight() + left + "  "
            + themes.shimmer(fonts.transform(title), (int)(frame % Integer.MAX_VALUE)) + "  "
            + right
            + "\n" + c.muted() + "✧ " + fonts.transform("SMP • CLÃS • ECONOMIA • EVENTOS") + " ✧";
        if (!plugin.eventNameIsEmpty()) {
            header += "\n" + themes.shimmer("🩸 " + fonts.transform(plugin.eventName), (int)((frame+4) % Integer.MAX_VALUE));
        }
        header += "\n" + line;

        int pingValue = player.getPing();
        String ping = pingValue <= 70 ? "§a" : pingValue <= 150 ? "§6" : "§c";
        double tpsValue = Bukkit.getTPS()[0];
        String tps = tpsValue >= 19.0 ? "§a" : tpsValue >= 16.0 ? "§6" : "§c";
        String footer = "\n" + line
            + "\n" + c.highlight() + "♛ " + fonts.transform("ONLINE") + " " + c.text()
            + Bukkit.getOnlinePlayers().size() + "/" + Bukkit.getMaxPlayers()
            + "   " + c.highlight() + "⚡ " + fonts.transform("PING") + " " + ping + pingValue + "ms"
            + "\n" + c.highlight() + "⚙ " + fonts.transform("TPS") + " " + tps
            + String.format(Locale.ROOT, "%.1f", tpsValue)
            + "   " + c.highlight() + "✦ ◈ ❖";
        player.sendPlayerListHeaderAndFooter(fonts.component(header), fonts.component(footer));
    }
}
