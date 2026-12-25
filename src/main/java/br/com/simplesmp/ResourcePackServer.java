package br.com.simplesmp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * Optional embedded resource-pack origin. A reverse proxy must expose the configured
 * public HTTPS URL to clients; the plugin never assumes its private bind address is public.
 */
final class ResourcePackServer implements AutoCloseable {
    private static final String ROUTE = "/simplesmp/resourcepack.zip";
    private final SimpleSmp plugin;
    private HttpServer server;
    private java.util.concurrent.ExecutorService executor;
    private final SecurityCore security = new SecurityCore();
    private String publicUrl = "";

    ResourcePackServer(SimpleSmp plugin) { this.plugin = plugin; }

    void start() {
        var config = plugin.configCache;
        if (config == null || !config.resourcePackServerEnabled) return;
        try {
            if (config.resourcePackPublicBaseUrl != null && !config.resourcePackPublicBaseUrl.isBlank()) {
                var uri = java.net.URI.create(config.resourcePackPublicBaseUrl);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                    throw new IllegalArgumentException("public-base-url precisa ser uma URL HTTPS pública.");
                }
                publicUrl = config.resourcePackPublicBaseUrl + ROUTE;
            }
            server = HttpServer.create(new InetSocketAddress(config.resourcePackBindAddress, config.resourcePackPort), 16);
            server.createContext(ROUTE, this::serve);
            executor = Executors.newFixedThreadPool(2, task -> {
                Thread thread = new Thread(task, "SimpleSMP-ResourcePack");
                thread.setDaemon(true);
                return thread;
            });
            server.setExecutor(executor);
            server.start();
            plugin.getLogger().info("Servidor interno de resource pack ativo em " + config.resourcePackBindAddress
                + ":" + config.resourcePackPort + (publicUrl.isBlank()
                ? "; configure uma URL HTTPS pública para entrega automática."
                : "; URL pública: " + publicUrl));
        } catch (Exception ex) {
            plugin.getLogger().severe("Não foi possível iniciar o servidor de resource pack: " + ex.getMessage());
            publicUrl = "";
        }
    }

    String publicUrl() { return publicUrl; }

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
        Path zip = plugin.getDataFolder().toPath().resolve("SimpleSMP-ResourcePack.zip");
        if (!Files.isRegularFile(zip)) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        long size = Files.size(zip);
        exchange.getResponseHeaders().set("Content-Type", "application/zip");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"SimpleSMP-ResourcePack.zip\"");
        exchange.getResponseHeaders().set("Cache-Control", "public, max-age=300");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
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
        if (server != null) {
            server.stop(1);
            server = null;
            if (executor != null) executor.shutdownNow();
            executor = null;
        }
    }
}
