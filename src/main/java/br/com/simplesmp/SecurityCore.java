package br.com.simplesmp;

import com.sun.net.httpserver.HttpExchange;
import java.util.concurrent.ConcurrentHashMap;

/** Triple-gate security core for the embedded public resource-pack endpoint. */
final class SecurityCore {
    private record Window(long startedAt, int requests) { }
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_REQUESTS_PER_WINDOW = 16;
    private static final int MAX_TRACKED_CLIENTS = 4096;

    boolean allowResourcePackRequest(HttpExchange exchange) {
        // Gate 1: exact route and read-only HTTP methods.
        if (!"/simplesmp/resourcepack.zip".equals(exchange.getRequestURI().getPath())) return false;
        String method = exchange.getRequestMethod();
        if (!"GET".equals(method) && !"HEAD".equals(method)) return false;

        // Gate 2: bounded per-client request rate; map is capped against memory abuse.
        String address = exchange.getRemoteAddress().getAddress().getHostAddress();
        long now = System.currentTimeMillis();
        if (!windows.containsKey(address) && windows.size() >= MAX_TRACKED_CLIENTS) windows.clear();
        final boolean[] allowed = {false};
        windows.compute(address, (key, old) -> {
            if (old == null || now - old.startedAt() >= WINDOW_MS) {
                allowed[0] = true;
                return new Window(now, 1);
            }
            if (old.requests() >= MAX_REQUESTS_PER_WINDOW) return old;
            allowed[0] = true;
            return new Window(old.startedAt(), old.requests() + 1);
        });
        if (!allowed[0]) return false;

        // Gate 3: no query-controlled path; resource file is resolved by fixed server code.
        return exchange.getRequestURI().getRawPath().equals("/simplesmp/resourcepack.zip");
    }
}
