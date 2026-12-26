package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;

/**
 * Conservative, fully automatic chunk pre-generation.
 * It runs while players are online, but only pre-generates chunks outside their
 * configurable safety radius. Work is throttled by TPS and memory pressure.
 */
final class AutoChunkEngine implements Listener {
    private final SimpleSmp plugin;
    private final File progressFile;
    private final YamlConfiguration progress;
    private final Map<UUID, WorldProgress> worlds = new LinkedHashMap<>();
    private BukkitTask task;
    private boolean inFlight;
    private int worldCursor;
    private long nextOnlineChunkAt;

    AutoChunkEngine(SimpleSmp plugin) {
        this.plugin = plugin;
        this.progressFile = new File(plugin.getDataFolder(), "chunk-prewarm.yml");
        this.progress = YamlConfiguration.loadConfiguration(progressFile);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    void start() {
        plugin.getConfig().addDefault("performance.chunks.auto-pregen.enabled", true);
        plugin.getConfig().addDefault("performance.chunks.auto-pregen.radius-chunks", 64);
        plugin.getConfig().addDefault("performance.chunks.auto-pregen.minimum-tps", 19.3);
        plugin.getConfig().addDefault("performance.chunks.auto-pregen.maximum-memory-ratio", 0.82);
        plugin.getConfig().addDefault("performance.chunks.auto-pregen.skip-player-radius-chunks", 8);
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
        if (!plugin.getConfig().getBoolean("performance.chunks.auto-pregen.enabled", true)) return;
        startRunner();
    }

    private void startRunner() {
        if (task == null && plugin.isEnabled())
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::pulse, 60L, 10L);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        WorldProgress state = loadProgress(world);
        worlds.put(world.getUID(), state);
        if (!state.complete && plugin.getConfig().getBoolean("performance.chunks.auto-pregen.enabled", true))
            startRunner();
    }

    private void pulse() {
        if (task == null || inFlight || !plugin.isEnabled()) return;
        double tps = Bukkit.getTPS()[0];
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        double memoryRatio = runtime.maxMemory() <= 0 ? 0.0 : (double) used / runtime.maxMemory();
        double minimumTps = plugin.getConfig().getDouble("performance.chunks.auto-pregen.minimum-tps", 19.0);
        boolean playersOnline = !Bukkit.getOnlinePlayers().isEmpty();
        if (playersOnline) minimumTps = Math.max(minimumTps, 19.0);
        if (playersOnline && System.currentTimeMillis() < nextOnlineChunkAt) return;
        var osBean = ManagementFactory.getOperatingSystemMXBean();
        if (osBean instanceof com.sun.management.OperatingSystemMXBean extended) {
            double cpu = extended.getCpuLoad();
            if (Double.isFinite(cpu) && cpu >= (playersOnline ? 0.68 : 0.82)) return;
        }
        if (plugin.performanceProfile != null
                && (plugin.performanceProfile.equals("protected") || plugin.performanceProfile.equals("emergency"))) return;
        if (tps < minimumTps
                || memoryRatio > Math.min(plugin.getConfig().getDouble("performance.chunks.auto-pregen.maximum-memory-ratio", 0.82), playersOnline ? 0.82 : 0.88)) return;

        for (World world : Bukkit.getWorlds()) {
            worlds.computeIfAbsent(world.getUID(), ignored -> loadProgress(world));
        }
        if (worlds.isEmpty()) return;

        WorldProgress state = nextIncompleteWorld();
        if (state == null) {
            saveProgress();
            task.cancel();
            task = null;
            plugin.getLogger().info("Pré-geração automática concluída; mecanismo encerrado.");
            return;
        }
        World world = Bukkit.getWorld(state.worldId);
        if (world == null) return;

        int diameter = state.radius * 2 + 1;
        int total = diameter * diameter;
        int scanBudget = 128;
        while (state.cursor < total && scanBudget-- > 0) {
            int index = state.cursor;
            int x = state.centerX + (index % diameter) - state.radius;
            int z = state.centerZ + (index / diameter) - state.radius;
            if ((long) (x - state.centerX) * (x - state.centerX)
                    + (long) (z - state.centerZ) * (z - state.centerZ) > (long) state.radius * state.radius
                    || world.isChunkGenerated(x, z)) {
                state.cursor++;
                continue;
            }
            if (nearOnlinePlayer(world, x, z)) {
                state.deferred.add(index);
                state.cursor++;
                continue;
            }
            launch(world, state, x, z, index, false);
            return;
        }
        if (state.cursor < total) { saveProgress(); return; }

        // Revisit skipped chunks as soon as players move away; one occupied spawn chunk
        // can never block the rest of the world's pre-generation.
        for (int index : List.copyOf(state.deferred)) {
            int x = state.centerX + (index % diameter) - state.radius;
            int z = state.centerZ + (index / diameter) - state.radius;
            if (world.isChunkGenerated(x, z)) {
                state.deferred.remove(index);
                continue;
            }
            if (nearOnlinePlayer(world, x, z)) continue;
            launch(world, state, x, z, index, true);
            return;
        }
        if (state.deferred.isEmpty()) {
            state.complete = true;
            saveProgress();
        } else {
            saveProgress();
        }
    }

    private boolean nearOnlinePlayer(World world, int chunkX, int chunkZ) {
        int radius = Math.max(2, Math.min(32,
                plugin.getConfig().getInt("performance.chunks.auto-pregen.skip-player-radius-chunks", 8)));
        int radiusSquared = radius * radius;
        for (org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld() != world) continue;
            int dx = player.getLocation().getBlockX() >> 4;
            int dz = player.getLocation().getBlockZ() >> 4;
            int x = dx - chunkX, z = dz - chunkZ;
            if (x * x + z * z <= radiusSquared) return true;
        }
        return false;
    }

    private void launch(World world, WorldProgress state, int x, int z, int index, boolean deferred) {
        inFlight = true;
        if (!Bukkit.getOnlinePlayers().isEmpty())
            nextOnlineChunkAt = System.currentTimeMillis() + Math.max(5_000L,
                    plugin.getConfig().getLong("performance.chunks.auto-pregen.online-interval-ms", 5_000L));
        state.inFlightIndex = index;
        state.inFlightDeferred = deferred;
        world.getChunkAtAsync(x, z, true).whenComplete((chunk, failure) -> {
            if (!plugin.isEnabled()) return;
            try {
                Bukkit.getScheduler().runTask(plugin, () -> complete(world, state, x, z, failure));
            } catch (RuntimeException ignored) {
                // Server shutdown may race with an asynchronous chunk completion.
            }
        });
    }
    private void complete(World world, WorldProgress state, int x, int z, Throwable failure) {
        inFlight = false;
        if (!plugin.isEnabled()) return;
        int index = state.inFlightIndex;
        boolean deferred = state.inFlightDeferred;
        if (failure == null) {
            if (deferred) state.deferred.remove(index);
            else state.cursor++;
            if ((deferred ? state.deferred.size() : state.cursor) % 16 == 0) saveProgress();
            if (!nearOnlinePlayer(world, x, z)) world.unloadChunkRequest(x, z);
        } else {
            Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                    ? failure.getCause() : failure;
            if (deferred) state.deferred.add(index);
            plugin.getLogger().fine("Pré-geração de chunk adiada em " + world.getName()
                    + " [" + x + "," + z + "]: " + cause.getClass().getSimpleName());
        }
    }

    private WorldProgress nextIncompleteWorld() {
        World[] loaded = Bukkit.getWorlds().toArray(World[]::new);
        if (loaded.length == 0) return null;
        for (int i = 0; i < loaded.length; i++) {
            World world = loaded[Math.floorMod(worldCursor++, loaded.length)];
            WorldProgress state = worlds.get(world.getUID());
            if (state != null && !state.complete) return state;
        }
        return null;
    }

    private WorldProgress loadProgress(World world) {
        WorldBorder border = world.getWorldBorder();
        int centerX = (int) Math.floor(border.getCenter().getX() / 16.0);
        int centerZ = (int) Math.floor(border.getCenter().getZ() / 16.0);
        int configuredRadius = Math.max(8, Math.min(128,
                plugin.getConfig().getInt("performance.chunks.auto-pregen.radius-chunks", 64)));
        int borderRadius = (int) Math.ceil(border.getSize() / 32.0);
        int radius = Math.max(8, Math.min(configuredRadius, borderRadius));
        String key = "worlds." + world.getUID();
        boolean compatible = progress.getInt(key + ".center-x", Integer.MIN_VALUE) == centerX
                && progress.getInt(key + ".center-z", Integer.MIN_VALUE) == centerZ
                && progress.getInt(key + ".radius", -1) == radius;
        int cursor = compatible ? Math.max(0, progress.getInt(key + ".cursor", 0)) : 0;
        boolean complete = compatible && progress.getBoolean(key + ".complete", false);
        WorldProgress state = new WorldProgress(world.getUID(), centerX, centerZ, radius, cursor, complete);
        if (compatible) state.deferred.addAll(progress.getIntegerList(key + ".deferred"));
        return state;
    }

    private void saveProgress() {
        for (WorldProgress state : worlds.values()) {
            String key = "worlds." + state.worldId;
            progress.set(key + ".center-x", state.centerX);
            progress.set(key + ".center-z", state.centerZ);
            progress.set(key + ".radius", state.radius);
            progress.set(key + ".cursor", state.cursor);
            progress.set(key + ".deferred", new java.util.ArrayList<>(state.deferred));
            progress.set(key + ".complete", state.complete);
        }
        try {
            File temporary = new File(plugin.getDataFolder(), "chunk-prewarm.yml.tmp");
            Files.writeString(temporary.toPath(), progress.saveToString());
            try {
                Files.move(temporary.toPath(), progressFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary.toPath(), progressFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            plugin.getLogger().warning("Não foi possível salvar o progresso da pré-geração: " + ex.getMessage());
        }
    }

    private static final class WorldProgress {
        final UUID worldId;
        final int centerX;
        final int centerZ;
        final int radius;
        int cursor;
        int inFlightIndex;
        boolean inFlightDeferred;
        final Set<Integer> deferred = new LinkedHashSet<>();
        boolean complete;

        WorldProgress(UUID worldId, int centerX, int centerZ, int radius, int cursor, boolean complete) {
            this.worldId = worldId;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.radius = radius;
            this.cursor = cursor;
            this.complete = complete;
        }
    }
}
