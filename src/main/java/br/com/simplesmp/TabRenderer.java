package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.Locale;

/** TAB layout matching the compact centered information panel in the supplied reference. */
final class TabRenderer {
    private final SimpleSmp plugin; private final ThemeEngine themes; private final FontEngine fonts; private final SymbolRegistry icons;
    TabRenderer(SimpleSmp p,ThemeEngine t,FontEngine f,SymbolRegistry i){plugin=p;themes=t;fonts=f;icons=i;}
    void render(Player player){
        var c=themes.palette();
        String header="\n"+c.primary()+icons.get("brand")+" "+themes.gradient(fonts.transform("SIMPLESMP"))+" "+icons.get("brand")
            +"\n"+c.accent()+fonts.transform("SMP • CLÃS • ECONOMIA • EVENTOS")
            +"\n"+c.muted()+"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
        if(!plugin.eventNameIsEmpty())header+="\n"+c.highlight()+icons.get("star")+" "+fonts.transform(plugin.eventName);
        String ping=player.getPing()<=70?"§a":player.getPing()<=150?"§6":"§c";
        String footer="\n"+c.muted()+"━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
            +"\n"+c.accent()+icons.get("online")+" "+fonts.transform("ONLINE")+" "+c.text()+Bukkit.getOnlinePlayers().size()+"/"+Bukkit.getMaxPlayers()
            +"   "+c.accent()+icons.get("ping")+" "+fonts.transform("PING")+" "+ping+player.getPing()+"ms"
            +"\n"+c.accent()+icons.get("tps")+" "+fonts.transform("TPS")+" "+c.text()+String.format(Locale.ROOT,"%.1f",Bukkit.getTPS()[0]);
        player.setPlayerListHeader(fonts.component(header));player.setPlayerListFooter(fonts.component(footer));
    }
}
