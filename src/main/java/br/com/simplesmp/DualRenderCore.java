package br.com.simplesmp;

import java.util.concurrent.atomic.AtomicLong;

/** Two-path execution: primary renderer, then a lightweight safe fallback on failure. */
final class DualRenderCore {
    private final SimpleSmp plugin;
    private final AtomicLong lastWarningAt = new AtomicLong();

    DualRenderCore(SimpleSmp plugin) { this.plugin = plugin; }

    void run(String subsystem, Runnable primary, Runnable fallback) {
        try {
            primary.run();
        } catch (RuntimeException ex) {
            long now = System.currentTimeMillis();
            long previous = lastWarningAt.get();
            if (now - previous > 30_000L && lastWarningAt.compareAndSet(previous, now)) {
                plugin.getLogger().warning("Renderizador " + subsystem + " falhou; ativando núcleo de contingência: " + ex.getMessage());
            }
            try { fallback.run(); }
            catch (RuntimeException fallbackError) {
                plugin.getLogger().warning("Fallback visual " + subsystem + " também falhou: " + fallbackError.getMessage());
            }
        }
    }
}
