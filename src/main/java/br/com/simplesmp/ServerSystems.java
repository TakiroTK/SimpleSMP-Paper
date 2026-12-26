package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.World;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Independent server policy layer: per-player totems, server-wide Mace ownership,
 * banned-shop substitution and conservative entity cleanup.
 */
final class ServerSystems implements Listener {
    private final SimpleSmp plugin;
    private BukkitTask cleanupTask;
    private final AutoChunkEngine chunkEngine;
    final TotemLimiter totemLimiter;
    private static final String OWNER_PATH = "items.mace.owners";

    ServerSystems(SimpleSmp plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getConfig().addDefault("security.operator-bypass.enabled", true);
        plugin.getConfig().addDefault("items.totem.enabled", true);
        plugin.getConfig().addDefault("items.totem.default-limit", 1);
        plugin.getConfig().addDefault("items.totem.operator-bypass.enabled", true);
        plugin.getConfig().addDefault("items.mace.enabled", true);
        plugin.getConfig().addDefault("items.mace.server-limit", 3);
        plugin.getConfig().addDefault("cleanup.interval-seconds", 600);
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();
        totemLimiter = new TotemLimiter(plugin);
        for (Player player : Bukkit.getOnlinePlayers()) reconcileMace(player);
        scheduleCleanup();
        chunkEngine = new AutoChunkEngine(plugin);
        chunkEngine.start();
    }

    private void sendStyled(CommandSender sender, String message) {
        sender.sendMessage(plugin.visuals.component(plugin.stylizeLegacy(message)));
    }

    private boolean bypass(Player player) {
        return plugin.operatorBypass(player); // Existing global OP bypass remains for other systems.
    }

    private boolean totemBypass(Player player) { return totemLimiter.bypasses(player); }

    private boolean staff(CommandSender sender) {
        if (!(sender.isOp() || sender.hasPermission("simplesmp.staff"))) return false;
        return !(sender instanceof Player player) || plugin.staffVerified(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void command(PlayerCommandPreprocessEvent event) {
        String raw = event.getMessage().trim();
        if (!raw.startsWith("/")) return;
        String[] args = raw.substring(1).split("\\s+");
        if (args.length == 0) return;
        String command = args[0].toLowerCase(Locale.ROOT);
        int namespace = command.indexOf(':');
        if (namespace >= 0) command = command.substring(namespace + 1);
        command = switch (command) {
            case "totems" -> "totemlimit";
            case "macectrl" -> "macelimit";
            default -> command;
        };
        if (!Set.of("totemlimit", "macelimit", "mobclean", "groundclean", "entityclean").contains(command)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        execute(player, command, Arrays.copyOfRange(args, 1, args.length));
    }

    void execute(CommandSender sender, String command, String[] args) {
        if (sender instanceof Player) plugin.commandCount++;
        if (!staff(sender)) {
            sendStyled(sender, "§cConclua a autenticação e o 2FA para usar este comando.");
            return;
        }
        String[] fullArgs = new String[args.length + 1];
        fullArgs[0] = command;
        System.arraycopy(args, 0, fullArgs, 1, args.length);
        try {
            switch (command) {
                case "totemlimit" -> totemCommand(sender, fullArgs);
                case "macelimit" -> maceCommand(sender, fullArgs);
                case "mobclean" -> sendStyled(sender, "§aLimpeza concluída: " + cleanHostiles() + " mobs hostis removidos.");
                case "groundclean" -> sendStyled(sender, "§aLimpeza concluída: " + cleanGround() + " entidades de chão/projéteis removidas.");
                case "entityclean" -> sendStyled(sender, "§aLimpeza concluída: " + (cleanHostiles() + cleanGround()) + " entidades removidas.");
            }
        } catch (IllegalArgumentException ex) {
            sendStyled(sender, "§c" + ex.getMessage());
        }
    }

    private void totemCommand(CommandSender sender, String[] args) {
        totemLimiter.execute(sender, java.util.Arrays.copyOfRange(args, 1, args.length));
    }

    private void maceCommand(CommandSender sender, String[] args) {
        if (args.length < 2 || args[1].equalsIgnoreCase("help")) {
            sendStyled(sender, "§4§lSIMPLESMP §8» §cLIMITADOR DE MACE");
            sendStyled(sender, "§c/macelimit on|off §8— §fAtivar ou desativar o controle.");
            sendStyled(sender, "§c/macelimit status §8— §fVer estado, vagas e jogadores reservados.");
            sendStyled(sender, "§c/macelimit set <n> §8— §fDefinir quantos jogadores podem possuir Mace.");
            sendStyled(sender, "§7Cada jogador pode manter 1 Mace. OP ignora os limites.");
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "on", "off" -> {
                boolean enabled = args[1].equalsIgnoreCase("on");
                plugin.getConfig().set("items.mace.enabled", enabled);
                plugin.saveConfig();
                sendStyled(sender, "§aLimitador global de Mace " + (enabled ? "ativado." : "desativado."));
            }
            case "status" -> sendStyled(sender, "§6Mace: " + (plugin.getConfig().getBoolean("items.mace.enabled", true) ? "§aON" : "§cOFF")
                    + " §7• limite de jogadores: " + plugin.getConfig().getInt("items.mace.server-limit", 3)
                    + " §7• jogadores reservados: " + owners().size());
            case "set" -> {
                requireArgs(args, 3, "/macelimit set <quantidade>");
                int limit = parseLimit(args[2], 0, 200);
                plugin.getConfig().set("items.mace.server-limit", limit);
                plugin.saveConfig();
                sendStyled(sender, "§aLimite global de Mace definido para " + limit + " jogadores.");
            }
            default -> throw new IllegalArgumentException("Use on, off, status ou set.");
        }
    }

    private void requireArgs(String[] args, int count, String usage) {
        if (args.length < count) throw new IllegalArgumentException("Uso: " + usage);
    }

    private int parseLimit(String value, int min, int max) {
        try {
            int n = Integer.parseInt(value);
            if (n < min || n > max) throw new NumberFormatException();
            return n;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Quantidade inválida. Use um número entre " + min + " e " + max + ".");
        }
    }

    private int totemLimit(Player player) { return totemLimiter.limit(player); }

    private int count(Player player, Material material) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == material) count += stack.getAmount();
        }
        return count;
    }

    void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            enforceTotems(player);
            reconcileMace(player);
        }
    }

    private void enforceTotems(Player player) { totemLimiter.enforce(player); }

    private Set<String> owners() {
        return new HashSet<>(plugin.getConfig().getStringList(OWNER_PATH));
    }

    private boolean ownsMace(Player player) {
        return owners().contains(player.getUniqueId().toString());
    }

    private void reserveMace(Player player) {
        Set<String> owners = owners();
        owners.add(player.getUniqueId().toString());
        plugin.getConfig().set(OWNER_PATH, new ArrayList<>(owners));
        plugin.saveConfig();
    }

    private boolean mayAcquireMace(Player player) {
        if (bypass(player) || !plugin.getConfig().getBoolean("items.mace.enabled", true)) return true;
        if (ownsMace(player)) return true;
        int limit = Math.max(0, plugin.getConfig().getInt("items.mace.server-limit", 3));
        return owners().size() < limit;
    }

    private void reconcileMace(Player player) {
        if (bypass(player)) return;
        int amount = count(player, Material.MACE);
        if (amount > 1) {
            int remove = amount - 1;
            for (int slot = player.getInventory().getSize() - 1; slot >= 0 && remove > 0; slot--) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack == null || stack.getType() != Material.MACE) continue;
                player.getInventory().setItem(slot, null);
                remove--;
            }
        }
        if (count(player, Material.MACE) > 0) {
            if (mayAcquireMace(player)) reserveMace(player);
            else {
                for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (stack != null && stack.getType() == Material.MACE) player.getInventory().setItem(slot, null);
                }
                sendStyled(player, "§cO limite global de Maces já foi atingido.");
            }
        } else {
            Set<String> owners = owners();
            if (owners.remove(player.getUniqueId().toString())) {
                plugin.getConfig().set(OWNER_PATH, new ArrayList<>(owners));
                plugin.saveConfig();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void pickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Material type = event.getItem().getItemStack().getType();
        if (type == Material.TOTEM_OF_UNDYING && !totemBypass(player)
                && plugin.getConfig().getBoolean("items.totem.enabled", true)
                && count(player, type) >= totemLimit(player)) {
            event.setCancelled(true);
            return;
        }
        if (type == Material.MACE && !bypass(player) && !mayAcquireMace(player)) {
            event.setCancelled(true);
            sendStyled(player, "§cO limite global de Maces já foi atingido.");
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (type == Material.MACE && !bypass(player)) reconcileMace(player);
            if (type == Material.TOTEM_OF_UNDYING && !totemBypass(player)) enforceTotems(player);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void craft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack result = event.getRecipe().getResult();
        if (result.getType() == Material.MACE && !bypass(player) && !mayAcquireMace(player)) {
            event.setCancelled(true);
            sendStyled(player, "§cO limite global de Maces já foi atingido.");
        } else if (result.getType() == Material.TOTEM_OF_UNDYING && !totemBypass(player)
                && plugin.getConfig().getBoolean("items.totem.enabled", true)
                && count(player, result.getType()) + result.getAmount() > totemLimit(player)) {
            event.setCancelled(true);
            sendStyled(player, "§cSeu limite de Totem foi atingido.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void click(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (!totemBypass(player)) enforceTotems(player);
            if (!bypass(player)) reconcileMace(player);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void drag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (!totemBypass(player)) enforceTotems(player);
            if (!bypass(player)) reconcileMace(player);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void open(InventoryOpenEvent event) {
        String title = event.getView().getTitle().toLowerCase(Locale.ROOT);
        if (!title.contains("loja simplesmp")) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            var inventory = event.getInventory();
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack == null || stack.getType().isAir() || !plugin.isBannedItem(stack.getType())) continue;
                ItemStack replacement = new ItemStack(Material.EMERALD);
                var meta = replacement.getItemMeta();
                meta.displayName(plugin.visuals.component(plugin.stylizeLegacy("§a✦ Oferta substituída")));
                meta.lore(List.of(plugin.visuals.component(plugin.stylizeLegacy("§7O item original foi banido.")),
                        plugin.visuals.component(plugin.stylizeLegacy("§8Oferta indisponível."))));
                replacement.setItemMeta(meta);
                inventory.setItem(slot, replacement);
            }
        });
    }

    @EventHandler
    public void join(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = event.getPlayer();
            enforceTotems(player);
            reconcileMace(player);
        });
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (count(player, Material.MACE) == 0) {
            Set<String> owners = owners();
            if (owners.remove(player.getUniqueId().toString())) {
                plugin.getConfig().set(OWNER_PATH, new ArrayList<>(owners));
                plugin.saveConfig();
            }
        }
    }

    private int cleanHostiles() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof Monster) || entity instanceof ZombieVillager) continue;
                if (entity.isCustomNameVisible() || entity.getCustomName() != null || entity.isPersistent()
                        || entity.isInsideVehicle() || entity.getPassengers().size() > 0) continue;
                boolean nearVillager = entity.getNearbyEntities(16, 8, 16).stream().anyMatch(Villager.class::isInstance);
                if (nearVillager) continue;
                entity.remove();
                removed++;
            }
        }
        return removed;
    }

    private int cleanGround() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Item || entity instanceof Projectile || entity instanceof ExperienceOrb
                        || entity instanceof AreaEffectCloud) {
                    entity.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    void shutdown() {
        totemLimiter.shutdown();
        if (cleanupTask != null) cleanupTask.cancel();
        if (chunkEngine != null) chunkEngine.stop();
    }

    private void scheduleCleanup() {
        if (cleanupTask != null) cleanupTask.cancel();
        long seconds = plugin.getConfig().getLong("cleanup.interval-seconds", 600);
        if (seconds <= 0) return;
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            cleanHostiles();
            cleanGround();
        }, seconds * 20L, seconds * 20L);
    }
}
