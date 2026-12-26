package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Native Paper skin manager. Resolves official Mojang profiles and applies their
 * textures to online players without resource packs or third-party plugins.
 */
final class SkinManager {
    private static final Pattern UUID_PATTERN = Pattern.compile("\\\"id\\\"\\s*:\\s*\\\"([0-9a-fA-F]{32})\\\"");
    private static final Pattern VALUE_PATTERN = Pattern.compile("\\\"value\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private static final Pattern URL_PATTERN = Pattern.compile("\\\"url\\\"\\s*:\\s*\\\"(https?://textures\\.minecraft\\.net/texture/[0-9a-fA-F]+)\\\"");
    private static final Pattern SLIM_PATTERN = Pattern.compile("\\\"model\\\"\\s*:\\s*\\\"slim\\\"");
    private static final long CACHE_TTL_MS = 10 * 60 * 1000L;
    private final SimpleSmp plugin;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Map<String, CachedSkin> cache = new ConcurrentHashMap<>();

    SkinManager(SimpleSmp plugin) { this.plugin = plugin; }

    void applySaved(Player player) {
        String source = plugin.profile(player).skinSource;
        if (source != null && !source.isBlank()) apply(player, source, false, false);
    }

    void command(CommandSender sender, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "set" -> {
                if (args.length == 2) {
                    Player target = requirePlayer(sender);
                    apply(target, args[1], true, true);
                } else if (args.length == 3) {
                    requireStaff(sender);
                    Player target = online(args[2]);
                    apply(target, args[1], true, true);
                } else throw new IllegalArgumentException("Uso: /skin set <nick-da-skin> [jogador]");
            }
            case "reset" -> {
                Player target = args.length >= 2 ? staffTarget(sender, args[1]) : requirePlayer(sender);
                apply(target, target.getName(), true, true, true);
            }
            case "update" -> {
                Player target = args.length >= 2 ? staffTarget(sender, args[1]) : requirePlayer(sender);
                String source = plugin.profile(target).skinSource;
                apply(target, source == null ? target.getName() : source, false, true);
            }
            case "info" -> {
                Player target = args.length >= 2 ? staffTarget(sender, args[1]) : requirePlayer(sender);
                String source = plugin.profile(target).skinSource;
                styled(sender, "§6Skin de §f" + target.getName() + "§6: "
                        + (source == null ? "§aoriginal da conta" : "§e" + source));
            }
            default -> throw new IllegalArgumentException("Use set, reset, update, info ou help.");
        }
    }

    private void help(CommandSender sender) {
        styled(sender, "§4§lSIMPLESMP §8» §6SKIN MANAGER");
        styled(sender, "§6/skin set <nick> §8— §fAplicar a skin oficial de uma conta.");
        styled(sender, "§6/skin reset §8— §fRestaurar sua skin original.");
        styled(sender, "§6/skin update §8— §fAtualizar a skin atualmente configurada.");
        styled(sender, "§6/skin info §8— §fVer a origem da skin.");
        styled(sender, "§7Equipe: acrescente o nick do jogador para administrar outra pessoa.");
        styled(sender, "§8Usa perfis oficiais Mojang e a API nativa do Paper; sem resource pack.");
    }

    private void apply(Player target, String source, boolean persist, boolean notify) {
        apply(target, source, persist, notify, false);
    }

    private void apply(Player target, String source, boolean persist, boolean notify, boolean reset) {
        if (source == null || !source.matches("[A-Za-z0-9_]{3,16}")) {
            styled(target, "§cNick de skin inválido. Use 3 a 16 caracteres alfanuméricos ou _.");
            return;
        }
        UUID targetId = target.getUniqueId();
        String targetName = target.getName();
        String requested = source;
        if (notify) styled(target, "§6Consultando perfil oficial de §f" + requested + "§6...");
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                SkinData skin = resolve(requested);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player current = Bukkit.getPlayer(targetId);
                    if (current == null || !current.isOnline()) return;
                    try {
                        PlayerProfile profile = Bukkit.createProfile(targetId, targetName);
                        PlayerTextures textures = profile.getTextures();
                        textures.setSkin(skin.url, skin.model);
                        profile.setTextures(textures);
                        current.setPlayerProfile(profile);
                        if (persist) {
                            plugin.profile(current).skinSource = reset || requested.equalsIgnoreCase(current.getName())
                                    ? null : requested;
                            plugin.saveData();
                        }
                        if (notify) styled(current, "§aSkin aplicada com sucesso: §f" + requested + "§a.");
                    } catch (Exception ex) {
                        styled(current, "§cO Paper não conseguiu aplicar esta skin: " + safeMessage(ex));
                    }
                });
            } catch (Exception ex) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player current = Bukkit.getPlayer(targetId);
                    if (current != null) styled(current, "§cNão foi possível obter a skin: " + safeMessage(ex));
                });
            }
        });
    }

    private SkinData resolve(String name) throws Exception {
        String key = name.toLowerCase(Locale.ROOT);
        CachedSkin cached = cache.get(key);
        if (cached != null && System.currentTimeMillis() - cached.savedAt < CACHE_TTL_MS) return cached.skin;

        String lookup = request("https://api.mojang.com/users/profiles/minecraft/" + name);
        String uuid = capture(UUID_PATTERN, lookup, "Conta Minecraft não encontrada.");
        String profileJson = request("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false");
        String encoded = capture(VALUE_PATTERN, profileJson, "A conta não possui dados de skin disponíveis.");
        String texturesJson;
        try {
            texturesJson = new String(Base64.getDecoder().decode(encoded), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Resposta de textura inválida.");
        }
        String textureUrl = capture(URL_PATTERN, texturesJson, "Nenhuma skin oficial foi encontrada.");
        URI uri = URI.create(textureUrl);
        if (!"textures.minecraft.net".equalsIgnoreCase(uri.getHost()))
            throw new IllegalStateException("Servidor de textura não autorizado.");
        PlayerTextures.SkinModel model = SLIM_PATTERN.matcher(texturesJson).find()
                ? PlayerTextures.SkinModel.SLIM : PlayerTextures.SkinModel.CLASSIC;
        SkinData skin = new SkinData(uri.toURL(), model);
        cache.put(key, new CachedSkin(skin, System.currentTimeMillis()));
        if (cache.size() > 512) cache.clear();
        return skin;
    }

    private String request(String address) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(address))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .header("User-Agent", "SimpleSMP-SkinManager/1.0")
                .GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 204 || response.statusCode() == 404)
            throw new IllegalArgumentException("Perfil Minecraft não encontrado.");
        if (response.statusCode() != 200)
            throw new IllegalStateException("API Mojang respondeu HTTP " + response.statusCode() + ".");
        return response.body();
    }

    private static String capture(Pattern pattern, String value, String error) {
        Matcher matcher = pattern.matcher(value);
        if (!matcher.find()) throw new IllegalArgumentException(error);
        return matcher.group(1);
    }

    private Player requirePlayer(CommandSender sender) {
        if (!(sender instanceof Player player))
            throw new IllegalArgumentException("Informe um jogador online ao usar pelo console.");
        return player;
    }

    private Player staffTarget(CommandSender sender, String name) {
        requireStaff(sender);
        return online(name);
    }

    private Player online(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) throw new IllegalArgumentException("O jogador precisa estar online.");
        return player;
    }

    private void requireStaff(CommandSender sender) {
        if (!(sender.isOp() || sender.hasPermission("simplesmp.staff")))
            throw new IllegalArgumentException("Sem permissão.");
        if (sender instanceof Player player && !plugin.staffVerified(player))
            throw new IllegalArgumentException("Conclua o login e o 2FA.");
    }

    private void styled(CommandSender sender, String message) {
        sender.sendMessage(plugin.visuals.component(plugin.stylizeLegacy(message)));
    }

    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? "erro de comunicação" : message;
    }

    private record SkinData(java.net.URL url, PlayerTextures.SkinModel model) {}
    private record CachedSkin(SkinData skin, long savedAt) {}
}
