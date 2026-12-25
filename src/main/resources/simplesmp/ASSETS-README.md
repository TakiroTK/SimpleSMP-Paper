# SimpleSMP bundled visual assets

These files are copied from the companion private repository `TakiroTK/SimpleSMP-Resources` and are packaged inside the plugin JAR under `/simplesmp/assets/`.

## Included

- `logo.svg`, `icon.svg`, `banner.svg`
- `themes/pumpkin.svg`, `themes/scarlet.svg`, `themes/cyber.svg`, `themes/fantasy.svg`
- `ui/login.svg`, `ui/tab.svg`, `ui/scoreboard.svg`

## Runtime behavior

The SVGs are brand/reference artwork bundled for server owners, documentation and future tooling. Paper clients do not render SVG files as Minecraft textures. In-game colors are applied by the plugin's native renderers through the palette definitions in `config.yml`; custom bitmap glyphs still require a version-matched PNG/JSON resource pack accepted by each player.

## Configure themes

Edit `visual.themes` in `plugins/SimpleSMP/config.yml`, then restart the plugin/server so the immutable ConfigCache snapshot is rebuilt. Select a configured palette with `/theme <id>`.
