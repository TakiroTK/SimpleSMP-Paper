package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Installs Paper's native Anti-Xray defaults and updates existing per-world overrides
 * without replacing unrelated server settings. Paper reads these files before plugins load,
 * so changes become active on the next full restart.
 */
final class PaperAntiXrayInstaller {
    private static final String ROOT = "anticheat.anti-xray";
    private static final List<String> HIDDEN_BLOCKS = List.of(
            "copper_ore", "deepslate_copper_ore", "raw_copper_block",
            "iron_ore", "deepslate_iron_ore", "raw_iron_block",
            "gold_ore", "deepslate_gold_ore",
            "coal_ore", "deepslate_coal_ore",
            "lapis_ore", "deepslate_lapis_ore",
            "redstone_ore", "deepslate_redstone_ore",
            "diamond_ore", "deepslate_diamond_ore",
            "emerald_ore", "deepslate_emerald_ore",
            "nether_gold_ore", "nether_quartz_ore", "ancient_debris"
    );
    private static final List<String> REPLACEMENT_BLOCKS = List.of(
            "chest", "ender_chest", "amethyst_block", "andesite", "budding_amethyst",
            "calcite", "coal_ore", "deepslate_coal_ore", "deepslate", "diorite",
            "dirt", "emerald_ore", "deepslate_emerald_ore", "granite", "gravel",
            "oak_planks", "smooth_basalt", "stone", "tuff", "netherrack",
            "blackstone", "basalt"
    );

    private PaperAntiXrayInstaller() { }

    static void apply(JavaPlugin plugin) {
        File serverRoot = plugin.getDataFolder().getAbsoluteFile().getParentFile().getParentFile();
        File defaults = new File(serverRoot, "config/paper-world-defaults.yml");
        if (!defaults.isFile()) {
            plugin.getLogger().info("Paper Anti-Xray automático: config/paper-world-defaults.yml não encontrado; configuração nativa ignorada.");
            return;
        }

        int changed = 0;
        try {
            if (applyFile(defaults)) changed++;
            for (World world : Bukkit.getWorlds()) {
                File worldFolder = world.getWorldFolder();
                File legacyOverride = new File(worldFolder, "paper-world.yml");
                if (legacyOverride.isFile() && applyFile(legacyOverride)) changed++;

                File dimensionOverride = new File(new File(new File(worldFolder, "dimensions"),
                        world.getKey().getNamespace()), world.getKey().getKey() + "/paper-world.yml");
                if (dimensionOverride.isFile() && !dimensionOverride.equals(legacyOverride)
                        && applyFile(dimensionOverride)) changed++;
            }
            if (changed == 0) {
                plugin.getLogger().info("Paper Anti-Xray já está configurado com engine-mode 2; nenhum arquivo precisou ser alterado.");
            } else {
                plugin.getLogger().warning("Paper Anti-Xray engine-mode 2 configurado automaticamente em "
                        + changed + " arquivo(s). Backups .simplesmp-backup criados antes da alteração. "
                        + "As configurações serão carregadas após o próximo reinício completo.");
            }
        } catch (Exception error) {
            plugin.getLogger().severe("Não foi possível configurar Paper Anti-Xray automaticamente: " + error.getMessage());
        }
    }

    private static boolean applyFile(File configFile) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(true);
        yaml.load(configFile);

        boolean changed = !yaml.getBoolean(ROOT + ".enabled", false)
                || yaml.getInt(ROOT + ".engine-mode", 1) != 2
                || yaml.getInt(ROOT + ".max-block-height", 64) != 320
                || yaml.getInt(ROOT + ".update-radius", 2) != 2
                || yaml.getBoolean(ROOT + ".use-permission", false)
                || !yaml.getStringList(ROOT + ".hidden-blocks").equals(HIDDEN_BLOCKS)
                || !yaml.getStringList(ROOT + ".replacement-blocks").equals(REPLACEMENT_BLOCKS)
                || yaml.getBoolean(ROOT + ".lava-obscures", true);
        if (!changed) return false;

        File backup = new File(configFile.getParentFile(), configFile.getName() + ".simplesmp-backup");
        if (!backup.exists()) Files.copy(configFile.toPath(), backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);

        yaml.set(ROOT + ".enabled", true);
        yaml.set(ROOT + ".engine-mode", 2);
        yaml.set(ROOT + ".max-block-height", 320);
        yaml.set(ROOT + ".update-radius", 2);
        yaml.set(ROOT + ".lava-obscures", false);
        yaml.set(ROOT + ".use-permission", false);
        yaml.set(ROOT + ".hidden-blocks", HIDDEN_BLOCKS);
        yaml.set(ROOT + ".replacement-blocks", REPLACEMENT_BLOCKS);

        File temporary = new File(configFile.getParentFile(), configFile.getName() + ".simplesmp.tmp");
        yaml.save(temporary);
        try {
            Files.move(temporary.toPath(), configFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary.toPath(), configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return true;
    }
}
