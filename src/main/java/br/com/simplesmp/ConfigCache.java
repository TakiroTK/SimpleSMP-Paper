package br.com.simplesmp;

import org.bukkit.configuration.ConfigurationSection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Immutable configuration snapshot; Bukkit config is read once on the server thread. */
final class ConfigCache {
    final boolean fastPingEnabled;
    final int fastPingTimeoutMs;
    final long fastPingIntervalSeconds;
    final List<String> fastPingTargets;
    final boolean adaptivePerformance;
    final long manualHudRefreshMs;
    final int minimumViewDistance, minimumSimulationDistance;
    final int highPingThreshold, highPingRecoveryThreshold, highPingViewDistance, highPingSimulationDistance;
    final double pressuredMobCapScale, criticalMobCapScale, pressuredMobIntervalScale, criticalMobIntervalScale;
    final String customPrimary, customAccent, customHighlight, customText, customMuted;
    final Map<String, VisualEngine.Palette> customThemes;
    final boolean iconsEnabled;

    ConfigCache(SimpleSmp plugin) {
        var config = plugin.getConfig();
        fastPingEnabled = config.getBoolean("network.fastping.enabled", true);
        fastPingTimeoutMs = Math.max(200, Math.min(5_000, config.getInt("network.fastping.timeout-ms", 1_000)));
        fastPingIntervalSeconds = Math.max(30L, config.getLong("network.fastping.interval-seconds", 60L));
        fastPingTargets = List.copyOf(config.getStringList("network.fastping.targets"));
        adaptivePerformance = config.getBoolean("performance.adaptive.enabled", true);
        manualHudRefreshMs = Math.max(500L, Math.min(1_000L, config.getLong("performance.hud-refresh-ms", 500L)));
        minimumViewDistance = Math.max(2, Math.min(16, config.getInt("performance.chunks.minimum-view-distance", 5)));
        minimumSimulationDistance = Math.max(2, Math.min(12, config.getInt("performance.chunks.minimum-simulation-distance", 3)));
        highPingThreshold = Math.max(80, Math.min(1_000, config.getInt("performance.network.high-ping-ms", 180)));
        highPingRecoveryThreshold = Math.max(50, Math.min(highPingThreshold - 1, config.getInt("performance.network.recovery-ping-ms", 130)));
        highPingViewDistance = Math.max(2, Math.min(16, config.getInt("performance.network.high-ping-view-distance", 6)));
        highPingSimulationDistance = Math.max(2, Math.min(12, config.getInt("performance.network.high-ping-simulation-distance", 4)));
        pressuredMobCapScale = clamp(config.getDouble("performance.mobs.pressured-cap-scale", 0.75), 0.25, 1.0);
        criticalMobCapScale = clamp(config.getDouble("performance.mobs.critical-cap-scale", 0.50), 0.10, pressuredMobCapScale);
        pressuredMobIntervalScale = clamp(config.getDouble("performance.mobs.pressured-interval-scale", 1.5), 1.0, 5.0);
        criticalMobIntervalScale = clamp(config.getDouble("performance.mobs.critical-interval-scale", 2.5), pressuredMobIntervalScale, 10.0);
        customPrimary = config.getString("visual.custom.primary", "&4");
        customAccent = config.getString("visual.custom.accent", "&c");
        customHighlight = config.getString("visual.custom.highlight", "&6");
        customText = config.getString("visual.custom.text", "&f");
        customMuted = config.getString("visual.custom.muted", "&8");
        customThemes = loadThemes(config.getConfigurationSection("visual.themes"));
        iconsEnabled = config.getBoolean("visual.icons.enabled", true);
    }

    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }

    private static Map<String, VisualEngine.Palette> loadThemes(ConfigurationSection section) {
        if (section == null) return Map.of();
        Map<String, VisualEngine.Palette> themes = new LinkedHashMap<>();
        for (String id : section.getKeys(false)) {
            ConfigurationSection value = section.getConfigurationSection(id);
            if (value == null) continue;
            themes.put(id.toLowerCase(Locale.ROOT), new VisualEngine.Palette(
                color(value.getString("primary"), "§4"),
                color(value.getString("accent"), "§c"),
                color(value.getString("highlight"), "§6"),
                color(value.getString("text"), "§f"),
                color(value.getString("muted"), "§8")
            ));
        }
        return Map.copyOf(themes);
    }

    private static String color(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String value = raw.trim();
        if (value.matches("#[0-9a-fA-F]{6}")) return rgb(value.substring(1));
        if (value.matches("(?i)&#[0-9a-f]{6}")) return rgb(value.substring(2));
        value = value.replace('&', '§');
        if (value.matches("(?i)§#[0-9a-f]{6}")) return rgb(value.substring(2));
        if (value.matches("(?i)§[0-9a-fk-or]") || value.matches("(?i)§x(§[0-9a-f]){6}")) return value;
        return fallback;
    }

    private static String rgb(String hex) {
        String value = hex.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder("§x");
        for (int i = 0; i < value.length(); i++) out.append('§').append(value.charAt(i));
        return out.toString();
    }
}
