package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Compact animated player-list presentation.
 * Uses Paper's Adventure playerListName API so formatted names are sent as
 * components rather than relying on the deprecated legacy String setter.
 */
final class TabRenderer {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry icons;
    private final Map<UUID, String> lastLayout = new HashMap<>();
    private long nextCleanupAt;

    TabRenderer(SimpleSmp p, ThemeEngine t, FontEngine f, SymbolRegistry i) {
        plugin = p;
        themes = t;
        fonts = f;
        icons = i;
    }

    void render(Player player) {
        long now = System.currentTimeMillis();
        // TAB animation/layout changes every 2.7s, independently of the faster HUD.
        long phase = now / 2_700L;
        int frame = (int) Math.floorMod(phase, 12L);

        String playerName;
        if (plugin.profile(player).vanished) {
            playerName = "";
        } else if (!plugin.isAuthed(player)) {
            playerName = " ";
        } else {
            var c = themes.palette();
            String rank = plugin.profile(player).rank == null ? "Viajante" : plugin.profile(player).rank;
            String rankText = themes.shimmer(fonts.transform(rank), frame);
            String tag = plugin.displayTag(player);
            String staff = player.hasPermission("simplesmp.staff") ? c.accent() + "✦ " : "";
            String nick = themes.shimmer(fonts.transform(plugin.displayNick(player)), frame + 4);
            playerName = c.highlight() + "◆ " + rankText + " " + c.muted() + "│ "
                + tag + staff + c.text() + nick;
        }

        // Avoid sending player-info updates when the rendered name did not change.
        var nextName = fonts.component(playerName);
        if (!nextName.equals(player.playerListName())) {
            player.playerListName(nextName);
        }

        var c = themes.palette();
        String title = switch (plugin.logo == null ? "simple" : plugin.logo.toLowerCase(Locale.ROOT)) {
            case "eclipse", "crown" -> "ECLIPSE ROYAL";
            case "arcane", "roxo" -> "ARCANO & OURO";
            default -> "SIMPLESMP";
        };
        String[] marks = {"✦", "◈", "❖"};
        int shift = frame % marks.length;
        String left = marks[shift] + " " + marks[(shift + 1) % 3];
        String right = marks[(shift + 2) % 3] + " " + marks[shift];
        String header = "\\n" + c.highlight() + left + "  "
            + themes.shimmer(fonts.transform(title), frame) + "  " + right
            + "\\n" + c.muted() + fonts.transform("SMP  •  CLÃS  •  ECONOMIA  •  EVENTOS");
        if (!plugin.eventNameIsEmpty()) {
            header += "\\n" + c.accent() + "❖ " + themes.shimmer(fonts.transform(plugin.eventName), frame + 3);
        }

        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        int pingValue = Math.max(0, player.getPing());
        double tpsValue = Bukkit.getTPS()[0];
        String pingColor = pingValue <= 70 ? "§a" : pingValue <= 150 ? "§6" : "§c";
        String tpsColor = tpsValue >= 19.0 ? "§a" : tpsValue >= 16.0 ? "§6" : "§c";
        String footer = "\\n" + c.muted() + "━━━━━━━━━━━━━━━━━━━━━━━━"
            + "\\n" + c.highlight() + "♛ " + c.text() + online + "/" + max
            + "   " + c.highlight() + "⚡ " + pingColor + pingValue + "ms"
            + "   " + c.highlight() + "◉ " + tpsColor + String.format(Locale.ROOT, "%.1f", tpsValue) + " TPS";

        UUID id = player.getUniqueId();
        String layout = header + "\\u0000" + footer;
        if (!layout.equals(lastLayout.put(id, layout))) {
            player.sendPlayerListHeaderAndFooter(fonts.component(header), fonts.component(footer));
        }

        if (now >= nextCleanupAt) {
            nextCleanupAt = now + 60_000L;
            lastLayout.keySet().removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
        }
    }
}
