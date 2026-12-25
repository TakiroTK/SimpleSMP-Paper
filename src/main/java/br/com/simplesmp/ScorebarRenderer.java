package br.com.simplesmp;

import org.bukkit.entity.Player;

/** Bottom HUD/actionbar; deliberately one compact line to avoid visual spam. */
final class ScorebarRenderer {
    private final SimpleSmp plugin;private final ThemeEngine themes;private final FontEngine fonts;private final SymbolRegistry icons;
    ScorebarRenderer(SimpleSmp p,ThemeEngine t,FontEngine f,SymbolRegistry i){plugin=p;themes=t;fonts=f;icons=i;}
    void render(Player player){
        PlayerProfile profile=plugin.profile(player);var c=themes.palette();
        if(!profile.hud&&!profile.frozen)return;
        String bar=c.primary()+icons.get("rank")+" "+c.text()+plugin.rankMiniProgress(profile)
            +" "+c.muted()+icons.get("separator")+" "+c.accent()+icons.get("money")+" "+c.text()+"$"+profile.balance;
        if(profile.clan!=null)bar+=" "+c.muted()+icons.get("separator")+" "+c.accent()+icons.get("clan")+" "+fonts.transform(profile.clan);
        bar+=" "+c.muted()+icons.get("separator")+" "+c.accent()+icons.get("ping")+" "+player.getPing()+"ms";
        if(profile.vanished)bar+=" "+c.muted()+icons.get("separator")+" §5◈ VANISH";
        if(profile.frozen)bar=c.accent()+"❄ "+fonts.transform("CONGELADO — AGUARDE A STAFF")+" ❄";
        player.sendActionBar(fonts.component(bar));
    }
}
