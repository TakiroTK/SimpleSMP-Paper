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
    private final java.util.Set<UUID> accepted = ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> requested = ConcurrentHashMap.newKeySet();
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
                hashes.put(version, java.util.HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(target))));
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
        accepted.add(player.getUniqueId());
        requested.remove(player.getUniqueId());
    }

    void forget(org.bukkit.entity.Player player) {
        accepted.remove(player.getUniqueId());
        requested.remove(player.getUniqueId());
    }

    void offerPack(org.bukkit.entity.Player player) {
        var config = plugin.configCache;
        if (config == null || !config.resourcePackRequired || accepted.contains(player.getUniqueId())
                || !requested.add(player.getUniqueId())) return;
        if (publicBaseUrl.isBlank() || packs.isEmpty()) {
            requested.remove(player.getUniqueId());
            player.kickPlayer("SimpleSMP exige o pacote visual, mas falta configurar uma URL HTTPS pública.");
            return;
        }
        int protocol = ((NetworkClient) player).getProtocolVersion();
        String version = CLIENT_PORTS.get(protocol);
        if (version == null) {
            requested.remove(player.getUniqueId());
            player.kickPlayer("Versão não suportada pelo pacote visual SimpleSMP. Use 26.1, 26.2, 26.3 ou 26.4.");
            return;
        }
        String url = publicBaseUrl + ROUTE + version + ".zip";
        try {
            player.setResourcePack(UUID.nameUUIDFromBytes(url.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                url, hashes.get(version),
                net.kyori.adventure.text.Component.text("SimpleSMP • pacote visual e fonte bitmap obrigatórios"),
                true);
        } catch (IllegalArgumentException ex) {
            requested.remove(player.getUniqueId());
            plugin.getLogger().warning("Não foi possível solicitar o resource pack para " + player.getName() + ": " + ex.getMessage());
            player.kickPlayer("Não foi possível carregar o pacote visual obrigatório.");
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
