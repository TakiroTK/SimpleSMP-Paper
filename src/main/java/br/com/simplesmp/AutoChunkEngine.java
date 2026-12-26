package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletionException;

/**
 * SimpleSMP Frontier: native world preparation with a resumable radial frontier.
 * It can operate with players online, protects their active area, and adapts its
 * workload to server health. It is not a wrapper around another chunk plugin.
 */
final class AutoChunkEngine implements Listener {
    private static final String ROOT = "performance.chunks.frontier";
    private final SimpleSmp plugin;
    private final File stateFile;
    private final YamlConfiguration stateData;
    private final Map<UUID, Frontier> frontiers = new LinkedHashMap<>();
    private BukkitTask runner;
    private boolean generating;
    private int worldTurn;
    private long nextOnlineWork;

    AutoChunkEngine(SimpleSmp plugin) {
        this.plugin = plugin;
        this.stateFile = new File(plugin.getDataFolder(), "frontier-state.yml");
        File previousState = new File(plugin.getDataFolder(), "chunk-prewarm.yml");
        this.stateData = YamlConfiguration.loadConfiguration(
                stateFile.isFile() ? stateFile : previousState);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    void start() {
        plugin.getConfig().addDefault(ROOT + ".enabled", true);
        plugin.getConfig().addDefault(ROOT + ".radius", 64);
        plugin.getConfig().addDefault(ROOT + ".safe-distance", 8);
        plugin.getConfig().addDefault(ROOT + ".minimum-tps", 19.2);
        plugin.getConfig().addDefault(ROOT + ".maximum-memory", 0.82);
        plugin.getConfig().addDefault(ROOT + ".online-delay-ms", 5000L);
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
        if (!plugin.getConfig().getBoolean(ROOT + ".enabled", true)) return;
        for (World world : Bukkit.getWorlds()) register(world);
        if (!frontiers.isEmpty()) schedule();
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        if (!plugin.getConfig().getBoolean(ROOT + ".enabled", true)) return;
        register(event.getWorld());
        schedule();
    }

    private void register(World world) {
        frontiers.computeIfAbsent(world.getUID(), ignored -> readFrontier(world));
    }

    private void schedule() {
        if (runner == null && plugin.isEnabled())
            runner = Bukkit.getScheduler().runTaskTimer(plugin, this::step, 60L, 10L);
    }

    private void step() {
        if (generating || !plugin.isEnabled() || frontiers.isEmpty()) return;
        boolean online = !Bukkit.getOnlinePlayers().isEmpty();
        long now = System.currentTimeMillis();
        if (online && now < nextOnlineWork) return;

        double tps = Bukkit.getTPS()[0];
        Runtime memory = Runtime.getRuntime();
        double usedRatio = memory.maxMemory() <= 0 ? 0
                : (double) (memory.totalMemory() - memory.freeMemory()) / memory.maxMemory();
        double minimumTps = plugin.getConfig().getDouble(ROOT + ".minimum-tps", 19.2);
        double maximumMemory = plugin.getConfig().getDouble(ROOT + ".maximum-memory", 0.82);
        if (online) {
            minimumTps = Math.max(19.0, minimumTps);
            maximumMemory = Math.min(0.82, maximumMemory);
        }
        if (tps < minimumTps || usedRatio > maximumMemory) return;
        if ("protected".equals(plugin.performanceProfile) || "emergency".equals(plugin.performanceProfile)) return;
        var os = ManagementFactory.getOperatingSystemMXBean();
        if (os instanceof com.sun.management.OperatingSystemMXBean cpu) {
            double load = cpu.getCpuLoad();
            if (Double.isFinite(load) && load > (online ? 0.68 : 0.84)) return;
        }

        List<World> loaded = new ArrayList<>(Bukkit.getWorlds());
        for (World world : loaded) register(world);
        Frontier frontier = nextFrontier(loaded);
        if (frontier == null) {
            persist();
            if (runner != null) runner.cancel();
            runner = null;
            plugin.getLogger().info("SimpleSMP Frontier: preparação dos mundos concluída.");
            return;
        }
        World world = Bukkit.getWorld(frontier.worldId);
        if (world == null) return;

        int diameter = frontier.radius * 2 + 1;
        int area = diameter * diameter;
        int inspected = 0;
        while (frontier.cursor < area && inspected++ < 192) {
            int index = frontier.cursor;
            int x = frontier.centerX + index % diameter - frontier.radius;
            int z = frontier.centerZ + index / diameter - frontier.radius;
            if (!insideCircle(frontier, x, z) || world.isChunkGenerated(x, z)) {
                frontier.cursor++;
                continue;
            }
            if (insidePlayerBuffer(world, x, z)) {
                frontier.waiting.add(index);
                frontier.cursor++;
                continue;
            }
            request(world, frontier, x, z, index, false);
            return;
        }
        if (frontier.cursor < area) {
            persist();
            return;
        }

        for (int index : List.copyOf(frontier.waiting)) {
            int x = frontier.centerX + index % diameter - frontier.radius;
            int z = frontier.centerZ + index / diameter - frontier.radius;
            if (world.isChunkGenerated(x, z)) {
                frontier.waiting.remove(index);
                continue;
            }
            if (insidePlayerBuffer(world, x, z)) continue;
            request(world, frontier, x, z, index, true);
            return;
        }
        if (frontier.waiting.isEmpty()) {
            frontier.finished = true;
            persist();
        } else persist();
    }

    private Frontier nextFrontier(List<World> worlds) {
        if (worlds.isEmpty()) return null;
        for (int i = 0; i < worlds.size(); i++) {
            World world = worlds.get(Math.floorMod(worldTurn++, worlds.size()));
            Frontier candidate = frontiers.get(world.getUID());
            if (candidate != null && !candidate.finished) return candidate;
        }
        return null;
    }

    private static boolean insideCircle(Frontier frontier, int x, int z) {
        long dx = (long) x - frontier.centerX;
        long dz = (long) z - frontier.centerZ;
        return dx * dx + dz * dz <= (long) frontier.radius * frontier.radius;
    }

    private boolean insidePlayerBuffer(World world, int x, int z) {
        int safe = Math.max(2, Math.min(32, plugin.getConfig().getInt(ROOT + ".safe-distance", 8)));
        int safeSquared = safe * safe;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld() != world) continue;
            int px = player.getLocation().getBlockX() >> 4;
            int pz = player.getLocation().getBlockZ() >> 4;
            int dx = px - x, dz = pz - z;
            if (dx * dx + dz * dz <= safeSquared) return true;
        }
        return false;
    }

    private void request(World world, Frontier frontier, int x, int z, int index, boolean waiting) {
        generating = true;
        frontier.pendingIndex = index;
        frontier.pendingWaiting = waiting;
        if (!Bukkit.getOnlinePlayers().isEmpty())
            nextOnlineWork = System.currentTimeMillis()
                    + Math.max(3000L, plugin.getConfig().getLong(ROOT + ".online-delay-ms", 5000L));
        world.getChunkAtAsync(x, z, true).whenComplete((chunk, failure) -> {
            if (!plugin.isEnabled()) return;
            try {
                Bukkit.getScheduler().runTask(plugin, () -> finish(world, frontier, x, z, failure));
            } catch (RuntimeException ignored) {
                // Shutdown can race with an asynchronous chunk completion.
            }
        });
    }

    private void finish(World world, Frontier frontier, int x, int z, Throwable failure) {
        generating = false;
        if (!plugin.isEnabled()) return;
        int index = frontier.pendingIndex;
        if (failure == null) {
            if (frontier.pendingWaiting) frontier.waiting.remove(index);
            else frontier.cursor++;
            if (!insidePlayerBuffer(world, x, z)) world.unloadChunkRequest(x, z);
            if ((frontier.cursor & 15) == 0) persist();
        } else {
            Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                    ? failure.getCause() : failure;
            if (frontier.pendingWaiting) frontier.waiting.add(index);
            plugin.getLogger().fine("Frontier adiou uma região em " + world.getName()
                    + " [" + x + ", " + z + "]: " + cause.getClass().getSimpleName());
        }
    }

    private Frontier readFrontier(World world) {
        WorldBorder border = world.getWorldBorder();
        int centerX = (int) Math.floor(border.getCenter().getX() / 16.0);
        int centerZ = (int) Math.floor(border.getCenter().getZ() / 16.0);
        int configured = Math.max(8, Math.min(128, plugin.getConfig().getInt(ROOT + ".radius", 64)));
        int borderRadius = (int) Math.ceil(border.getSize() / 32.0);
        int radius = Math.max(8, Math.min(configured, borderRadius));
        String key = "worlds." + world.getUID();
        boolean compatible = stateData.getInt(key + ".center-x", Integer.MIN_VALUE) == centerX
                && stateData.getInt(key + ".center-z", Integer.MIN_VALUE) == centerZ
                && stateData.getInt(key + ".radius", -1) == radius;
        Frontier frontier = new Frontier(world.getUID(), centerX, centerZ, radius,
                compatible ? Math.max(0, stateData.getInt(key + ".cursor", 0)) : 0,
                compatible && stateData.getBoolean(key + ".finished",
                        stateData.getBoolean(key + ".complete", false)));
        if (compatible) {
            List<Integer> waiting = stateData.getIntegerList(key + ".waiting");
            if (waiting.isEmpty()) waiting = stateData.getIntegerList(key + ".deferred");
            frontier.waiting.addAll(waiting);
        }
        return frontier;
    }

    private void persist() {
        for (Frontier frontier : frontiers.values()) {
            String key = "worlds." + frontier.worldId;
            stateData.set(key + ".center-x", frontier.centerX);
            stateData.set(key + ".center-z", frontier.centerZ);
            stateData.set(key + ".radius", frontier.radius);
            stateData.set(key + ".cursor", frontier.cursor);
            stateData.set(key + ".waiting", new ArrayList<>(frontier.waiting));
            stateData.set(key + ".finished", frontier.finished);
        }
        try {
            File temporary = new File(plugin.getDataFolder(), "frontier-state.yml.tmp");
            Files.writeString(temporary.toPath(), stateData.saveToString());
            try {
                Files.move(temporary.toPath(), stateFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary.toPath(), stateFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            plugin.getLogger().warning("SimpleSMP Frontier não conseguiu salvar o progresso: " + error.getMessage());
        }
    }

    private static final class Frontier {
        final UUID worldId;
        final int centerX, centerZ, radius;
        final Set<Integer> waiting = new LinkedHashSet<>();
        int cursor, pendingIndex;
        boolean pendingWaiting, finished;

        Frontier(UUID worldId, int centerX, int centerZ, int radius, int cursor, boolean finished) {
            this.worldId = worldId;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.radius = radius;
            this.cursor = cursor;
            this.finished = finished;
        }
    }
}