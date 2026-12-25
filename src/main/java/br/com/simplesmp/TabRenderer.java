package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.Locale;

/**
 * Compact animated player-list presentation.
 * Animations are deterministic and update without touching player visibility.
 */
final class TabRenderer {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry icons;

    TabRenderer(SimpleSmp p, ThemeEngine t, FontEngine f, SymbolRegistry i) {
        plugin=p; themes=t; fonts=f; icons=i;
    }

    void render(Player player) {
        var c = themes.palette();
        long phase = System.currentTimeMillis() / 900L;
        int frame = (int) Math.floorMod(phase, 12L);

        // The list name is rebuilt from the persisted profile on every render,
        // so rank, custom tag, custom nick, staff status and font stay in sync.
        if (plugin.profile(player).vanished) {
            player.setPlayerListName("");
        } else if (!plugin.isAuthed(player)) {
            player.setPlayerListName(" ");
        } else {
            String rank = plugin.profile(player).rank == null ? "Viajante" : plugin.profile(player).rank;
            String rankText = themes.shimmer(fonts.transform(rank), frame);
            String tag = plugin.displayTag(player);
            String staff = player.hasPermission("simplesmp.staff") ? c.accent() + "✦ " : "";
            String nick = themes.shimmer(fonts.transform(plugin.displayNick(player)), frame + 4);
            player.setPlayerListName(c.highlight() + "◆ " + rankText + " " + c.muted() + "│ "
                + tag + staff + c.text() + nick);
        }

        String title = switch (plugin.logo == null ? "simple" : plugin.logo.toLowerCase(Locale.ROOT)) {
            case "eclipse", "crown" -> "ECLIPSE ROYAL";
            case "arcane", "roxo" -> "ARCANO & OURO";
            default -> "SIMPLESMP";
        };
        String[] marks = {"✦", "◈", "❖"};
        int shift = frame % marks.length;
        String left = marks[shift] + " " + marks[(shift + 1) % 3];
        String right = marks[(shift + 2) % 3] + " " + marks[shift];
        String header = "\n" + c.highlight() + left + "  "
            + themes.shimmer(fonts.transform(title), frame) + "  " + right
            + "\n" + c.muted() + fonts.transform("SMP  •  CLÃS  •  ECONOMIA  •  EVENTOS");
        if (!plugin.eventNameIsEmpty()) {
            header += "\n" + c.accent() + "❖ " + themes.shimmer(fonts.transform(plugin.eventName), frame + 3);
        }

        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        int pingValue = Math.max(0, player.getPing());
        double tpsValue = Bukkit.getTPS()[0];
        String pingColor = pingValue <= 70 ? "§a" : pingValue <= 150 ? "§6" : "§c";
        String tpsColor = tpsValue >= 19.0 ? "§a" : tpsValue >= 16.0 ? "§6" : "§c";
        String footer = "\n" + c.muted() + "━━━━━━━━━━━━━━━━━━━━━━━━"
            + "\n" + c.highlight() + "♛ " + c.text() + online + "/" + max
            + "   " + c.highlight() + "⚡ " + pingColor + pingValue + "ms"
            + "   " + c.highlight() + "◉ " + tpsColor + String.format(Locale.ROOT, "%.1f", tpsValue) + " TPS";
        player.sendPlayerListHeaderAndFooter(fonts.component(header), fonts.component(footer));
    }
}
