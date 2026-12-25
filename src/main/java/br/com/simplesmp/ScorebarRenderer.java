package br.com.simplesmp;

import org.bukkit.entity.Player;

/** PumpkinMC-style actionbar HUD, preserving Paper economy/rank/security fields. */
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
            player.sendActionBar(fonts.component(c.accent() + "❄ " + fonts.transform("CONGELADO PARA TELAGEM — AGUARDE A STAFF") + " ❄"));
            return;
        }

        String sep = " " + c.muted() + "• ";
        StringBuilder bar = new StringBuilder();
        bar.append(c.highlight()).append("♛ ")
            .append(themes.gradient(fonts.transform(profile.rank == null ? "Viajante" : profile.rank)))
            .append(" ").append(c.accent()).append(plugin.rankMiniProgress(profile));

        if (profile.clan != null && !profile.clan.isBlank()) {
            bar.append(sep).append(c.highlight()).append("❖ [")
                .append(fonts.transform(profile.clan)).append("]");
        }
        bar.append(sep).append(c.highlight()).append("✦ $")
            .append(c.text()).append(profile.balance);
        bar.append(sep).append(c.highlight()).append("⚡ ")
            .append(player.getPing()).append("ms");

        if (!plugin.eventNameIsEmpty()) {
            bar.append(sep).append(themes.gradient("❖ " + fonts.transform(plugin.eventName)));
        }
        if (profile.vanished) bar.append(sep).append("§5👻 ").append(fonts.transform("VANISH"));
        if (plugin.verifiedStaff.contains(player.getUniqueId())) {
            bar.append(sep).append(c.accent()).append("🛡 ").append(fonts.transform("2FA"));
        }

        // Rotating command shortcuts keep the HUD useful without flooding chat.
        String[] shortcuts = player.hasPermission("simplesmp.staff")
            ? new String[]{"/menu • /admin • /vanish", "/tp • /gm • /heal", "/theme • /font • /tag"}
            : new String[]{"/menu • /ajuda • /rank", "/home • /sethome • /spawn", "/tpa • /bal • /clan"};
        int hint = (int) ((System.currentTimeMillis() / 6_000L) % shortcuts.length);
        bar.append(sep).append(c.muted()).append("⌘ ")
            .append(c.text()).append(fonts.transform(shortcuts[hint]));

        player.sendActionBar(fonts.component(bar.toString()));
    }
}
