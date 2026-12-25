package br.com.simplesmp;

import org.bukkit.entity.Player;

/**
 * Thin visual facade. Each output surface has its own renderer and can be
 * configured/tested independently without coupling the TAB, login or HUD.
 */
final class VisualEngine {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry symbols;
    private final TabRenderer tab;
    private final LoginRenderer login;
    private final ScorebarRenderer scorebar;
    private final WorldEffectRenderer effects;

    VisualEngine(SimpleSmp plugin) {
        this.plugin=plugin;
        this.themes=new ThemeEngine(plugin);
        this.fonts=new FontEngine(plugin);
        this.symbols=new SymbolRegistry();
        this.tab=new TabRenderer(plugin,themes,fonts,symbols);
        this.login=new LoginRenderer(plugin,themes,fonts,symbols);
        this.scorebar=new ScorebarRenderer(plugin,themes,fonts,symbols);
        this.effects=new WorldEffectRenderer(plugin);
        this.fonts.generatePack();
    }

    Palette palette(){return themes.palette();}
    String font(String input){return fonts.transform(input);}
    String gradient(String input){return themes.gradient(input);}
    String symbol(int index){return symbols.at(index);}
    String icon(String key){return symbols.get(key);}\n    net.kyori.adventure.text.Component component(String text){return fonts.component(text);}

    void render(Player player){
        fonts.offerPack(player);
        if(!plugin.isAuthed(player)){login.render(player);return;}
        scorebar.render(player);
        tab.render(player);
    }

    void renderLogin(Player player){
        fonts.offerPack(player);
        login.render(player);
    }

    void ambient3d(Player player,long tick){effects.render(player,tick);}

    record Palette(String primary,String accent,String highlight,String text,String muted){}
}
