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
        String gold="§6";
        String brightGold="§e";
        String title=gold+icons.get("brand")+" "+fonts.transform("SIMPLESMP")+" "+icons.get("brand");
        String header="\n"+title+"\n"+brightGold+fonts.transform("ACESSO PROTEGIDO")
            +"\n"+gold+"━━━━━━━━━━━━━━━━━━━━━━━━";
        String footer="\n"+brightGold+fonts.transform("AUTENTICAÇÃO OBRIGATÓRIA")
            +"\n"+gold+fonts.transform(prompt)+"\n"+gold+"Sua conta está protegida";
        player.sendPlayerListHeaderAndFooter(fonts.component(header),fonts.component(footer));
        player.sendActionBar(fonts.component(gold+icons.get("security")+" "+fonts.transform(prompt)+" "+brightGold+"• LOGIN"));
        player.showTitle(Title.title(fonts.component(title),fonts.component(gold+fonts.transform(prompt)),
            Title.Times.times(Duration.ZERO,Duration.ofSeconds(4),Duration.ofMillis(500))));
    }
}
