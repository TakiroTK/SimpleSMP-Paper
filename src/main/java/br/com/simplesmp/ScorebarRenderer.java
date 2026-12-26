package br.com.simplesmp;

import org.bukkit.entity.Player;

/** Compact, stable actionbar HUD. */
final class ScorebarRenderer {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry icons;

    ScorebarRenderer(SimpleSmp p, ThemeEngine t, FontEngine f, SymbolRegistry i) {
        plugin=p; themes=t; fonts=f; icons=i;
    }

    void render(Player player) {
        PlayerProfile profile = plugin.profile(player);
        var c = themes.palette();
        if (!profile.hud && !profile.frozen) return;
        if (profile.frozen) {
            player.sendActionBar(fonts.component(c.accent() + "❄ " + fonts.transform("CONGELADO PARA TELAGEM") + " ❄"));
            return;
        }

        StringBuilder bar = new StringBuilder(96);
        bar.append(c.highlight()).append("◆ ")
            .append(themes.shimmer(fonts.transform(profile.rank == null ? "Viajante" : profile.rank),
                (int)(System.currentTimeMillis() / 1_200L)))
            .append(" ").append(c.muted()).append("│ ")
            .append(c.accent()).append("$").append(c.text()).append(profile.balance)
            .append(" ").append(c.muted()).append("│ ")
            .append(c.highlight()).append("⚡ ").append(c.text()).append(Math.max(0, player.getPing())).append("ms");

        if (profile.clan != null && !profile.clan.isBlank()) {
            bar.append(" ").append(c.muted()).append("│ ")
                .append(c.highlight()).append("❖ ").append(fonts.transform(profile.clan));
        }
        if (profile.vanished) bar.append(" ").append(c.muted()).append("│ §5👻");
        if (plugin.verifiedStaff.contains(player.getUniqueId())) {
            bar.append(" ").append(c.muted()).append("│ ")
                .append(c.accent()).append("🛡 ").append(fonts.transform("2FA"));
        }
        player.sendActionBar(fonts.component(bar.toString()));
    }
}
