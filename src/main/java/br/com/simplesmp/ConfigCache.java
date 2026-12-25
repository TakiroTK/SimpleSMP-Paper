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
    final String resourcePackUrl;
    final int resourcePackFormat;\n    final String defaultFont;\n    final boolean iconsEnabled;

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
        resourcePackUrl = config.getString("visual.fonts.resource-pack-url", "");
        resourcePackFormat = Math.max(1, config.getInt("visual.fonts.pack-format", 64));\n        defaultFont = config.getString("visual.fonts.default", "pixel");\n        iconsEnabled = config.getBoolean("visual.icons.enabled", true);
    }
}
