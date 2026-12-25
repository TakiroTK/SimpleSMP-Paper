package br.com.simplesmp;

import com.destroystokyo.paper.network.NetworkClient;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/** Serves version-specific embedded packs; public HTTPS must terminate at a reverse proxy/CDN. */
final class ResourcePackServer implements AutoCloseable {
    private static final String ROUTE = "/simplesmp/resourcepack/";
    private static final Map<Integer, String> CLIENT_PORTS = Map.of(
        775, "26.1", 776, "26.2", 777, "26.3", 778, "26.4", 779, "26.4"
    );
    private final SimpleSmp plugin;
    private final SecurityCore security = new SecurityCore();
    private final Map<String, Path> packs = new ConcurrentHashMap<>();
    private final Map<String, String> hashes = new ConcurrentHashMap<>();
    private final Map<String, String> sha256Hashes = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> accepted = ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> requested = ConcurrentHashMap.newKeySet();
    private final Map<UUID, List<String>> deliveryUrls = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> deliveryAttempts = new ConcurrentHashMap<>();
    private final Map<UUID, String> deliveryVersions = new ConcurrentHashMap<>();
    private HttpServer server;
    private java.util.concurrent.ExecutorService executor;
    private String publicBaseUrl = "";

    ResourcePackServer(SimpleSmp plugin) { this.plugin = plugin; }

    void start() {
        var config = plugin.configCache;
        if (config == null || !config.resourcePackServerEnabled) return;
        try {
            if (config.resourcePackPublicBaseUrl != null && !config.resourcePackPublicBaseUrl.isBlank()
                    && !"auto".equalsIgnoreCase(config.resourcePackPublicBaseUrl)) {
                var uri = java.net.URI.create(config.resourcePackPublicBaseUrl);
                if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || uri.getHost() == null)
                    throw new IllegalArgumentException("public-base-url precisa ser uma URL HTTP(S) válida.");
                publicBaseUrl = config.resourcePackPublicBaseUrl.replaceAll("/+$", "");
            }
            Path folder = plugin.getDataFolder().toPath().resolve("resource-packs");
            Files.createDirectories(folder);
            for (String version : new String[]{"26.1", "26.2", "26.3", "26.4"}) {
                String resource = "simplesmp/packs/pack-" + version + ".zip";
                Path target = folder.resolve("SimpleSMP-" + version + ".zip");
                try (var input = plugin.getResource(resource)) {
                    if (input == null) throw new IOException("Pacote ausente no JAR: " + resource);
                    Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                packs.put(version, target);
                byte[] packBytes = Files.readAllBytes(target);
                String sha1 = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(packBytes));
                String sha256 = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(packBytes));
                String expectedSha256 = config.resourcePackExpectedSha256.get(version);
                if (expectedSha256 != null && !expectedSha256.isBlank()
                        && !expectedSha256.equalsIgnoreCase(sha256)) {
                    throw new IOException("SHA-256 divergente para o pack " + version
                        + ": esperado " + expectedSha256 + ", obtido " + sha256);
                }
                hashes.put(version, sha1);
                sha256Hashes.put(version, sha256);
                plugin.getLogger().info("Resource pack " + version + " | SHA-1=" + sha1 + " | SHA-256=" + sha256);
            }
            server = HttpServer.create(new InetSocketAddress(config.resourcePackBindAddress, config.resourcePackPort), 32);
            server.createContext(ROUTE, this::serve);
            executor = Executors.newFixedThreadPool(3, task -> {
                Thread thread = new Thread(task, "SimpleSMP-ResourcePack");
                thread.setDaemon(true);
                return thread;
            });
            server.setExecutor(executor);
            server.start();
            plugin.getLogger().info("Quatro resource packs extraídos; servidor interno em "
                + config.resourcePackBindAddress + ":" + config.resourcePackPort);
            if (publicBaseUrl.isBlank()) {
                publicBaseUrl = discoverPublicBaseUrl(config.resourcePackPort);
                plugin.getLogger().info("URL pública automática do resource pack: " + publicBaseUrl);
                plugin.getConfig().set("visual.fonts.server.public-base-url", publicBaseUrl);
                plugin.saveConfig();
                plugin.configCache = new ConfigCache(plugin);
            }
            plugin.getLogger().info("Resource packs: " + publicBaseUrl + ROUTE + "{26.1|26.2|26.3|26.4}.zip");
            plugin.getLogger().warning("A porta " + config.resourcePackPort + " precisa estar acessível pela internet. Libere/encaminhe a porta se houver NAT ou firewall.");
        } catch (Exception ex) {
            plugin.getLogger().severe("Falha ao preparar resource packs: " + ex.getMessage());
            packs.clear();
            hashes.clear();
            sha256Hashes.clear();
            close();
        }
    }

    private String discoverPublicBaseUrl(int port) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL("https://api.ipify.org").openConnection();
        connection.setConnectTimeout(3500);
        connection.setReadTimeout(3500);
        connection.setRequestMethod("GET");
        try {
            String address;
            try (var input = connection.getInputStream()) {
                address = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
            }
            if (!address.matches("[0-9a-fA-F:.]+")) throw new IOException("Endereço IP público inválido.");
            return "http://" + (address.contains(":") ? "[" + address + "]" : address) + ":" + port;
        } finally {
            connection.disconnect();
        }
    }
    boolean isReady(org.bukkit.entity.Player player) {
        return plugin.configCache == null || !plugin.configCache.resourcePackRequired || accepted.contains(player.getUniqueId());
    }

    void markAccepted(org.bukkit.entity.Player player) {
        UUID id = player.getUniqueId();
        accepted.add(id);
        clearDelivery(id);
    }

    void forget(org.bukkit.entity.Player player) {
        UUID id = player.getUniqueId();
        accepted.remove(id);
        clearDelivery(id);
    }

    private void clearDelivery(UUID id) {
        requested.remove(id);
        deliveryUrls.remove(id);
        deliveryAttempts.remove(id);
        deliveryVersions.remove(id);
    }

    void offerPack(org.bukkit.entity.Player player) {
        var config = plugin.configCache;
        UUID id = player.getUniqueId();
        if (config == null || !config.resourcePackRequired || accepted.contains(id)
                || !requested.add(id)) return;
        if (packs.isEmpty()) {
            clearDelivery(id);
            player.kickPlayer("SimpleSMP não conseguiu preparar o pacote visual obrigatório. Avise a equipe.");
            return;
        }
        int protocol = ((NetworkClient) player).getProtocolVersion();
        String version = CLIENT_PORTS.get(protocol);
        if (version == null) {
            clearDelivery(id);
            player.kickPlayer("Versão não suportada pelo pacote visual SimpleSMP. Use 26.1, 26.2, 26.3 ou 26.4.");
            return;
        }
        List<String> bases = new ArrayList<>();
        // Prefer the public HTTPS mirror: managed hosts often block inbound custom ports.
        for (String mirror : config.resourcePackMirrors) {
            try {
                var uri = java.net.URI.create(mirror);
                if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null)
                    bases.add(mirror.replaceAll("/+$", ""));
                else plugin.getLogger().warning("Mirror ignorado: somente URLs HTTPS completas são aceitas: " + mirror);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Mirror HTTPS inválido ignorado: " + mirror);
            }
        }
        // Keep the server's own endpoint as a fallback when its port is reachable.
        if (!publicBaseUrl.isBlank()) bases.add(publicBaseUrl);
        if (bases.isEmpty()) {
            clearDelivery(id);
            player.kickPlayer("Pacote visual indisponível: configure uma URL HTTPS pública.");
            return;
        }
        List<String> urls = bases.stream().distinct()
            .map(base -> base + ROUTE + version + ".zip").toList();
        deliveryUrls.put(id, urls);
        deliveryVersions.put(id, version);
        deliveryAttempts.put(id, 0);
        plugin.getLogger().info("Resource pack para " + player.getName() + ": " + urls.size()
            + " endpoint(s) de entrega disponíveis; versão " + version + ".");
        sendPack(player, urls, 0);
    }

    /** Retries the next HTTPS mirror after a client-side download failure. */
    boolean retryAfterDownloadFailure(org.bukkit.entity.Player player) {
        UUID id = player.getUniqueId();
        List<String> urls = deliveryUrls.get(id);
        Integer current = deliveryAttempts.get(id);
        if (urls == null || current == null || current + 1 >= urls.size()) return false;
        int next = current + 1;
        deliveryAttempts.put(id, next);
        plugin.getLogger().warning("Falha no download do resource pack para " + player.getName()
            + "; tentando endpoint alternativo " + (next + 1) + "/" + urls.size() + ".");
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && !accepted.contains(id)) sendPack(player, urls, next);
        }, 20L);
        return true;
    }

    private void sendPack(org.bukkit.entity.Player player, List<String> urls, int index) {
        if (index < 0 || index >= urls.size()) return;
        String url = urls.get(index);
        try {
            player.setResourcePack(UUID.nameUUIDFromBytes(url.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                url, hashes.get(deliveryVersions.get(player.getUniqueId())),
                net.kyori.adventure.text.Component.text("SimpleSMP • pacote visual e fonte bitmap obrigatórios"),
                true);
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Endpoint de resource pack rejeitado para " + player.getName()
                + ": " + url + " (" + ex.getMessage() + ")");
            if (!retryAfterDownloadFailure(player)) {
                clearDelivery(player.getUniqueId());
                player.kickPlayer("Não foi possível solicitar o pacote visual obrigatório.");
            }
        }
    }

    private void serve(HttpExchange exchange) throws IOException {
        if (!security.allowResourcePackRequest(exchange)) {
            exchange.sendResponseHeaders(429, -1);
            exchange.close();
            return;
        }
        if (!"GET".equals(exchange.getRequestMethod()) && !"HEAD".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET, HEAD");
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        String name = exchange.getRequestURI().getPath().substring(ROUTE.length());
        if (!name.matches("26\\.(1|2|3|4)\\.zip")) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        String version = name.substring(0, name.length() - 4);
        Path zip = packs.get(version);
        if (zip == null || !Files.isRegularFile(zip)) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        long size = Files.size(zip);
        exchange.getResponseHeaders().set("Content-Type", "application/zip");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"SimpleSMP-" + version + ".zip\"");
        exchange.getResponseHeaders().set("Cache-Control", "public, max-age=3600");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("ETag", "\"" + hashes.get(version) + "\"");
        if ("HEAD".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Content-Length", Long.toString(size));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
            return;
        }
        exchange.sendResponseHeaders(200, size);
        try (var input = Files.newInputStream(zip); var output = exchange.getResponseBody()) {
            input.transferTo(output);
        } finally {
            exchange.close();
        }
    }

    @Override public void close() {
        if (server != null) { server.stop(1); server = null; }
        if (executor != null) { executor.shutdownNow(); executor = null; }
    }
}
