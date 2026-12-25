package br.com.simplesmp;

import java.util.List;

/** Immutable snapshot of config.yml. Bukkit configuration is read once on the server thread. */
final class ConfigCache {
    final boolean fastPingEnabled;
    final int fastPingTimeoutMs;
    final long fastPingIntervalSeconds;
    final List<String> fastPingTargets;
    final boolean adaptivePerformance;
    final long manualHudRefreshMs;
    final String customPrimary, customAccent, customHighlight, customText, customMuted;
    final String resourcePackUrl;\n    final boolean resourcePackServerEnabled;\n    final String resourcePackBindAddress;\n    final int resourcePackPort;\n    final String resourcePackPublicBaseUrl;\n    final boolean resourcePackRequired;
    final int resourcePackFormat;
    final String defaultFont;
    final boolean iconsEnabled;

    ConfigCache(SimpleSmp plugin) {
        var config = plugin.getConfig();
        fastPingEnabled = config.getBoolean("network.fastping.enabled", true);
        fastPingTimeoutMs = Math.max(200, Math.min(5_000, config.getInt("network.fastping.timeout-ms", 1_000)));
        fastPingIntervalSeconds = Math.max(30L, config.getLong("network.fastping.interval-seconds", 60L));
        fastPingTargets = List.copyOf(config.getStringList("network.fastping.targets"));
        adaptivePerformance = config.getBoolean("performance.adaptive.enabled", true);
        manualHudRefreshMs = Math.max(1_000L, config.getLong("performance.hud-refresh-ms", 2_000L));
        customPrimary = config.getString("visual.custom.primary", "&5");
        customAccent = config.getString("visual.custom.accent", "&d");
        customHighlight = config.getString("visual.custom.highlight", "&6");
        customText = config.getString("visual.custom.text", "&f");
        customMuted = config.getString("visual.custom.muted", "&8");
        resourcePackUrl = config.getString("visual.fonts.resource-pack-url", "");\n        resourcePackServerEnabled = config.getBoolean("visual.fonts.server.enabled", true);\n        resourcePackBindAddress = config.getString("visual.fonts.server.bind-address", "0.0.0.0");\n        resourcePackPort = Math.max(1024, Math.min(65535, config.getInt("visual.fonts.server.port", 8765)));\n        resourcePackPublicBaseUrl = config.getString("visual.fonts.server.public-base-url", "").replaceAll("/+$", "");\n        resourcePackRequired = config.getBoolean("visual.fonts.required", false);
        resourcePackFormat = Math.max(1, config.getInt("visual.fonts.pack-format", 64));
        defaultFont = config.getString("visual.fonts.default", "pixel");
        iconsEnabled = config.getBoolean("visual.icons.enabled", true);
    }
}
