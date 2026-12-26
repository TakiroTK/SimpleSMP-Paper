package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * X-ray telemetry for SimpleSMP.
 *
 * Actual ore obfuscation is provided by Paper's native Anti-Xray (engine-mode 2).
 * This class adds conservative mining-pattern telemetry; it never bans or kicks.
 */
final class XrayGuard implements Listener {
    private static final long WINDOW_MS = 10 * 60 * 1000L;
    private static final long ALERT_COOLDOWN_MS = 10 * 60 * 1000L;
    private static final int MAX_SAMPLES = 512;

    private final SimpleSmp plugin;
    private final Map<UUID, MiningWindow> windows = new ConcurrentHashMap<>();

    XrayGuard(SimpleSmp plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getConfig().getBoolean("anticheat.xray.enabled", true)) return;
        if (!plugin.isAuthed(player) || player.isOp()
                || (player.getGameMode() != org.bukkit.GameMode.SURVIVAL
                && player.getGameMode() != org.bukkit.GameMode.ADVENTURE)) return;

        Material type = event.getBlock().getType();
        long now = System.currentTimeMillis();
        MiningWindow window = windows.computeIfAbsent(player.getUniqueId(), ignored -> new MiningWindow(now));
        synchronized (window) {
            if (now - window.startedAt >= WINDOW_MS) window.reset(now);
            if (isStone(type)) {
                window.stoneBlocks++;
                window.samples.addLast(new Sample(now, false));
            } else if (isOre(type)) {
                window.ores++;
                if (isHighValue(type)) window.highValueOres++;
                boolean concealed = solidNeighbors(event.getBlock()) >= 5;
                if (concealed) window.concealedOres++;
                window.samples.addLast(new Sample(now, concealed));
                while (window.samples.size() > MAX_SAMPLES) window.samples.removeFirst();

                int minBlocks = Math.max(20, plugin.getConfig().getInt("anticheat.xray.minimum-stone-blocks", 50));
                int minOres = Math.max(4, plugin.getConfig().getInt("anticheat.xray.minimum-ores", 8));
                double ratioLimit = Math.max(0.50, Math.min(1.0,
                        plugin.getConfig().getDouble("anticheat.xray.concealed-ratio", 0.80)));
                double ratio = window.ores == 0 ? 0.0 : (double) window.concealedOres / window.ores;
                if (window.stoneBlocks >= minBlocks && window.ores >= minOres && ratio >= ratioLimit
                        && now - window.lastAlertAt >= ALERT_COOLDOWN_MS) {
                    window.lastAlertAt = now;
                    alertStaff(player, window, ratio);
                }
            }
        }
    }

    private void alertStaff(Player player, MiningWindow window, double ratio) {
        String message = String.format(Locale.ROOT,
                "[XrayGuard] padrão de mineração suspeito: %s | minérios=%d | ocultos=%d | raros=%d | proporção=%.0f%%",
                player.getName(), window.ores, window.concealedOres, window.highValueOres, ratio * 100.0);
        plugin.getLogger().warning(message);
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("simplesmp.staff") || staff.isOp()) {
                plugin.sendStyled(staff, "§c⚠ §f" + message);
            }
        }
        plugin.record(message);
    }

    void report(CommandSender sender, String[] args) {
        String targetName = null;
        if (args.length > 0) {
            int index = args[0].equalsIgnoreCase("xray") ? 1 : 0;
            if (index < args.length) targetName = args[index];
        }
        if (targetName != null) {
            Player target = Bukkit.getPlayerExact(targetName);
            if (target == null) {
                plugin.sendStyled(sender, "§cJogador não encontrado ou offline.");
                return;
            }
            sendReport(sender, target);
            return;
        }

        plugin.sendStyled(sender, "§6XrayGuard §8• §a" + (plugin.getConfig().getBoolean("anticheat.xray.enabled", true) ? "telemetria ativa" : "desativado"));
        plugin.sendStyled(sender, "§7Proteção principal: Paper Anti-Xray engine-mode 2 (configuração do servidor).");
        plugin.sendStyled(sender, "§7Detecção: padrões de mineração e minérios expostos/ocultos; sem punição automática.");
        for (Player online : Bukkit.getOnlinePlayers()) {
            MiningWindow window = windows.get(online.getUniqueId());
            if (window != null) sendReport(sender, online);
        }
    }

    private void sendReport(CommandSender sender, Player player) {
        MiningWindow window = windows.get(player.getUniqueId());
        if (window == null) {
            plugin.sendStyled(sender, "§7" + player.getName() + ": sem amostras de mineração nesta sessão.");
            return;
        }
        synchronized (window) {
            double ratio = window.ores == 0 ? 0.0 : (double) window.concealedOres / window.ores;
            plugin.sendStyled(sender, String.format(Locale.ROOT,
                    "§6[Xray] §f%s §8• §7blocos=%d §8• §7minérios=%d §8• §7ocultos=%d §8• §7raros=%d §8• §7índice=%.0f%%",
                    player.getName(), window.stoneBlocks, window.ores, window.concealedOres,
                    window.highValueOres, ratio * 100.0));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        windows.remove(event.getPlayer().getUniqueId());
    }

    private static int solidNeighbors(Block block) {
        int solid = 0;
        for (BlockFace face : new BlockFace[]{BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH,
                BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST}) {
            if (block.getRelative(face).getType().isSolid()) solid++;
        }
        return solid;
    }

    private static boolean isOre(Material material) {
        String name = material.name();
        return name.endsWith("_ORE") || material == Material.ANCIENT_DEBRIS;
    }

    private static boolean isHighValue(Material material) {
        String name = material.name();
        return name.contains("DIAMOND") || name.contains("EMERALD")
                || material == Material.ANCIENT_DEBRIS;
    }

    private static boolean isStone(Material material) {
        return switch (material) {
            case STONE, DEEPSLATE, COBBLED_DEEPSLATE, TUFF, ANDESITE, DIORITE, GRANITE,
                    NETHERRACK, BLACKSTONE, BASALT, END_STONE, CALCITE, DRIPSTONE_BLOCK,
                    TUFF_BRICKS, POLISHED_TUFF, COBBLESTONE -> true;
            default -> false;
        };
    }

    private static final class MiningWindow {
        long startedAt;
        long lastAlertAt;
        int stoneBlocks;
        int ores;
        int concealedOres;
        int highValueOres;
        final Deque<Sample> samples = new ArrayDeque<>();

        MiningWindow(long now) { startedAt = now; }

        void reset(long now) {
            startedAt = now;
            stoneBlocks = 0;
            ores = 0;
            concealedOres = 0;
            highValueOres = 0;
            samples.clear();
        }
    }

    private record Sample(long timestamp, boolean concealed) {}
}
