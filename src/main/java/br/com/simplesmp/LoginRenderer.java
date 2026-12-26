package br.com.simplesmp;

import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;

/** SimpleSMP Gate: themed, typography-aware authentication presentation. */
final class LoginRenderer {
    private final SimpleSmp plugin;
    private final ThemeEngine themes;
    private final FontEngine fonts;
    private final SymbolRegistry icons;

    LoginRenderer(SimpleSmp plugin, ThemeEngine themes, FontEngine fonts, SymbolRegistry icons) {
        this.plugin = plugin;
        this.themes = themes;
        this.fonts = fonts;
        this.icons = icons;
    }

    void render(Player player) {
        VisualEngine.Palette palette = themes.palette();
        String prompt = plugin.authPrompt(player);
        String primary = palette.primary();
        String accent = palette.accent();
        String highlight = palette.highlight();
        String muted = palette.muted();

        player.setPlayerListName(" ");
        String brand = primary + icons.get("brand") + " "
                + fonts.transform("SIMPLESMP") + " " + icons.get("brand");
        String header = "\n" + brand
                + "\n" + highlight + fonts.transform("GATE DE ACESSO")
                + "\n" + muted + "━━━━━━━━━━━━━━━━━━━━━━━━";
        String footer = "\n" + accent + fonts.transform("IDENTIDADE PROTEGIDA")
                + "\n" + primary + fonts.transform(prompt)
                + "\n" + muted + fonts.transform("SENHA • VERIFICAÇÃO • SEGURANÇA");

        player.sendPlayerListHeaderAndFooter(fonts.component(header), fonts.component(footer));
        player.sendActionBar(fonts.component(primary + icons.get("security") + " "
                + fonts.transform(prompt) + " " + highlight + "• " + fonts.transform("SIMPLESMP")));
        player.showTitle(Title.title(
                fonts.component(brand),
                fonts.component(primary + fonts.transform(prompt)),
                Title.Times.times(Duration.ZERO, Duration.ofSeconds(4), Duration.ofMillis(500))
        ));
    }
}