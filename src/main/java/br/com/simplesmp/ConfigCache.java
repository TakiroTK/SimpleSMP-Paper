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
    final String customPrimary, customAccent, customHighlight, customText, customMuted;
    final Map<String, VisualEngine.Palette> customThemes;
    final String resourcePackUrl;
    final boolean resourcePackServerEnabled;
    final String resourcePackBindAddress;
    final int resourcePackPort;
    final String resourcePackPublicBaseUrl;
    final List<String> resourcePackMirrors;
    final Map<String, String> resourcePackExpectedSha256;
    final boolean resourcePackRequired;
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
        customThemes = loadThemes(config.getConfigurationSection("visual.themes"));
        resourcePackUrl = config.getString("visual.fonts.resource-pack-url", "");
        resourcePackServerEnabled = config.getBoolean("visual.fonts.server.enabled", false);
        resourcePackBindAddress = config.getString("visual.fonts.server.bind-address", "127.0.0.1");
        resourcePackPort = Math.max(1024, Math.min(65535, config.getInt("visual.fonts.server.port", 8765)));
        resourcePackPublicBaseUrl = config.getString("visual.fonts.server.public-base-url", "").replaceAll("/+$", "");
        resourcePackMirrors = java.util.stream.Stream.concat(
            java.util.stream.Stream.of("https://raw.githubusercontent.com/TakiroTK/SimpleSMP-Paper/7b78ac81923df2f1d5e1506470c046a75f380c7e/public-resourcepacks"),
            config.getStringList("visual.fonts.server.https-mirrors").stream()
        ).distinct().toList();
        Map<String, String> expected = new LinkedHashMap<>();
        ConfigurationSection expectedSection = config.getConfigurationSection("visual.fonts.server.expected-sha256");
        // Bukkit treats dots in YAML keys as path separators. Thus "26.1" can
        // appear as nested sections ("26" -> "1") instead of one direct key.
        // Flatten the complete subtree so version identifiers are reconstructed
        // before validating their optional SHA-256 values.
        if (expectedSection != null) loadExpectedSha256(expectedSection, "", expected, plugin);
        resourcePackExpectedSha256 = Map.copyOf(expected);
        resourcePackRequired = config.getBoolean("visual.fonts.required", false);
        resourcePackFormat = Math.max(1, config.getInt("visual.fonts.pack-format", 64));
        defaultFont = config.getString("visual.fonts.default", "bitmap");
        iconsEnabled = config.getBoolean("visual.icons.enabled", true);
    }

    private static void loadExpectedSha256(ConfigurationSection section, String prefix,
                                             Map<String, String> target, SimpleSmp plugin) {
        // Iterate direct values rather than section.get(path): Bukkit interprets
        // dots in keys as path separators, while Minecraft versions contain dots.
        for (Map.Entry<String, Object> entry : section.getValues(false).entrySet()) {
            String key = entry.getKey();
            String version = prefix.isEmpty() ? key : prefix + "." + key;
            Object raw = entry.getValue();
            if (raw instanceof ConfigurationSection nested) {
                loadExpectedSha256(nested, version, target, plugin);
                continue;
            }
            String digest = raw == null ? "" : String.valueOf(raw).trim();
            if (digest.isEmpty()) continue;
            if (!digest.matches("(?i)[a-f0-9]{64}")) {
                plugin.getLogger().warning("SHA-256 inválido para resource pack " + version
                    + "; valor ignorado. Use exatamente 64 caracteres hexadecimais ou deixe vazio.");
                continue;
            }
            target.put(version, digest.toLowerCase(Locale.ROOT));
        }
    }

    private static Map<String, VisualEngine.Palette> loadThemes(ConfigurationSection section) {
        if (section == null) return Map.of();
        Map<String, VisualEngine.Palette> themes = new LinkedHashMap<>();
        for (String id : section.getKeys(false)) {
            ConfigurationSection value = section.getConfigurationSection(id);
            if (value == null) continue;
            themes.put(id.toLowerCase(Locale.ROOT), new VisualEngine.Palette(
                color(value.getString("primary"), "§5"),
                color(value.getString("accent"), "§d"),
                color(value.getString("highlight"), "§6"),
                color(value.getString("text"), "§f"),
                color(value.getString("muted"), "§8")
            ));
        }
        return Map.copyOf(themes);
    }

    private static String color(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String value = raw.replace('&', '§');
        return value.matches("§[0-9a-fk-or]") ? value : fallback;
    }
}
