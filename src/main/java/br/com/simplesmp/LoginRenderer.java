package br.com.simplesmp;

import org.bukkit.entity.Player;
import net.kyori.adventure.title.Title;
import java.time.Duration;

/** Persistent authentication screen with a dedicated layout and no timeout countdown. */
final class LoginRenderer {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry icons;

    LoginRenderer(SimpleSmp p, ThemeEngine t, FontEngine f, SymbolRegistry i) {
        plugin=p; themes=t; fonts=f; icons=i;
    }

    void render(Player player) {
        var c=themes.palette();
        String prompt=plugin.authPrompt(player);
        player.setPlayerListName(" ");
        String title=c.primary()+icons.get("brand")+" "+themes.gradient(fonts.transform("SIMPLESMP"))+" "+icons.get("brand");
        String header="\n"+title+"\n"+c.accent()+fonts.transform("ACESSO PROTEGIDO")
            +"\n"+c.muted()+"━━━━━━━━━━━━━━━━━━━━━━━━";
        String footer="\n"+c.accent()+fonts.transform("AUTENTICAÇÃO OBRIGATÓRIA")
            +"\n"+c.text()+fonts.transform(prompt)+"\n"+c.muted()+"Sua conta está protegida";
        player.setPlayerListHeader(fonts.component(header));
        player.setPlayerListFooter(fonts.component(footer));
        player.sendActionBar(fonts.component(c.accent()+icons.get("security")+" "+fonts.transform(prompt)+" "+c.muted()+"• LOGIN"));
        player.showTitle(Title.title(fonts.component(title),fonts.component(c.accent()+fonts.transform(prompt)),
            Title.Times.times(Duration.ZERO,Duration.ofSeconds(4),Duration.ofMillis(500))));
    }
}
