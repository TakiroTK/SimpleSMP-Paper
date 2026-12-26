package br.com.simplesmp;

import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.profile.PlayerTextures;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SimpleSMP Skin Atelier.
 * Resolves official account data off-thread, validates texture origins and
 * applies profiles on the server thread. No resource pack or third-party plugin.
 */
final class SkinManager {
    private static final Pattern PROFILE_ID = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    private static final Pattern SIGNED_VALUE = Pattern.compile("\"value\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern TEXTURE_URL = Pattern.compile("\"url\"\\s*:\\s*\"(https?://textures\\.minecraft\\.net/texture/[0-9a-fA-F]+)\"");
    private static final Pattern SLIM_MODEL = Pattern.compile("\"model\"\\s*:\\s*\"slim\"");
    private static final long CACHE_LIFETIME = Duration.ofMinutes(15).toMillis();
    private static final int CACHE_LIMIT = 384;

    private final SimpleSmp plugin;
    private final HttpClient client;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Long> requestVersions = new ConcurrentHashMap<>();

    SkinManager(SimpleSmp plugin) {
        this.plugin = plugin;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_2)
                .build();
    }

    void applySaved(Player player) {
        String source = plugin.profile(player).skinSource;
        if (source != null && !source.isBlank()) resolveAndApply(player, source, false, false, false);
    }

    void command(CommandSender sender, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "set", "apply" -> {
                if (args.length == 2) resolveAndApply(requirePlayer(sender), args[1], true, true, false);
                else if (args.length == 3) {
                    requireStaff(sender);
                    resolveAndApply(online(args[2]), args[1], true, true, false);
                } else throw new IllegalArgumentException("Uso: /skin set <conta> [jogador]");
            }
            case "reset", "default" -> {
                Player target = args.length > 1 ? staffTarget(sender, args[1]) : requirePlayer(sender);
                resolveAndApply(target, target.getName(), true, true, true);
            }
            case "update", "refresh" -> {
                Player target = args.length > 1 ? staffTarget(sender, args[1]) : requirePlayer(sender);
                String source = plugin.profile(target).skinSource;
                resolveAndApply(target, source == null ? target.getName() : source, false, true, source == null);
            }
            case "info", "status" -> {
                Player target = args.length > 1 ? staffTarget(sender, args[1]) : requirePlayer(sender);
                String source = plugin.profile(target).skinSource;
                styled(sender, "§4§lSIMPLESMP §8/ §cSKIN ATELIER");
                styled(sender, "§7Jogador: §f" + target.getName());
                styled(sender, "§7Origem: " + (source == null ? "§aPerfil original" : "§6" + source));
                styled(sender, "§7Aplicação: §fPerfil oficial • cache inteligente • sem resource pack");
            }
            default -> throw new IllegalArgumentException("Use set, reset, update, info ou help.");
        }
    }

    private void help(CommandSender sender) {
        styled(sender, "§4§lSIMPLESMP §8/ §cSKIN ATELIER");
        styled(sender, "§c/skin set <conta> §8» §fAplicar uma aparência oficial.");
        styled(sender, "§c/skin reset §8» §fVoltar à aparência da própria conta.");
        styled(sender, "§c/skin update §8» §fAtualizar os dados da aparência.");
        styled(sender, "§c/skin info §8» §fConsultar a origem configurada.");
        styled(sender, "§8Equipe: /skin set <conta> <jogador> ou /skin info <jogador>.");
        styled(sender, "§7SimpleSMP Skin Atelier §8• §fPerfis oficiais, sem pacote de recursos.");
    }

    private void resolveAndApply(Player target, String source, boolean persist, boolean notify, boolean reset) {
        if (source == null || !source.matches("[A-Za-z0-9_]{3,16}")) {
            styled(target, "§cConta inválida. Informe um nick entre 3 e 16 caracteres.");
            return;
        }
        UUID playerId = target.getUniqueId();
        long version = requestVersions.merge(playerId, 1L, Long::sum);
        if (notify) styled(target, "§6✦ §fPreparando aparência §c" + source + "§f...");
        CompletableFuture.runAsync(() -> {
            try {
                SkinRecord record = resolve(source);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player current = Bukkit.getPlayer(playerId);
                    if (current == null || !current.isOnline()
                            || requestVersions.getOrDefault(playerId, 0L) != version) return;
                    try {
                        PlayerProfile profile = current.getPlayerProfile();
                        PlayerTextures textures = profile.getTextures();
                        textures.setSkin(record.textureUrl.toURL(), record.model);
                        profile.setTextures(textures);
                        current.setPlayerProfile(profile);
                        if (persist) {
                            plugin.profile(current).skinSource =
                                    reset || source.equalsIgnoreCase(current.getName()) ? null : source;
                            plugin.saveData();
                        }
                        if (notify) styled(current, "§a✦ Aparência aplicada: §f" + source + "§a.");
                    } catch (Exception error) {
                        if (notify) styled(current, "§cNão foi possível aplicar a aparência neste Paper: " + safe(error));
                    }
                });
            } catch (Exception error) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player current = Bukkit.getPlayer(playerId);
                    if (current != null && current.isOnline()
                            && requestVersions.getOrDefault(playerId, 0L) == version)
                        styled(current, "§cFalha ao consultar a aparência: " + safe(error));
                });
            }
        });
    }

    private SkinRecord resolve(String account) throws Exception {
        String key = account.toLowerCase(Locale.ROOT);
        CacheEntry saved = cache.get(key);
        long now = System.currentTimeMillis();
        if (saved != null && now - saved.cachedAt < CACHE_LIFETIME) return saved.record;

        String profileJson = get("https://api.mojang.com/users/profiles/minecraft/" + account);
        String id = capture(PROFILE_ID, profileJson, "Conta Minecraft não encontrada.");
        String sessionJson = get("https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false");
        String encoded = capture(SIGNED_VALUE, sessionJson, "A conta não possui uma aparência pública.");
        String texturesJson;
        try {
            texturesJson = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("Dados oficiais de aparência inválidos.");
        }
        URI texture = URI.create(capture(TEXTURE_URL, texturesJson, "Nenhuma textura oficial foi publicada."));
        if (!("https".equalsIgnoreCase(texture.getScheme()) || "http".equalsIgnoreCase(texture.getScheme()))
                || !"textures.minecraft.net".equalsIgnoreCase(texture.getHost()))
            throw new IllegalStateException("Origem de textura não autorizada.");
        PlayerTextures.SkinModel model = SLIM_MODEL.matcher(texturesJson).find()
                ? PlayerTextures.SkinModel.SLIM : PlayerTextures.SkinModel.CLASSIC;
        SkinRecord result = new SkinRecord(texture, model);
        cache.put(key, new CacheEntry(result, now));
        if (cache.size() > CACHE_LIMIT) {
            cache.entrySet().removeIf(entry -> now - entry.getValue().cachedAt >= CACHE_LIFETIME);
            if (cache.size() > CACHE_LIMIT) cache.clear();
        }
        return result;
    }

    private String get(String address) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(address))
                .timeout(Duration.ofSeconds(7))
                .header("Accept", "application/json")
                .header("User-Agent", "SimpleSMP-Skin-Atelier/2.0")
                .GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() == 204 || response.statusCode() == 404)
            throw new IllegalArgumentException("Perfil Minecraft não encontrado.");
        if (response.statusCode() != 200)
            throw new IllegalStateException("Serviço oficial indisponível (HTTP " + response.statusCode() + ").");
        return response.body();
    }

    private static String capture(Pattern pattern, String input, String message) {
        Matcher matcher = pattern.matcher(input);
        if (!matcher.find()) throw new IllegalArgumentException(message);
        return matcher.group(1);
    }

    private Player requirePlayer(CommandSender sender) {
        if (!(sender instanceof Player player))
            throw new IllegalArgumentException("Informe um jogador online ao executar pelo console.");
        return player;
    }

    private Player staffTarget(CommandSender sender, String name) {
        requireStaff(sender);
        return online(name);
    }

    private Player online(String name) {
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) throw new IllegalArgumentException("O jogador precisa estar online.");
        return target;
    }

    private void requireStaff(CommandSender sender) {
        if (!(sender.isOp() || sender.hasPermission("simplesmp.staff")))
            throw new IllegalArgumentException("Sem permissão.");
        if (sender instanceof Player player && !plugin.staffVerified(player))
            throw new IllegalArgumentException("Conclua o login e a verificação da equipe.");
    }

    private void styled(CommandSender sender, String message) { plugin.sendStyled(sender, message); }

    private static String safe(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? "erro de comunicação" : message;
    }

    private record SkinRecord(URI textureUrl, PlayerTextures.SkinModel model) { }
    private record CacheEntry(SkinRecord record, long cachedAt) { }
}