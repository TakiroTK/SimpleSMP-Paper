package br.com.simplesmp;

import org.bukkit.entity.Player;

/** Thin facade joining independent renderers for each client-facing surface. */
final class VisualEngine {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry symbols;
    private final TabRenderer tab;
    private final LoginRenderer login;
    private final ScorebarRenderer scorebar;
    private final WorldEffectRenderer effects;
    private final DualRenderCore core;

    VisualEngine(SimpleSmp plugin) {
        this.plugin = plugin;
        this.core = new DualRenderCore(plugin);
        this.themes = new ThemeEngine(plugin);
        this.fonts = new FontEngine(plugin);
        this.symbols = new SymbolRegistry(plugin);
        this.tab = new TabRenderer(plugin, themes, fonts, symbols);
        this.login = new LoginRenderer(plugin, themes, fonts, symbols);
        this.scorebar = new ScorebarRenderer(plugin, themes, fonts, symbols);
        this.effects = new WorldEffectRenderer(plugin);
    }

    Palette palette() { return themes.palette(); }
    String font(String input) { return fonts.transform(input); }
    String gradient(String input) { return themes.gradient(input); }
    String symbol(int index) { return symbols.at(index); }
    String icon(String key) { return symbols.get(key); }
    net.kyori.adventure.text.Component component(String text) { return fonts.component(text); }


    void render(Player player) {
        if (!plugin.isAuthed(player)) {
            core.run("login", () -> login.render(player),
                () -> player.sendTitle(component(plugin.stylizeLegacy("§5✦ SIMPLESMP ✦")), component(plugin.stylizeLegacy("§eUse /login <senha>")), 0, 40, 0));
            return;
        }
        core.run("scorebar", () -> scorebar.render(player),
            () -> player.sendActionBar(component(plugin.stylizeLegacy("SimpleSMP"))));
        core.run("tab", () -> tab.render(player),
            () -> player.sendPlayerListHeaderAndFooter(component(plugin.stylizeLegacy("§5✦ SIMPLESMP ✦")), component(plugin.stylizeLegacy("§7SMP • Clãs • Economia"))));
    }


    void renderLogin(Player player) {
        core.run("login", () -> login.render(player),
            () -> player.sendTitle(component(plugin.stylizeLegacy("§5✦ SIMPLESMP ✦")), component(plugin.stylizeLegacy("§eUse /login <senha>")), 0, 40, 0));
    }

    void ambient3d(Player player, long tick) { effects.render(player, tick); }

    record Palette(String primary, String accent, String highlight, String text, String muted) { }
}
