package br.com.simplesmp;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.BanList;
import org.bukkit.attribute.Attribute;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.SpawnCategory;
import java.lang.management.ManagementFactory;
import java.util.EnumMap;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.Particle;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public final class SimpleSmp extends JavaPlugin implements Listener {
    static final long AUTH_TIMEOUT_MS = 90_000L;
    static final long AUTH_TTL_MS = 43_200_000L;
    static final int PASSWORD_ITERATIONS = 210_000;
    static final int MAX_PASSWORD_ITERATIONS = 500_000;
    static final String[] RANKS = {"Viajante", "Iniciado", "Escarlate", "Arcano", "Soberano", "Imortal", "Coroa Real"};
    // XP acumulado necessário para cada patente: o último rank é uma meta de longo prazo.
    static final long[] RANK_XP = {0, 10_000, 35_000, 90_000, 200_000, 450_000, 900_000};
    static final long[] RANK_COST = {0, 8_000, 25_000, 65_000, 150_000, 320_000, 650_000};
    static final long[] RANK_BONUS = {0, 100, 250, 500, 900, 1_500, 2_500};
    // Multiplicador de venda moderado; evita inflação de Rubis nos ranks altos.
    static final double[] RANK_MULTIPLIER = {1.00, 1.03, 1.06, 1.10, 1.15, 1.20, 1.25};
    // Bônus cumulativo de vida: Coroa Real chega exatamente a 40 HP (duas barras).
    static final double[] RANK_EXTRA_HEALTH = {0, 2, 4, 6, 8, 10, 20};
    static final int[] RANK_HOMES = {2, 3, 5, 7, 10, 14, 20};
    static final String[][] OFFERS = {
            {"COOKED_BEEF", "32", "240", "75", "Bife Assado (32x)"},
            {"GOLDEN_APPLE", "4", "960", "280", "Maçã Dourada (4x)"},
            {"ENCHANTED_GOLDEN_APPLE", "1", "5600", "1600", "Maçã Encantada"},
            {"WHEAT", "32", "200", "75", "Trigo (32x)"},
            {"CARROT", "32", "200", "75", "Cenoura (32x)"},
            {"NETHER_WART", "32", "520", "180", "Fungo do Nether (32x)"},
            {"OAK_LOG", "64", "320", "100", "Carvalho (64x)"},
            {"IRON_INGOT", "16", "640", "220", "Ferro (16x)"},
            {"GOLD_INGOT", "16", "880", "300", "Ouro (16x)"},
            {"DIAMOND_BLOCK", "2", "5200", "1700", "Bloco Diamante (2x)"},
            {"NETHERITE_INGOT", "2", "8800", "2800", "Netherite (2x)"},
            {"EMERALD", "16", "1900", "650", "Esmeralda (16x)"},
            {"ENDER_PEARL", "16", "1200", "320", "Pérola do Fim (16x)"},
            {"OBSIDIAN", "32", "960", "280", "Obsidiana (32x)"},
            {"NETHERITE_SWORD", "1", "10400", "3000", "Espada de Netherite"},
            {"NETHERITE_PICKAXE", "1", "10900", "3200", "Picareta de Netherite"},
            {"TRIDENT", "1", "12000", "3400", "Tridente"},
            {"ELYTRA", "1", "19200", "5500", "Élitros"},
            {"FIREWORK_ROCKET", "32", "720", "180", "Foguetes (32x)"},
            {"SHULKER_BOX", "1", "6400", "1800", "Shulker Box"},
            {"TOTEM_OF_UNDYING", "1", "6100", "1600", "Totem"},
            {"BEACON", "1", "24000", "7000", "Beacon"},
            {"EXPERIENCE_BOTTLE", "32", "1450", "350", "Frascos XP (32x)"}
    };
    static {
        // Economy rebalance: higher purchase prices and a smaller sell-price increase.
        for (String[] offer : OFFERS) {
            offer[2] = Long.toString(Math.round(Long.parseLong(offer[2]) * 1.60));
            offer[3] = Long.toString(Math.round(Long.parseLong(offer[3]) * 1.15));
        }
    }

    static final int[] OFFER_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            40, 41
    };
    static final Set<String> VAULT_ITEMS = Set.of(
            "DIAMOND", "DIAMOND_BLOCK", "NETHERITE_INGOT", "NETHERITE_SCRAP", "ANCIENT_DEBRIS",
            "IRON_INGOT", "IRON_BLOCK", "GOLD_INGOT", "GOLD_BLOCK", "EMERALD", "EMERALD_BLOCK",
            "COAL", "REDSTONE", "LAPIS_LAZULI", "OBSIDIAN", "CRYING_OBSIDIAN", "COOKED_BEEF",
            "BREAD", "GOLDEN_APPLE", "ENCHANTED_GOLDEN_APPLE", "WHEAT", "CARROT", "POTATO",
            "NETHER_WART", "SUGAR_CANE", "OAK_LOG", "SPRUCE_LOG", "COBBLESTONE", "STONE",
            "ENDER_PEARL", "BLAZE_ROD", "TOTEM_OF_UNDYING", "ELYTRA", "FIREWORK_ROCKET", "TRIDENT",
            "BEACON", "SHULKER_BOX", "EXPERIENCE_BOTTLE", "NETHER_STAR", "NETHERITE_SWORD",
            "NETHERITE_PICKAXE", "NETHERITE_AXE", "NETHERITE_HELMET", "NETHERITE_CHESTPLATE",
            "NETHERITE_LEGGINGS", "NETHERITE_BOOTS", "DIAMOND_SWORD", "DIAMOND_PICKAXE",
            "DIAMOND_AXE", "DIAMOND_HELMET", "DIAMOND_CHESTPLATE", "DIAMOND_LEGGINGS",
            "DIAMOND_BOOTS", "IRON_SWORD", "IRON_PICKAXE", "BOW", "CROSSBOW", "ARROW", "SHIELD",
            "TORCH", "ENDER_CHEST", "CHEST", "TNT", "FLINT_AND_STEEL", "WATER_BUCKET", "LAVA_BUCKET",
            "APPLE", "STONE_SWORD", "STONE_PICKAXE", "GOLDEN_CARROT", "IRON_HOE", "BONE_MEAL"
    );

    final VisualEngine visuals = new VisualEngine(this);
    final AuthFlow authFlow = new AuthFlow(this);
    AuditLog auditLog;
    SkinManager skinManager;
    ServerSystems serverSystems;
    ConfigCache configCache;
    final Map<UUID, PlayerProfile> profiles = new HashMap<>();
    final Set<UUID> authenticated = new HashSet<>();
    final Set<UUID> passwordVerified = new HashSet<>();
    final Set<UUID> verifiedStaff = new HashSet<>();
    final Set<UUID> trustedOperators = new HashSet<>();
    final Map<UUID, Long> loginStarted = new HashMap<>();
    final Map<UUID, Location> lockedLocations = new HashMap<>();
    final Map<UUID, GameMode> savedGameModes = new HashMap<>();
    final Map<UUID, Location> lastLocations = new HashMap<>();
    final Map<String, Location> warps = new HashMap<>();
    final Map<UUID, TpaRequest> tpaRequests = new HashMap<>();
    final Map<UUID, GuildInvite> guildInvites = new HashMap<>();
    final Map<String, Guild> guilds = new HashMap<>();
    final Map<UUID, String> memberGuild = new HashMap<>();
    final java.util.ArrayDeque<String> audit = new java.util.ArrayDeque<>();
    final Map<UUID, Long> lastChat = new HashMap<>();
    final Map<UUID, String> lastMessage = new HashMap<>();
    final Map<UUID, UUID> lastReply = new HashMap<>();
    final Map<UUID, String> guiTypes = new HashMap<>();
    final Map<UUID, Inventory> guiInventories = new HashMap<>();
    final Map<UUID, String> guiTargets = new HashMap<>();
    final Map<UUID, Boolean> savedVanish = new HashMap<>();
    final Map<UUID, AntiCheatState> antiCheatStates = new HashMap<>();
    final Map<String, Integer> pendingEvent = new HashMap<>();
    YamlConfiguration data;
    File dataFile;
    byte[] ipSalt;
    String passSecret;
    Location spawn;
    Location eventSpawn;
    String theme = "obsidian";
    String font = "smallcaps";
    String themeMode = "auto";
    String fontMode = "auto";
    long nextThemeCheck;
    long nextHudRefresh;
    long nextAdaptiveCheck;
    long nextTransientCleanup;
    volatile String fastPingBestTarget = "";
    volatile long fastPingBestMs = -1L;
    volatile long fastPingLastCheck;
    long hudRefreshIntervalMs = 2_000L;
    String performanceProfile = "balanced";
    double performanceCpuLoad = -1.0;
    double performanceMemoryRatio;
    final Map<UUID, WorldPerformanceBaseline> performanceWorldDefaults = new HashMap<>();
    final Map<UUID, PlayerDistanceBaseline> performancePlayerDefaults = new HashMap<>();
    final Set<UUID> highLatencyPlayers = new HashSet<>();
    final Map<UUID, Double> smoothedPlayerPing = new HashMap<>();
    final Map<UUID, Integer> highLatencyTier = new HashMap<>();
    final Map<UUID, Long> highPingHudRefreshAt = new HashMap<>();
    final Map<UUID, Long> pendingKnockbackCompensation = new HashMap<>();
    final Map<UUID, Long> lastActivityAt = new HashMap<>();
    final Map<String, Long> pvpRewardCooldowns = new HashMap<>();
    final Map<UUID, BountyContract> bounties = new HashMap<>();
    String logo = "simple";
    boolean maintenance;
    boolean chatLocked;
    boolean sounds = true;
    int slowChat;
    int clearLagSeconds = 600;
    int clearLagCountdown = 600;
    int commandCount;
    int eventSeconds;
    int eventGrace;
    int eventActive;
    String eventName;
    String eventKind;
    String eventPhase;
    long eventMultiplier;
    BukkitTask ticker;
    BukkitTask hudTicker;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        dataFile = new File(getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        loadData();
        auditLog = new AuditLog(this);
        skinManager = new SkinManager(this);
        getServer().getPluginManager().registerEvents(this, this);
        serverSystems = new ServerSystems(this);
        CommandRouter router = new CommandRouter(this);
        for (String name : getDescription().getCommands().keySet()) {
            if (getCommand(name) != null) {
                getCommand(name).setExecutor(router);
                getCommand(name).setTabCompleter(router);
            }
        }
        saveDefaultConfig();
        migrateProgressionConfig();
        configCache = new ConfigCache(this);
        captureAdaptiveDefaults();
        startFastPingMonitor();
        updateAutomaticAppearance();
        ticker = Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
        hudTicker = Bukkit.getScheduler().runTaskTimer(this, this::refreshHudFrame, 5L, 5L);
        getLogger().info("SimpleSMP Paper ativado: autenticação, economia, clãs, eventos e moderação.");
    }

    /** One-time migration so existing servers receive the rebalance instead of retaining old payout values. */
    private void migrateProgressionConfig() {
        int version = getConfig().getInt("progression.balance-version", 0);
        if (version >= 2) return;
        getConfig().set("progression.balance-version", 2);
        getConfig().set("progression.rewards.pvp.rubis", 80);
        getConfig().set("progression.rewards.pvp.xp", 250);
        getConfig().set("progression.rewards.pvp.anti-farm-cooldown-seconds", 1800);
        String[][] rewards = {
                {"ender_dragon", "350", "1200"}, {"warden", "180", "650"},
                {"wither", "150", "500"}, {"elder_guardian", "65", "220"},
                {"ravager", "35", "120"}, {"evoker", "25", "90"},
                {"piglin_brute", "15", "55"}, {"vindicator", "12", "45"},
                {"breeze", "12", "40"}, {"guardian", "6", "20"},
                {"hoglin", "8", "28"}, {"zoglin", "8", "28"}
        };
        for (String[] reward : rewards) {
            String root = "progression.rewards.mobs." + reward[0];
            getConfig().set(root + ".rubis", Long.parseLong(reward[1]));
            getConfig().set(root + ".xp", Long.parseLong(reward[2]));
        }
        saveConfig();
        getLogger().info("Progressão econômica migrada para o balanceamento v2.");
    }

    @Override
    public void onDisable() {
        if (ticker != null) ticker.cancel();
        if (hudTicker != null) hudTicker.cancel();
        restoreAdaptiveDefaults();
        saveData();
    }

    private void loadData() {
        String encodedSalt = data.getString("security.ip-salt", "");
        String savedPassSecret = data.getString("security.pass-secret", "");
        int authVersion = data.getInt("security.auth-version", 0);
        try {
            ipSalt = encodedSalt.isEmpty() ? randomBytes(24) : Base64.getDecoder().decode(encodedSalt);
        } catch (IllegalArgumentException ex) {
            getLogger().warning("Salt de segurança inválido; gerando um novo.");
            ipSalt = randomBytes(24);
        }
        passSecret = savedPassSecret.isEmpty() ? hex(randomBytes(24)) : savedPassSecret;
        ConfigurationSection ps = data.getConfigurationSection("profiles");
        if (ps != null) {
            for (String key : ps.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(key);
                    ConfigurationSection s = ps.getConfigurationSection(key);
                    if (s == null) continue;
                    PlayerProfile p = new PlayerProfile();
                    p.balance = s.getLong("balance", 500);
                    p.rank = s.getString("rank", "Viajante");
                    p.customNick = s.getString("custom-nick");
                    p.customTag = s.getString("custom-tag");
                    p.skinSource = s.getString("skin-source");
                    p.xp = s.getLong("xp");
                    p.kills = s.getInt("kills");
                    p.deaths = s.getInt("deaths");
                    p.blocksMined = s.getLong("blocks-mined");
                    p.cropsPlanted = s.getLong("crops-planted");
                    p.clan = s.getString("clan");
                    p.vanished = s.getBoolean("vanished");
                    p.frozen = s.getBoolean("frozen");
                    p.muted = s.getBoolean("muted");
                    p.afk = s.getBoolean("afk");
                    p.spy = s.getBoolean("spy");
                    p.hud = s.getBoolean("hud", true);
                    p.autoLogin = s.getBoolean("auto-login", false);
                    p.passwordHash = s.getString("password-hash");
                    p.pinHash = s.getString("pin-hash");
                    p.recoveryHash = s.getString("recovery-hash");
                    p.lastIpHash = s.getString("last-ip-hash");
                    p.lastAuth = s.getLong("last-auth");
                    p.failedLogins = s.getInt("failed-logins");
                    p.loginLockedUntil = s.getLong("login-locked-until");
                    p.lastLocation = readLocation(s.getConfigurationSection("last-location"));
                    List<?> savedVault = s.getList("vault", List.of());
                    for (int i = 0; i < Math.min(savedVault.size(), p.vault.length); i++) {
                        Object item = savedVault.get(i);
                        if (item instanceof ItemStack stack) p.vault[i] = stack;
                    }
                    ConfigurationSection homes = s.getConfigurationSection("homes");
                    if (homes != null) for (String home : homes.getKeys(false)) {
                        Location loc = readLocation(homes.getConfigurationSection(home));
                        if (loc != null) p.homes.put(home, loc);
                    }
                    ConfigurationSection kits = s.getConfigurationSection("kit-cooldowns");
                    if (kits != null) for (String kit : kits.getKeys(false)) p.kitCooldowns.put(kit, kits.getLong(kit));
                    profiles.put(id, p);
                } catch (IllegalArgumentException ex) {
                    getLogger().warning("Ignorando perfil com UUID inválido: " + key);
                }
            }
        }
        if (authVersion < 2) {
            for (PlayerProfile p : profiles.values()) {
                p.autoLogin = false;
                p.lastIpHash = null;
                p.lastAuth = 0L;
            }
        }
        spawn = readLocation(data.getConfigurationSection("spawn"));
        eventSpawn = readLocation(data.getConfigurationSection("event-spawn"));
        ConfigurationSection ws = data.getConfigurationSection("warps");
        if (ws != null) for (String key : ws.getKeys(false)) {
            Location loc = readLocation(ws.getConfigurationSection(key));
            if (loc != null) warps.put(key.toLowerCase(Locale.ROOT), loc);
        }
        ConfigurationSection bs = data.getConfigurationSection("bounties");
        if (bs != null) for (String key : bs.getKeys(false)) {
            try {
                UUID target = UUID.fromString(key);
                ConfigurationSection section = bs.getConfigurationSection(key);
                if (section == null) continue;
                long amount = section.getLong("amount", 0L);
                if (amount <= 0L) continue;
                String hunterRaw = section.getString("hunter");
                UUID hunter = hunterRaw == null || hunterRaw.isBlank() ? null : UUID.fromString(hunterRaw);
                bounties.put(target, new BountyContract(amount, hunter));
            } catch (IllegalArgumentException ex) {
                getLogger().warning("Ignorando recompensa com UUID inválido: " + key);
            }
        }
        ConfigurationSection pvpCooldowns = data.getConfigurationSection("pvp-reward-cooldowns");
        if (pvpCooldowns != null) {
            long now = System.currentTimeMillis();
            for (String key : pvpCooldowns.getKeys(false)) {
                long expires = pvpCooldowns.getLong(key, 0L);
                if (expires > now) pvpRewardCooldowns.put(key, expires);
            }
        }
        ConfigurationSection gs = data.getConfigurationSection("guilds");
        if (gs != null) for (String key : gs.getKeys(false)) {
            ConfigurationSection sec = gs.getConfigurationSection(key);
            if (sec == null) continue;
            Guild g = new Guild(key, sec.getString("name", key), sec.getString("leader", ""));
            g.bank = sec.getLong("bank");
            g.points = sec.getLong("points", 10);
            g.base = readLocation(sec.getConfigurationSection("base"));
            for (String member : sec.getStringList("members")) {
                try { UUID id = UUID.fromString(member); g.members.add(id); memberGuild.put(id, key); }
                catch (IllegalArgumentException ignored) { }
            }
            for (String officer : sec.getStringList("officers")) {
                try { g.officers.add(UUID.fromString(officer)); }
                catch (IllegalArgumentException ignored) { }
            }
            g.allies.addAll(sec.getStringList("allies"));
            g.rivals.addAll(sec.getStringList("rivals"));
            guilds.put(key, g);
        }
        theme = data.getString("settings.theme", "obsidian");
        themeMode = data.getString("settings.theme-mode", "auto");
        if (!Set.of("auto", "manual").contains(themeMode)) themeMode = "auto";
        if (theme == null || !theme.matches("[a-z0-9_-]{1,24}")) theme = "obsidian";
        font = data.getString("settings.font", "smallcaps");
        fontMode = data.getString("settings.font-mode", "auto");
        if (!Set.of("auto", "manual").contains(fontMode)) fontMode = "auto";
        if (!Set.of("smallcaps", "serif", "runic", "clean", "bold", "italic", "double", "mono").contains(font)) font = "smallcaps";
        logo = data.getString("settings.logo", "simple");
        maintenance = data.getBoolean("settings.maintenance");
        chatLocked = data.getBoolean("settings.chat-locked");
        sounds = data.getBoolean("settings.sounds", true);
        slowChat = data.getInt("settings.slow-chat");
        for (String trusted : data.getStringList("security.trusted-ops")) {
            try { trustedOperators.add(UUID.fromString(trusted)); }
            catch (IllegalArgumentException ex) { getLogger().warning("Ignorando UUID inválido em security.trusted-ops: " + trusted); }
        }
        if (encodedSalt.isEmpty() || savedPassSecret.isEmpty() || authVersion < 2) saveData();
    }

    void saveData() {
        YamlConfiguration out = new YamlConfiguration();
        out.set("security.ip-salt", Base64.getEncoder().encodeToString(ipSalt));
        out.set("security.pass-secret", passSecret);
        out.set("security.auth-version", 2);
        out.set("security.trusted-ops", trustedOperators.stream().map(UUID::toString).toList());
        pvpRewardCooldowns.forEach((key, expires) -> out.set("pvp-reward-cooldowns." + key, expires));
        for (Map.Entry<UUID, PlayerProfile> entry : profiles.entrySet()) {
            String root = "profiles." + entry.getKey();
            PlayerProfile p = entry.getValue();
            out.set(root + ".balance", p.balance);
            out.set(root + ".rank", p.rank);
            out.set(root + ".custom-nick", p.customNick);
            out.set(root + ".custom-tag", p.customTag);
            out.set(root + ".skin-source", p.skinSource);
            out.set(root + ".xp", p.xp);
            out.set(root + ".kills", p.kills);
            out.set(root + ".deaths", p.deaths);
            out.set(root + ".blocks-mined", p.blocksMined);
            out.set(root + ".crops-planted", p.cropsPlanted);
            out.set(root + ".clan", p.clan);
            out.set(root + ".vanished", p.vanished);
            out.set(root + ".frozen", p.frozen);
            out.set(root + ".muted", p.muted);
            out.set(root + ".afk", p.afk);
            out.set(root + ".spy", p.spy);
            out.set(root + ".hud", p.hud);
            out.set(root + ".auto-login", p.autoLogin);
            out.set(root + ".password-hash", p.passwordHash);
            out.set(root + ".pin-hash", p.pinHash);
            out.set(root + ".recovery-hash", p.recoveryHash);
            out.set(root + ".last-ip-hash", p.lastIpHash);
            out.set(root + ".last-auth", p.lastAuth);
            out.set(root + ".failed-logins", p.failedLogins);
            out.set(root + ".login-locked-until", p.loginLockedUntil);
            writeLocation(out, root + ".last-location", p.lastLocation);
            out.set(root + ".vault", java.util.Arrays.asList(p.vault));
            p.homes.forEach((name, loc) -> writeLocation(out, root + ".homes." + name, loc));
            p.kitCooldowns.forEach((kit, time) -> out.set(root + ".kit-cooldowns." + kit, time));
        }
        writeLocation(out, "spawn", spawn);
        writeLocation(out, "event-spawn", eventSpawn);
        warps.forEach((name, loc) -> writeLocation(out, "warps." + name, loc));
        bounties.forEach((target, bounty) -> {
            String root = "bounties." + target;
            out.set(root + ".amount", bounty.amount);
            out.set(root + ".hunter", bounty.hunter == null ? null : bounty.hunter.toString());
        });
        guilds.forEach((key, g) -> {
            String root = "guilds." + key;
            out.set(root + ".name", g.name);
            out.set(root + ".leader", g.leader);
            out.set(root + ".bank", g.bank);
            out.set(root + ".points", g.points);
            out.set(root + ".members", g.members.stream().map(UUID::toString).toList());
            out.set(root + ".officers", g.officers.stream().map(UUID::toString).toList());
            out.set(root + ".allies", new ArrayList<>(g.allies));
            out.set(root + ".rivals", new ArrayList<>(g.rivals));
            writeLocation(out, root + ".base", g.base);
        });
        out.set("settings.theme", theme);
        out.set("settings.theme-mode", themeMode);
        out.set("settings.font", font);
        out.set("settings.font-mode", fontMode);
        out.set("settings.logo", logo);
        out.set("settings.maintenance", maintenance);
        out.set("settings.chat-locked", chatLocked);
        out.set("settings.sounds", sounds);
        out.set("settings.slow-chat", slowChat);
        try {
            File temporaryFile = new File(getDataFolder(), "data.yml.tmp");
            Files.writeString(temporaryFile.toPath(), out.saveToString(), StandardCharsets.UTF_8);
            try {
                Files.move(temporaryFile.toPath(), dataFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporaryFile.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            data = out;
        } catch (IOException ex) {
            getLogger().severe("Não foi possível salvar data.yml com segurança: " + ex.getMessage());
        }
    }


    void refreshOpenMenus() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            String menu = guiTypes.get(id);
            if (menu == null || guiInventories.get(id) != player.getOpenInventory().getTopInventory()) continue;
            switch (menu) {
                case "hub" -> openHub(player);
                case "shop" -> openShop(player, Boolean.parseBoolean(guiTargets.getOrDefault(id, "false")));
                case "kits" -> openKits(player);
                case "admin" -> { if (staffVerified(player)) openAdmin(player); }
                case "themes" -> { if (staffVerified(player)) openThemes(player); }
                case "vault" -> {
                    String owner = guiTargets.get(id);
                    if (owner != null) {
                        try { openVault(player, UUID.fromString(owner)); }
                        catch (IllegalArgumentException ignored) { }
                    }
                }
                case "invsee" -> {
                    String targetName = guiTargets.get(id);
                    Player target = targetName == null ? null : Bukkit.getPlayerExact(targetName);
                    if (target != null && staffVerified(player)) openInvsee(player, target);
                }
                default -> { }

            }
        }
    }

    boolean updateAutomaticAppearance() {
        String previousTheme = theme;
        String previousFont = font;
        if ("auto".equals(themeMode)) {
            if (Bukkit.getWorlds().isEmpty()) return false;
            World world = Bukkit.getWorlds().get(0);
            long time = Math.floorMod(world.getTime(), 24_000L);
            if (world.getEnvironment() == World.Environment.NETHER) theme = "scarlet";
            else if (world.getEnvironment() == World.Environment.THE_END) theme = "amethyst";
            else if (world.isThundering()) theme = "ash";
            else if (world.hasStorm()) theme = "scarlet";
            else if (time >= 13_000L && time < 23_000L) theme = "obsidian";
            else if (time >= 23_000L || time < 1_000L || (time >= 11_000L && time < 13_000L)) theme = "gold";
            else theme = "obsidian";
        }
        if ("auto".equals(fontMode)) {
            font = "smallcaps";
        }
        return !previousTheme.equals(theme) || !previousFont.equals(font);
    }

    String prefix() { return visuals.palette().muted() + visuals.symbol(0) + " " + gradientLegacy(stylize("SimpleSMP", font), theme) + " " + visuals.symbol(1) + " §f"; }

    PlayerProfile profile(Player player) { return profiles.computeIfAbsent(player.getUniqueId(), ignored -> new PlayerProfile()); }
    String displayNick(Player player) {
        String nick = profile(player).customNick;
        return nick == null || nick.isBlank() ? player.getName() : nick;
    }
    String displayTag(Player player) {
        String tag = profile(player).customTag;
        if (tag == null || tag.isBlank()) return "";
        VisualEngine.Palette palette = visuals.palette();
        return palette.muted() + "[" + palette.accent() + stylize(tag, font) + palette.muted() + "] ";
    }
    String tabName(Player player) {
        if (!isAuthed(player) || profile(player).vanished) return "";
        String role = player.hasPermission("simplesmp.staff") ? "§c✦ " : "";
        return rankTagLegacy(profile(player).rank) + " §8│ " + displayTag(player) + role
                + (player.hasPermission("simplesmp.staff") ? "§6" : "§f") + stylize(displayNick(player), font);
    }
    void refreshPlayerListName(Player player) {
        if (profile(player).vanished) { player.playerListName(visuals.component("")); return; }
        if (!isAuthed(player)) { player.playerListName(visuals.component(" ")); return; }
        player.playerListName(visuals.component(tabName(player)));
    }
    PlayerProfile profile(UUID id) { return profiles.computeIfAbsent(id, ignored -> new PlayerProfile()); }
    boolean isAuthed(Player p) { return authFlow.authenticated(p); }
    boolean staffVerified(Player p) { return (p.isOp() || p.hasPermission("simplesmp.staff")) && verifiedStaff.contains(p.getUniqueId()); }

    boolean operatorBypass(Player p) {
        return p != null && p.isOp() && getConfig().getBoolean("security.operator-bypass.enabled", true);
    }

    /** OP bypass dedicated to Totem only; independent from the global staff bypass. */
    boolean totemOperatorBypass(Player p) {
        return p != null && p.isOp() && getConfig().getBoolean("items.totem.operator-bypass.enabled", true);
    }

    void lock(Player p) {
        p.playerListName(visuals.component(" "));
        p.setPlayerListHeader(themeFrameColor() + "\n✦ ◈ ❖  " + gradientLegacy(stylize("SIMPLESMP", font), theme) + "  ❖ ◈ ✦\n"
                + themeFrameColor() + stylize("ACESSO PROTEGIDO • AUTENTICAÇÃO", font));
        p.setPlayerListFooter(themeFrameColor() + "\n" + stylize("Sua conta está protegida", font) + "\n§7Conclua o login para jogar.");
        savedGameModes.putIfAbsent(p.getUniqueId(), p.getGameMode());
        p.setGameMode(GameMode.ADVENTURE);
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 1_000_000, 1, false, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 1_000_000, 127, false, false, false));
        p.sendTitle("§6✦ " + stylize("SIMPLESMP", font) + " ✦", "§6" + stylize(authPrompt(p), font), 0, 40, 0);
        p.sendActionBar("§6🔒 §8› " + stylize(authPrompt(p), font) + " §7• AUTENTICAÇÃO OBRIGATÓRIA");
    }

    String authPrompt(Player p) { return authFlow.prompt(p); }

    void unlock(Player p) {
        authenticated.add(p.getUniqueId());
        refreshPlayerListName(p);
        loginStarted.remove(p.getUniqueId());
        lockedLocations.remove(p.getUniqueId());
        p.removePotionEffect(PotionEffectType.BLINDNESS);
        p.removePotionEffect(PotionEffectType.SLOWNESS);
        GameMode previous = savedGameModes.remove(p.getUniqueId());
        if (previous != null) p.setGameMode(previous);
        p.sendTitle(gradientLegacy("BEM-VINDO", theme), "§aSessão autenticada com sucesso!", 5, 45, 15);
        sendStyled(p, prefix() + "Bem-vindo de volta!");
        sendStyled(p, prefix() + "Abra a Central com /menu ou veja /ajuda.");
    }

    boolean isBlocked(Player p) { return authFlow.blocked(p); }

    /** Applies the active palette and Unicode font consistently to command feedback. */
    String styleCommandText(String message) {
        if (message == null || message.isEmpty()) return "";
        VisualEngine.Palette palette = visuals.palette();
        String themed = message
                .replace("§4", palette.primary()).replace("§c", palette.accent())
                .replace("§6", palette.highlight()).replace("§e", palette.highlight())
                .replace("§f", palette.text()).replace("§7", palette.muted())
                .replace("§8", palette.muted()).replace("§2", palette.primary());
        return stylizeLegacy(themed);
    }

    void sendStyled(CommandSender recipient, String message) {
        // Preserve precomputed RGB gradients; the legacy remapper only handles classic color codes.
        String rendered = message.indexOf("§x") >= 0 ? message : styleCommandText(message);
        recipient.sendMessage(visuals.component(rendered));
    }

    void broadcastStyled(String message) {
        for (Player online : Bukkit.getOnlinePlayers()) sendStyled(online, message);
    }

    void record(String text) {
        audit.add(text);
        while (audit.size() > 200) audit.removeFirst();
        if (auditLog != null) auditLog.record("SECURITY", "SimpleSMP", text);
    }

    private void refreshHudFrame() {
        long now = System.currentTimeMillis();
        String profile = performanceProfile == null ? "" : performanceProfile.toLowerCase(Locale.ROOT);
        long base = configCache == null ? 500L : configCache.manualHudRefreshMs;
        long interval = profile.contains("emergency") || profile.contains("critical") ? base * 2L
                : profile.contains("protected") || profile.contains("pressure") ? base * 3L / 2L : base;
        interval = Math.max(500L, Math.min(1_000L, interval));
        if (now < nextHudRefresh) return;
        nextHudRefresh = now + interval;
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            int tier = highLatencyTier.getOrDefault(id, 0);
            if (tier >= 2) {
                long next = highPingHudRefreshAt.getOrDefault(id, 0L);
                if (now < next) continue;
                highPingHudRefreshAt.put(id, now + (tier >= 3 ? 1_500L : 1_000L));
            }
            if (!isAuthed(player)) visuals.renderLogin(player);
            else renderHud(player);
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        if (now >= nextAdaptiveCheck) {
            nextAdaptiveCheck = now + 5_000L;
            updateAdaptivePerformance(now);
        }
        if (now >= nextTransientCleanup) {
            nextTransientCleanup = now + 30_000L;
            tpaRequests.entrySet().removeIf(entry -> entry.getValue().expiresAt <= now);
            guildInvites.entrySet().removeIf(entry -> entry.getValue().expiresAt <= now);
            antiCheatStates.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
            pvpRewardCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
            lastChat.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
            lastMessage.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
            lastReply.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        }
        if (now >= nextThemeCheck) {
            nextThemeCheck = now + 15_000L;
            if (updateAutomaticAppearance()) refreshAppearance();
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (isAuthed(p) && !profile(p).afk) {
                long idleMs = Math.max(0L, getConfig().getLong("afk.auto-after-seconds", 300L)) * 1_000L;
                long last = lastActivityAt.getOrDefault(id, now);
                if (idleMs > 0L && now - last >= idleMs) setAfk(p, true, true);
            }
            if (!isAuthed(p) && now % 2_000L < 1_000L) visuals.ambient3d(p, now / 50L);
            if (profile(p).vanished) {
                PotionEffect invisibility = p.getPotionEffect(PotionEffectType.INVISIBILITY);
                if (invisibility == null || invisibility.getAmplifier() != 1 || invisibility.getDuration() < 1_000_000)
                    p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 1, false, false, false));
            }
        }
        if (!eventNameIsEmpty()) {
            if (--eventSeconds <= 0) advanceEvent();
            else if (eventSeconds <= 5 || eventSeconds == 10 || eventSeconds == 15 || eventSeconds == 30 || eventSeconds == 60) {
                broadcastStyled(prefix() + "§e" + eventName + ": restam " + eventSeconds + "s!");
                if (sounds && eventSeconds <= 5) Bukkit.getOnlinePlayers().forEach(p -> p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, .5f, 1.3f));
            }
        }
        if (clearLagSeconds > 0 && !Bukkit.getOnlinePlayers().isEmpty() && --clearLagCountdown <= 0) {
            clearLagCountdown = clearLagSeconds;
            clearDroppedItems();
            broadcastStyled(prefix() + "§eClearLag: itens do chão limpos!");
        } else if (clearLagSeconds > 0 && clearLagCountdown == 30) {
            broadcastStyled(prefix() + "§eClearLag em 30 segundos.");
        } else if (clearLagSeconds > 0 && clearLagCountdown == 10) {
            broadcastStyled(prefix() + "§eClearLag em 10 segundos.");
        }
    }


    private void startFastPingMonitor() {
        if (configCache == null || !configCache.fastPingEnabled) return;
        long period = configCache.fastPingIntervalSeconds;
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            List<String> targets = configCache.fastPingTargets;
            int timeout = configCache.fastPingTimeoutMs;
            long best = Long.MAX_VALUE;
            String bestName = "";
            for (String entry : targets) {
                String[] parts = entry.split("\\|", 3);
                if (parts.length != 3) continue;
                try {
                    String name = parts[0].trim();
                    String host = parts[1].trim();
                    int port = Integer.parseInt(parts[2].trim());
                    if (host.isEmpty() || port < 1 || port > 65535) continue;
                    long start = System.nanoTime();
                    try (java.net.Socket socket = new java.net.Socket()) {
                        socket.connect(new java.net.InetSocketAddress(host, port), timeout);
                    }
                    long ms = Math.max(0L, (System.nanoTime() - start) / 1_000_000L);
                    if (ms < best) { best = ms; bestName = name; }
                } catch (Exception ignored) { }
            }
            fastPingBestMs = best == Long.MAX_VALUE ? -1L : best;
            fastPingBestTarget = bestName;
            fastPingLastCheck = System.currentTimeMillis();
        }, 20L, period * 20L);
    }

    private void captureWorldBaseline(World world) {
        EnumMap<SpawnCategory, Integer> limits = new EnumMap<>(SpawnCategory.class);
        EnumMap<SpawnCategory, Long> intervals = new EnumMap<>(SpawnCategory.class);
        for (SpawnCategory category : SpawnCategory.values()) {
            if (category.name().equals("MISC")) continue;
            limits.put(category, world.getSpawnLimit(category));
            intervals.put(category, world.getTicksPerSpawns(category));
        }
        performanceWorldDefaults.put(world.getUID(), new WorldPerformanceBaseline(
                world.getViewDistance(), world.getSimulationDistance(), world.getSendViewDistance(), limits, intervals));
    }

    private void captureAdaptiveDefaults() {
        performanceWorldDefaults.clear();
        for (World world : Bukkit.getWorlds()) captureWorldBaseline(world);
    }

    private void restoreAdaptiveDefaults() {
        for (World world : Bukkit.getWorlds()) {
            WorldPerformanceBaseline base = performanceWorldDefaults.get(world.getUID());
            if (base == null) continue;
            if (world.getViewDistance() != base.viewDistance) world.setViewDistance(base.viewDistance);
            if (world.getSimulationDistance() != base.simulationDistance) world.setSimulationDistance(base.simulationDistance);
            if (base.sendViewDistance >= 2) world.setSendViewDistance(base.sendViewDistance);
            base.spawnLimits.forEach(world::setSpawnLimit);
            base.spawnIntervals.forEach((category, ticks) -> world.setTicksPerSpawns(category, (int) Math.min(Integer.MAX_VALUE, ticks)));
        }
        for (Map.Entry<UUID, PlayerDistanceBaseline> entry : performancePlayerDefaults.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) continue;
            PlayerDistanceBaseline base = entry.getValue();
            if (base.viewDistance >= 2) player.setViewDistance(base.viewDistance);
            if (base.simulationDistance >= 2) player.setSimulationDistance(base.simulationDistance);
            if (base.sendViewDistance >= 2) player.setSendViewDistance(base.sendViewDistance);
        }
        highLatencyPlayers.clear();
        highLatencyTier.clear();
        smoothedPlayerPing.clear();
        highPingHudRefreshAt.clear();
    }

    private void applyWorldPerformance(int pressureLevel) {
        boolean pressured = pressureLevel >= 2;
        boolean critical = pressureLevel >= 3;
        for (World world : Bukkit.getWorlds()) {
            WorldPerformanceBaseline base = performanceWorldDefaults.get(world.getUID());
            if (base == null) {
                captureWorldBaseline(world);
                base = performanceWorldDefaults.get(world.getUID());
                if (base == null) continue;
            }
            int minView = Math.max(2, Math.min(base.viewDistance, configCache.minimumViewDistance));
            int minSimulation = Math.max(2, Math.min(base.simulationDistance, configCache.minimumSimulationDistance));
            int targetView = pressureLevel >= 2 ? minView
                    : pressureLevel == 1 ? Math.max(minView, base.viewDistance - 1) : base.viewDistance;
            int targetSimulation = pressureLevel >= 2 ? minSimulation
                    : pressureLevel == 1 ? Math.max(minSimulation, base.simulationDistance - 1) : base.simulationDistance;
            int targetSend = base.sendViewDistance < 2 ? base.sendViewDistance
                    : pressureLevel >= 2 ? Math.max(2, Math.min(base.sendViewDistance, minView))
                    : pressureLevel == 1 ? Math.max(2, Math.min(base.sendViewDistance, targetView))
                    : base.sendViewDistance;
            if (world.getViewDistance() != targetView) world.setViewDistance(targetView);
            if (world.getSimulationDistance() != targetSimulation) world.setSimulationDistance(targetSimulation);
            if (base.sendViewDistance >= 2 && world.getSendViewDistance() != targetSend) world.setSendViewDistance(targetSend);
            for (SpawnCategory category : base.spawnLimits.keySet()) {
                int originalLimit = base.spawnLimits.get(category);
                long originalTicks = base.spawnIntervals.getOrDefault(category, 1L);
                double capScale = critical ? configCache.criticalMobCapScale
                        : pressured ? configCache.pressuredMobCapScale : 1.0;
                double tickScale = critical ? configCache.criticalMobIntervalScale
                        : pressured ? configCache.pressuredMobIntervalScale : 1.0;
                int limit = originalLimit <= 0 ? originalLimit : Math.max(1, (int) Math.floor(originalLimit * capScale));
                int ticks = originalTicks <= 0 ? (int) originalTicks
                        : (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.round(originalTicks * tickScale)));
                int targetLimit = pressured ? limit : originalLimit;
                int targetTicks = pressured ? ticks : (int) Math.min(Integer.MAX_VALUE, originalTicks);
                if (world.getSpawnLimit(category) != targetLimit) world.setSpawnLimit(category, targetLimit);
                if (world.getTicksPerSpawns(category) != targetTicks) world.setTicksPerSpawns(category, targetTicks);
            }
        }
    }

    private void adaptHighLatencyPlayers() {
        if (!getConfig().getBoolean("performance.network.adaptive-ping.enabled", true)) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                PlayerDistanceBaseline base = performancePlayerDefaults.get(player.getUniqueId());
                if (base == null) continue;
                if (base.viewDistance >= 2) player.setViewDistance(base.viewDistance);
                if (base.simulationDistance >= 2) player.setSimulationDistance(base.simulationDistance);
                if (base.sendViewDistance >= 2) player.setSendViewDistance(base.sendViewDistance);
            }
            highLatencyPlayers.clear();
            highLatencyTier.clear();
            smoothedPlayerPing.clear();
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            performancePlayerDefaults.computeIfAbsent(id, ignored -> new PlayerDistanceBaseline(
                    player.getViewDistance(), player.getSimulationDistance(), player.getSendViewDistance()));
            double sample = Math.max(0, player.getPing());
            // EWMA suppresses isolated spikes while reacting quickly to sustained congestion.
            double average = smoothedPlayerPing.merge(id, sample, (previous, current) -> previous * 0.72 + current * 0.28);
            int previousTier = highLatencyTier.getOrDefault(id, 0);
            int baseThreshold = Math.max(130, configCache == null ? 150 : configCache.highPingThreshold);
            int recoveryThreshold = Math.max(90, configCache == null ? 105 : configCache.highPingRecoveryThreshold);
            int tier;
            if (previousTier >= 4 && average >= 420) tier = 4;
            else if (average >= 500) tier = 4;
            else if (previousTier >= 3 && average >= 310) tier = 3;
            else if (average >= 360) tier = 3;
            else if (previousTier >= 2 && average >= 205) tier = 2;
            else if (average >= 240) tier = 2;
            else if (previousTier >= 1 && average >= recoveryThreshold) tier = 1;
            else if (average >= baseThreshold) tier = 1;
            else tier = 0;

            PlayerDistanceBaseline base = performancePlayerDefaults.get(id);
            if (tier > 0) {
                highLatencyPlayers.add(id);
                highLatencyTier.put(id, tier);
                int view = switch (tier) {
                    case 1 -> configCache == null ? 6 : configCache.highPingViewDistance;
                    case 2 -> 4;
                    case 3 -> 3;
                    default -> 2;
                };
                int simulation = tier == 1
                        ? (configCache == null ? 4 : configCache.highPingSimulationDistance)
                        : tier == 2 ? 3 : 2;
                if (base.viewDistance >= 2) {
                    int target = Math.max(2, Math.min(base.viewDistance, view));
                    if (player.getViewDistance() != target) player.setViewDistance(target);
                }
                if (base.simulationDistance >= 2) {
                    int target = Math.max(2, Math.min(base.simulationDistance, simulation));
                    if (player.getSimulationDistance() != target) player.setSimulationDistance(target);
                }
                if (base.sendViewDistance >= 2) {
                    int target = Math.max(2, Math.min(base.sendViewDistance, view));
                    if (player.getSendViewDistance() != target) player.setSendViewDistance(target);
                }
            } else if (previousTier > 0) {
                highLatencyPlayers.remove(id);
                highLatencyTier.remove(id);
                highPingHudRefreshAt.remove(id);
                if (base.viewDistance >= 2) player.setViewDistance(base.viewDistance);
                if (base.simulationDistance >= 2) player.setSimulationDistance(base.simulationDistance);
                if (base.sendViewDistance >= 2) player.setSendViewDistance(base.sendViewDistance);
            }
        }
    }

    private void updateAdaptivePerformance(long now) {
        if (configCache != null) adaptHighLatencyPlayers();
        if (configCache == null || !configCache.adaptivePerformance) {
            if (!"manual".equals(performanceProfile)) restoreAdaptiveDefaults();
            performanceProfile = "manual";
            long configured = configCache == null ? 1_000L : configCache.manualHudRefreshMs;
            hudRefreshIntervalMs = Math.max(500L, Math.min(750L, configured));
            return;
        }
        double tps = Bukkit.getTPS()[0];
        long maxMemory = Runtime.getRuntime().maxMemory();
        long usedMemory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        performanceMemoryRatio = maxMemory <= 0 ? 0 : (double) usedMemory / maxMemory;
        performanceCpuLoad = -1.0;
        var osBean = ManagementFactory.getOperatingSystemMXBean();
        if (osBean instanceof com.sun.management.OperatingSystemMXBean extended) {
            double load = extended.getCpuLoad();
            if (Double.isFinite(load) && load >= 0.0) performanceCpuLoad = Math.min(1.0, load);
        }
        if (performanceCpuLoad < 0.0 && osBean.getSystemLoadAverage() >= 0.0) {
            performanceCpuLoad = Math.min(1.0, osBean.getSystemLoadAverage() / Math.max(1, osBean.getAvailableProcessors()));
        }
        boolean critical = tps < 16.5 || performanceMemoryRatio >= 0.92 || performanceCpuLoad >= 0.92;
        boolean pressured = critical || tps < 18.5 || performanceMemoryRatio >= 0.84 || performanceCpuLoad >= 0.80;
        boolean lightlyPressured = pressured || tps < 19.2 || performanceMemoryRatio >= 0.78 || performanceCpuLoad >= 0.75;
        int pressureLevel = critical ? 3 : pressured ? 2 : lightlyPressured ? 1 : 0;
        performanceProfile = critical ? "emergency" : pressured ? "protected"
                : lightlyPressured ? "light" : tps >= 19.5 && performanceMemoryRatio < 0.75
                && (performanceCpuLoad < 0 || performanceCpuLoad < 0.70) ? "boost" : "balanced";
        hudRefreshIntervalMs = pressured ? 750L : 500L;
        applyWorldPerformance(pressureLevel);
    }

    String resourceStatus() {
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        long max = runtime.maxMemory();
        double tps = Bukkit.getTPS()[0];
        double usedMb = used / 1024.0 / 1024.0;
        double maxMb = max / 1024.0 / 1024.0;
        String cpu = performanceCpuLoad < 0 ? "N/D" : String.format(Locale.ROOT, "%.0f%%", performanceCpuLoad * 100.0);
        String view = Bukkit.getWorlds().isEmpty() ? "N/D" : Integer.toString(Bukkit.getWorlds().get(0).getViewDistance());
        return String.format(Locale.ROOT,
                "Perfil: %s | TPS: %.2f | RAM: %.0f/%.0f MiB (%.0f%%) | CPU: %s | Chunks: %s | Online: %d | HUD: %dms",
                performanceProfile, tps, usedMb, maxMb, performanceMemoryRatio * 100.0, cpu, view,
                Bukkit.getOnlinePlayers().size(), hudRefreshIntervalMs);
    }

    void applyVanish(Player p, boolean enabled) {
        profile(p).vanished = enabled;
        if (enabled) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 1, false, false, false));
        } else {
            p.removePotionEffect(PotionEffectType.INVISIBILITY);
            refreshPlayerListName(p);
        }
        // Reconcile visibility independently for every viewer/target pair.
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (viewer.equals(target)) continue;
                if (profile(target).vanished) {
                    viewer.hidePlayer(this, target);
                    try { viewer.unlistPlayer(target); } catch (IllegalStateException ignored) { }
                    viewer.sendEquipmentChange(target, EquipmentSlot.HAND, null);
                    viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND, null);
                } else {
                    refreshPlayerListName(target);
                    viewer.showPlayer(this, target);
                    try { viewer.listPlayer(target); } catch (IllegalStateException ignored) { }
                    viewer.sendEquipmentChange(target, EquipmentSlot.HAND, target.getInventory().getItemInMainHand());
                    viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND, target.getInventory().getItemInOffHand());
                }
            }
        }
        // Paper may rebuild player-info entries during list/unlist. Reapply the custom
        // Adventure component after reconciliation and once more on the next tick.
        for (Player online : Bukkit.getOnlinePlayers()) refreshPlayerListName(online);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!isEnabled()) return;
            for (Player online : Bukkit.getOnlinePlayers()) {
                refreshPlayerListName(online);
                if (profile(online).vanished) {
                    for (Player viewer : Bukkit.getOnlinePlayers()) {
                        if (viewer == online) continue;
                        viewer.hidePlayer(this, online);
                        try { viewer.unlistPlayer(online); } catch (IllegalStateException ignored) { }
                    }
                }
                renderHud(online);
            }
        }, 1L);
    }

    void renderHud(Player p) { visuals.render(p); }

    /** Rebuild every client-facing surface after a live font/theme/config change. */
    void refreshAppearance() {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (isAuthed(online)) {
                refreshPlayerListName(online);
                renderHud(online); // action bar + header/footer + TAB name
            } else {
                visuals.renderLogin(online);
            }
        }
        refreshOpenMenus();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        UUID id = p.getUniqueId();
        PlayerProfile pr = profile(p);
        authFlow.begin(p);
        pr.afk = false;
        lastActivityAt.put(id, System.currentTimeMillis());
        // OPs with an existing account skip password entry, but never the staff 2FA stage.
        if (p.isOp() && pr.passwordHash != null) passwordVerified.add(id);
        performancePlayerDefaults.put(id, new PlayerDistanceBaseline(p.getViewDistance(), p.getSimulationDistance(), p.getSendViewDistance()));
        loginStarted.put(id, System.currentTimeMillis());
        Location atJoin = p.getLocation().clone();
        lockedLocations.put(id, atJoin);
        if (pr.vanished) event.joinMessage(null);
        else {
            String joinAnnouncement = stylizeLegacy(prefix() + p.getName() + " entrou no servidor.");
            event.joinMessage(visuals.component(joinAnnouncement));
        }
        if (maintenance && !p.hasPermission("simplesmp.staff")) {
            p.kickPlayer("Servidor em manutenção.");
            return;
        }
        String currentHash = currentIpHash(p);
        boolean remembered = !(p.isOp() || p.hasPermission("simplesmp.staff")) && pr.autoLogin
                && pr.lastIpHash != null && currentHash != null
                && constantEquals(pr.lastIpHash, currentHash)
                && pr.lastAuth > 0 && System.currentTimeMillis() - pr.lastAuth <= AUTH_TTL_MS;
        if (pr.passwordHash == null) {
            lock(p);
        } else if (p.isOp() || p.hasPermission("simplesmp.staff")) {
            // OP and staff accounts always require the 2FA stage; AutoLogin never applies.
            lock(p);
        } else if (remembered) {
            authenticated.add(id);
            unlock(p);
        } else {
            lock(p);
        }
        Bukkit.getScheduler().runTask(this, () -> {
            if (p.isOnline()) {
                enforceItemRules(p);
                applyRankPerks(p);
            }
        });
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline() && skinManager != null) skinManager.applySaved(p);
        }, 20L);
        if (pr.vanished) {
            applyVanish(p, true);
            Bukkit.getScheduler().runTask(this, () -> {
                if (p.isOnline() && profile(p).vanished) applyVanish(p, true);
            });
        }
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other == p || !profile(other).vanished) continue;
            p.hidePlayer(this, other);
            try { p.unlistPlayer(other); } catch (IllegalStateException ignored) { }
            p.sendEquipmentChange(other, EquipmentSlot.HAND, null);
            p.sendEquipmentChange(other, EquipmentSlot.OFF_HAND, null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        authenticated.remove(id);
        passwordVerified.remove(id);
        verifiedStaff.remove(id);
        loginStarted.remove(id);
        lockedLocations.remove(id);
        savedGameModes.remove(id);
        lastChat.remove(id);
        lastMessage.remove(id);
        lastReply.remove(id);
        lastLocations.remove(id);
        tpaRequests.remove(id);
        guildInvites.remove(id);
        guiTypes.remove(id);
        guiInventories.remove(id);
        guiTargets.remove(id);
        savedVanish.remove(id);
        antiCheatStates.remove(id);
        performancePlayerDefaults.remove(id);
        highLatencyPlayers.remove(id);
        highLatencyTier.remove(id);
        smoothedPlayerPing.remove(id);
        highPingHudRefreshAt.remove(id);
        pendingKnockbackCompensation.remove(id);
        lastActivityAt.remove(id);
        for (BountyContract bounty : bounties.values()) {
            if (id.equals(bounty.hunter)) bounty.hunter = null;
        }
        saveData();
    }

    void markActivity(Player player) {
        if (player == null || !player.isOnline()) return;
        lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
        if (profile(player).afk) setAfk(player, false, false);
    }

    void setAfk(Player player, boolean enabled, boolean automatic) {
        PlayerProfile state = profile(player);
        if (state.afk == enabled) return;
        state.afk = enabled;
        if (enabled) {
            player.setVelocity(new Vector(0, 0, 0));
            player.setFallDistance(0.0f);
            sendStyled(player, "§6☾ MODO AFK ATIVADO §8» §fProteção contra dano e bloqueio de ações ativos.");
            if (!automatic) broadcastStyled("§8[AFK] §6" + player.getName() + " está ausente.");
        } else {
            lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
            sendStyled(player, automatic ? "§aAtividade detectada. Você saiu do modo AFK." : "§aVocê saiu do modo AFK.");
            broadcastStyled("§8[AFK] §f" + player.getName() + " voltou.");
        }
        saveData();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player p = event.getPlayer();
        Location to = event.getTo();
        boolean moved = to != null && (event.getFrom().getWorld() != to.getWorld()
                || event.getFrom().getX() != to.getX() || event.getFrom().getY() != to.getY()
                || event.getFrom().getZ() != to.getZ());
        if (profile(p).afk) {
            if (moved) setAfk(p, false, true);
            else return;
        }
        if (moved) lastActivityAt.put(p.getUniqueId(), System.currentTimeMillis());
        if (isBlocked(p)) {
            if (event.getTo() != null && (event.getFrom().getX() != event.getTo().getX()
                    || event.getFrom().getY() != event.getTo().getY() || event.getFrom().getZ() != event.getTo().getZ())) {
                event.setCancelled(true);
                Location lock = lockedLocations.get(p.getUniqueId());
                if (lock != null && !p.getWorld().equals(lock.getWorld())) p.teleport(lock);
            }
            return;
        }
        // Teleports are not ordinary movement and must not generate speed flags.
        if (event instanceof PlayerTeleportEvent) {
            antiCheatStates.remove(p.getUniqueId());
            return;
        }
        // OP bypass applies only to SimpleSMP movement checks, never to account authentication.
        if (p.isOp() || !isAuthed(p) || operatorBypass(p)) {
            antiCheatStates.remove(p.getUniqueId());
            return;
        }
        checkMovementIntegrity(p, event.getTo());
    }

    private void checkMovementIntegrity(Player p, Location to) {
        if (to == null || p.isOp() || !isAuthed(p) || p.isFlying() || p.getAllowFlight() || p.isInsideVehicle()
                || p.isGliding() || p.isRiptiding() || p.isInWater()
                || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) {
            antiCheatStates.remove(p.getUniqueId());
            return;
        }
        UUID id = p.getUniqueId();
        long now = System.currentTimeMillis();
        AntiCheatState state = antiCheatStates.computeIfAbsent(id,
                ignored -> new AntiCheatState(to.clone(), now));
        if (state.sample.getWorld() == null || to.getWorld() == null
                || !state.sample.getWorld().equals(to.getWorld())) {
            state.reset(to, now);
            return;
        }

        int ping = Math.max(0, p.getPing());
        long sampleWindow = ping >= 450 ? 1_800L : ping >= 280 ? 1_550L : ping >= 150 ? 1_150L : 900L;
        long elapsed = now - state.sampleAt;
        if (elapsed >= sampleWindow) {
            double distance = state.sample.distance(to);
            state.reset(to, now);
            // Large discontinuities are teleports or knockback, not speed hacks.
            if (distance > 12.0) {
                state.airborneSince = 0L;
                return;
            }
            double speed = distance * 1000.0 / Math.max(1L, elapsed);
            PotionEffect speedEffect = p.getPotionEffect(PotionEffectType.SPEED);
            double latencyAllowance = ping >= 450 ? 7.0 : ping >= 280 ? 5.5 : ping >= 150 ? 2.5 : ping >= 100 ? 1.0 : 0.0;
            double allowed = 9.0 + latencyAllowance + (speedEffect == null ? 0.0 : (speedEffect.getAmplifier() + 1) * 1.5);
            // Knockback can create a legitimate short burst; leave it to vanilla movement handling.
            if (speed > allowed && p.getVelocity().length() < 1.2)
                flagMovement(p, state, "SPEED", String.format(Locale.ROOT, "%.1f blocks/s", speed));
        }

        if (p.isOnGround()) {
            state.airborneSince = 0L;
        } else if (state.airborneSince == 0L) {
            state.airborneSince = now;
        } else if (now - state.airborneSince >= 2_000L
                && Math.abs(p.getVelocity().getY()) < 0.025
                && !p.hasPotionEffect(PotionEffectType.LEVITATION)
                && !Set.of("LADDER", "VINE", "SCAFFOLDING", "WEEPING_VINES", "TWISTING_VINES")
                        .contains(p.getLocation().getBlock().getType().name())) {
            flagMovement(p, state, "FLY", "sustained hover");
            state.airborneSince = now;
        }
    }

    private void flagMovement(Player p, AntiCheatState state, String check, String detail) {
        if (p.isOp() || !isAuthed(p)) { antiCheatStates.remove(p.getUniqueId()); return; }
        long now = System.currentTimeMillis();
        if (now - state.lastAlertAt < 3_000L) return;
        state.lastAlertAt = now;
        state.flags++;
        String message = "[AntiCheat] " + p.getName() + " flagged " + check + " (" + detail + "), flags=" + state.flags;
        record(message);
        getLogger().warning(message);
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("simplesmp.staff") || staff.isOp())
                sendStyled(staff, "§c⚠ §f" + message);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUnauthenticatedDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!profile(player).afk) lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
        if (isBlocked(player) || profile(player).afk) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUnauthenticatedConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (!profile(player).afk) lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
        if (isBlocked(player) || profile(player).afk) { event.setCancelled(true); return; }
        if (!operatorBypass(player) && isBannedItem(event.getItem().getType())) {
            event.setCancelled(true);
            sendStyled(player, "§cEste item está banido neste servidor.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUnauthenticatedPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!profile(player).afk) lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
        if (isBlocked(player) || profile(player).afk) { event.setCancelled(true); return; }
        ItemStack stack = event.getItem().getItemStack();
        if ((!operatorBypass(player) && isBannedItem(stack.getType())) || wouldExceedItemLimit(player, stack.getType(), stack.getAmount())) {
            event.setCancelled(true);
            sendStyled(player, "§cEste item está banido ou excede o limite permitido.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!profile(player).afk) lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
        if (isBlocked(player) || profile(player).afk) { event.setCancelled(true); return; }
        ItemStack item = event.getItem();
        if (item != null && !operatorBypass(player) && isBannedItem(item.getType())) {
            event.setCancelled(true);
            sendStyled(player, "§cEste item está banido neste servidor.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        if (isBlocked(p) || profile(p).afk) { event.setCancelled(true); return; }
        lastActivityAt.put(p.getUniqueId(), System.currentTimeMillis());
        PlayerProfile pr = profile(p);
        pr.blocksMined++;
        Material type = event.getBlock().getType();
        String category = type.name().toLowerCase(Locale.ROOT);
        long coins = 1, xp = 1;
        if (category.contains("ancient_debris")) { coins = 50; xp = 28; category = "netherite"; }
        else if (category.contains("diamond_ore")) { coins = 28; xp = 16; category = "minerio"; }
        else if (category.contains("emerald_ore")) { coins = 24; xp = 14; category = "minerio"; }
        else if (category.contains("gold_ore") || category.contains("lapis_ore") || category.contains("redstone_ore")) { coins = 12; xp = 7; category = "minerio"; }
        else if (category.contains("iron_ore") || category.contains("copper_ore") || category.contains("coal_ore") || category.contains("quartz_ore")) { coins = 7; xp = 4; category = "minerio"; }
        else if (category.contains("wheat") || category.contains("carrot") || category.contains("potato") || category.contains("beetroot") || category.contains("nether_wart")) { coins = 6; xp = 5; category = "colheita"; }
        else if (category.endsWith("_log") || category.contains("_stem")) { coins = 3; xp = 2; }
        long mult = eventMultiplier(category);
        grant(p, coins, xp, mult);
        if (category.equals("minerio") || category.equals("netherite")) {
            Guild g = guildOf(p.getUniqueId());
            if (g != null) g.points++;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if (isBlocked(p) || profile(p).afk) { event.setCancelled(true); return; }
        lastActivityAt.put(p.getUniqueId(), System.currentTimeMillis());
        if (!operatorBypass(p) && isBannedItem(event.getItemInHand().getType())) {
            event.setCancelled(true);
            sendStyled(p, "§cEste item está banido neste servidor.");
            return;
        }
        Material m = event.getBlockPlaced().getType();
        String n = m.name().toLowerCase(Locale.ROOT);
        if (n.contains("wheat") || n.contains("carrot") || n.contains("potato") || n.contains("beetroot")
                || n.contains("nether_wart") || n.contains("sapling") || n.contains("sugar_cane")) {
            profile(p).cropsPlanted++;
            grant(p, 4, 3, eventMultiplier("colheita"));
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player p = event.getEntity();
        PlayerProfile victim = profile(p);
        victim.deaths++;
        victim.lastLocation = p.getLocation().clone();
        Player killer = p.getKiller();
        if (killer != null) {
            profile(killer).kills++;
            Guild killerGuild = guildOf(killer.getUniqueId());
            Guild victimGuild = guildOf(p.getUniqueId());
            String first = killer.getUniqueId().toString();
            String second = p.getUniqueId().toString();
            String pairKey = first.compareTo(second) <= 0 ? first + "-" + second : second + "-" + first;
            long now = System.currentTimeMillis();
            long cooldownUntil = pvpRewardCooldowns.getOrDefault(pairKey, 0L);
            if ((killerGuild == null || victimGuild == null || killerGuild != victimGuild)
                    && cooldownUntil <= now && isAuthed(killer) && !profile(killer).afk
                    && (killer.getGameMode() == GameMode.SURVIVAL || killer.getGameMode() == GameMode.ADVENTURE)
                    && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE)) {
                long rubis = getConfig().getLong("progression.rewards.pvp.rubis", 80L);
                long xp = getConfig().getLong("progression.rewards.pvp.xp", 250L);
                grant(killer, rubis, xp, eventMultiplier("combate"));
                long cooldownMs = Math.max(60L, getConfig().getLong("progression.rewards.pvp.anti-farm-cooldown-seconds", 900L)) * 1_000L;
                pvpRewardCooldowns.put(pairKey, now + cooldownMs);
                sendStyled(killer, "§6⚔ VITÓRIA PvP §8» §e+" + rubis + " Rubis §8• §b+" + xp + " XP");
            }
            BountyContract contract = bounties.get(p.getUniqueId());
            if (contract != null && contract.hunter != null && contract.hunter.equals(killer.getUniqueId())) {
                bounties.remove(p.getUniqueId());
                PlayerProfile hunterProfile = profile(killer);
                hunterProfile.balance = saturatingAdd(hunterProfile.balance, contract.amount);
                sendStyled(killer, "§6♛ RECOMPENSA CONCLUÍDA §8» §f+" + contract.amount + " Rubis por eliminar " + p.getName() + "§6.");
                broadcastStyled(prefix() + "§6" + killer.getName() + " concluiu a recompensa por " + p.getName()
                        + " e recebeu " + contract.amount + " Rubis!");
                if (auditLog != null) auditLog.record("SECURITY", killer.getName(),
                        "bounty-paid target=" + p.getUniqueId() + ";amount=" + contract.amount);
            }
        }
        saveData();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void rewardEliteMobKill(EntityDeathEvent event) {
        if (event.getEntity() instanceof Player) return;
        Player killer = event.getEntity().getKiller();
        if (killer == null || !isAuthed(killer) || profile(killer).afk) return;
        EntityType type = event.getEntity().getType();
        long[] reward = switch (type) {
            case ENDER_DRAGON -> new long[]{350L, 1_200L};
            case WARDEN -> new long[]{180L, 650L};
            case WITHER -> new long[]{150L, 500L};
            case ELDER_GUARDIAN -> new long[]{65L, 220L};
            case RAVAGER -> new long[]{35L, 120L};
            case EVOKER -> new long[]{25L, 90L};
            case PIGLIN_BRUTE -> new long[]{15L, 55L};
            case VINDICATOR -> new long[]{12L, 45L};
            case BREEZE -> new long[]{12L, 40L};
            case GUARDIAN -> new long[]{6L, 20L};
            case HOGLIN, ZOGLIN -> new long[]{8L, 28L};
            default -> null;
        };
        if (reward == null) return;
        long rubis = getConfig().getLong("progression.rewards.mobs."
                + type.name().toLowerCase(Locale.ROOT) + ".rubis", reward[0]);
        long xp = getConfig().getLong("progression.rewards.mobs."
                + type.name().toLowerCase(Locale.ROOT) + ".xp", reward[1]);
        grant(killer, rubis, xp, eventMultiplier("combate"));
        sendStyled(killer, "§6✦ CAÇADA CONCLUÍDA §8» §e+" + rubis + " Rubis §8• §b+" + xp + " XP"
                + " §7(" + type.name() + ")");
        if (auditLog != null) auditLog.record("PROGRESSION", killer.getName(),
                "elite-mob=" + type.name() + ";rubis=" + rubis + ";xp=" + xp);
        saveData();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void markCombatKnockback(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim) || !(event.getDamager() instanceof Player attacker)) return;
        if (!isAuthed(victim) || !isAuthed(attacker) || profile(victim).afk || profile(attacker).afk) return;
        double ping = smoothedPlayerPing.getOrDefault(victim.getUniqueId(), (double) victim.getPing());
        if (ping >= 160) pendingKnockbackCompensation.put(victim.getUniqueId(), System.currentTimeMillis() + 500L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void compensateHighPingKnockback(PlayerVelocityEvent event) {
        Player player = event.getPlayer();
        Long expires = pendingKnockbackCompensation.remove(player.getUniqueId());
        if (expires == null || expires < System.currentTimeMillis() || !isAuthed(player)) return;
        double ping = Math.max(0.0, smoothedPlayerPing.getOrDefault(player.getUniqueId(), (double) player.getPing()));
        if (ping < 160 || profile(player).afk) return;
        // Conservative server-side impulse compensation; it cannot erase physical route latency.
        double horizontalScale = Math.min(1.18, 1.0 + (ping - 150.0) / 1_800.0);
        double verticalScale = Math.min(1.08, 1.0 + (ping - 150.0) / 5_000.0);
        Vector velocity = event.getVelocity().clone();
        velocity.setX(Math.max(-3.9, Math.min(3.9, velocity.getX() * horizontalScale)));
        velocity.setZ(Math.max(-3.9, Math.min(3.9, velocity.getZ() * horizontalScale)));
        velocity.setY(Math.max(-1.5, Math.min(1.5, velocity.getY() * verticalScale)));
        event.setVelocity(velocity);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockAfkInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (profile(player).afk) event.setCancelled(true);
        else lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockAfkInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (profile(player).afk) event.setCancelled(true);
        else lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockAfkEntityInteract(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (profile(player).afk) event.setCancelled(true);
        else lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockAfkHandSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (profile(player).afk) event.setCancelled(true);
        else lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockAfkHotbar(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (profile(player).afk) event.setCancelled(true);
        else lastActivityAt.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void preventHostileTargetingAfk(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player && profile(player).afk) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUnauthenticatedDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && (!isAuthed(player) || profile(player).afk)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUnauthenticatedAttack(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (event.getEntity() instanceof Player victim && profile(victim).afk) { event.setCancelled(true); return; }
        if (damager instanceof Player player && (!isAuthed(player) || profile(player).afk)) {
            event.setCancelled(true);
            return;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player
                && (!isAuthed(player) || profile(player).afk)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        event.setCancelled(true);
        Bukkit.getScheduler().runTask(this, () -> handleChat(p, message));
    }

    private void handleChat(Player p, String message) {
        markActivity(p);
        if (isBlocked(p)) { sendStyled(p, "§cFaça login antes de falar."); return; }
        PlayerProfile pr = profile(p);
        if (pr.muted) { sendStyled(p, "§cVocê está silenciado."); return; }
        if (chatLocked && !p.hasPermission("simplesmp.staff")) { sendStyled(p, "§cChat travado pela equipe."); return; }
        if (message.isBlank() || message.length() > 220) { sendStyled(p, "§cMensagem vazia ou maior que 220 caracteres."); return; }
        long now = System.currentTimeMillis();
        long gap = Math.max(0, slowChat) * 1_000L;
        if (gap > 0 && now - lastChat.getOrDefault(p.getUniqueId(), 0L) < gap) {
            sendStyled(p, "§cAguarde antes de falar novamente.");
            return;
        }
        if (message.trim().equalsIgnoreCase(lastMessage.get(p.getUniqueId())) && message.trim().length() >= 6) {
            sendStyled(p, "§cNão repita a mesma mensagem."); return;
        }
        long letters = message.chars().filter(Character::isLetter).count();
        long upper = message.chars().filter(Character::isUpperCase).count();
        if (letters >= 10 && upper * 100 / letters >= 85) { sendStyled(p, "§cEvite escrever tudo em maiúsculas."); return; }
        lastChat.put(p.getUniqueId(), now);
        lastMessage.put(p.getUniqueId(), message.trim());
        String prefix = (pr.rank == null ? "Viajante" : pr.rank);
        String clan = pr.clan == null ? "" : visuals.palette().highlight() + "[" + stylize(pr.clan, font) + "] ";
        String rankTag = rankTagLegacy(prefix);
        String customTag = displayTag(p);
        String nick = gradientLegacy(stylize(displayNick(p), font), theme);
        VisualEngine.Palette chatPalette = visuals.palette();
        String line = chatPalette.muted() + rankTag + " §8│ " + customTag + clan
                + (p.hasPermission("simplesmp.staff") ? chatPalette.accent() : chatPalette.text())
                + nick + " " + chatPalette.highlight() + "› " + chatPalette.text() + stylizeLegacy(message);
        Bukkit.getOnlinePlayers().forEach(viewer -> sendStyled(viewer, line));
        getLogger().info("[CHAT] [" + prefix + "] " + displayNick(p) + ": " + message);
        if (auditLog != null) auditLog.record("CHAT", p.getName(), message);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void redactSensitiveCommands(PlayerCommandPreprocessEvent event) {
        String raw = event.getMessage();
        String trimmed = raw.stripLeading();
        if (!trimmed.startsWith("/")) return;
        String[] parts = trimmed.substring(1).split("\\s+", 3);
        String label = parts[0].toLowerCase(Locale.ROOT);
        int namespace = label.lastIndexOf(':');
        if (namespace >= 0) label = label.substring(namespace + 1);
        boolean sensitive = Set.of("register", "reg", "login", "l", "2fa", "pin", "changepass").contains(label)
                || (label.equals("autologin") && parts.length > 1
                && Set.of("on", "ativar", "ligar").contains(parts[1].toLowerCase(Locale.ROOT)));
        if (!sensitive) return;
        Player player = event.getPlayer();
        event.setMessage("/" + label + " [REDACTED]");
        event.setCancelled(true);
        Bukkit.getScheduler().runTask(this, () -> Bukkit.dispatchCommand(player, trimmed.substring(1)));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void auditPlayerCommands(PlayerCommandPreprocessEvent event) {
        if (auditLog != null) auditLog.record("COMMAND", event.getPlayer().getName(), AuditLog.sanitizeCommand(event.getMessage()));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (event.isCancelled()) return;
        Player p = event.getPlayer();
        String cmd = event.getMessage().split(" ", 2)[0].toLowerCase(Locale.ROOT);
        if (isAuthed(p)) {
            if (!cmd.equals("/afk")) markActivity(p);
            return;
        }
        if (!Set.of("/register", "/reg", "/login", "/l", "/2fa", "/pin", "/help", "/ajuda").contains(cmd)) {
            event.setCancelled(true);
            sendStyled(p, "§cAutentique-se antes de usar comandos.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (isBlocked(p)) { event.setCancelled(true); return; }
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        if (!operatorBypass(p) && ((current != null && isBannedItem(current.getType())) || (cursor != null && isBannedItem(cursor.getType())))) {
            event.setCancelled(true);
            sendStyled(p, "§cEste item está banido neste servidor.");
            return;
        }
        Bukkit.getScheduler().runTask(this, () -> { if (p.isOnline()) enforceItemRules(p); });
        String menu = guiTypes.get(p.getUniqueId());
        if (menu == null || guiInventories.get(p.getUniqueId()) != event.getView().getTopInventory()) return;
        if (menu.equals("vault")) {
            event.setCancelled(true);
            handleVaultClick(p, event);
            return;
        }
        if (event.getView().getTopInventory() != event.getClickedInventory() || event.getClickedInventory() == null) {
            if (menu.equals("invsee")) { event.setCancelled(true); return; }
            event.setCancelled(true);
            return;
        }
        if (!menu.equals("vault")) event.setCancelled(true);
        int slot = event.getRawSlot();
        if (menu.equals("hub")) {
            switch (slot) {
                case 10 -> openShop(p, false);
                case 11 -> openShop(p, true);
                case 12 -> openKits(p);
                case 13 -> p.openInventory(p.getEnderChest());
                case 14 -> teleport(p, eventSpawn != null ? eventSpawn : spawn);
                case 15 -> p.performCommand("rankup");
                case 16 -> p.performCommand("clan");
                case 22 -> openBountyMenu(p);
                default -> { }
            }
        } else if (menu.equals("shop")) {
            if (slot == 49) { openShop(p, !Boolean.parseBoolean(guiTargets.getOrDefault(p.getUniqueId(), "false"))); return; }
            String itemKey = event.getCurrentItem() == null ? null : event.getCurrentItem().getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "offer"), PersistentDataType.INTEGER) != null
                    ? String.valueOf(event.getCurrentItem().getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "offer"), PersistentDataType.INTEGER)) : null;
            if (itemKey != null) {
                try { transactOffer(p, Integer.parseInt(itemKey), Boolean.parseBoolean(guiTargets.getOrDefault(p.getUniqueId(), "false"))); }
                catch (NumberFormatException ignored) { }
            }
        } else if (menu.equals("bounty")) {
            handleBountyMenuClick(p, event, slot);
        } else if (menu.equals("kits")) {
            String kit = switch (slot) { case 10 -> "inicial"; case 12 -> "combate"; case 14 -> "minerador"; case 16 -> "fazendeiro"; default -> null; };
            if (kit != null) p.performCommand("kit " + kit);
        } else if (menu.equals("admin")) {
            if (!staffVerified(p)) { p.closeInventory(); sendStyled(p, "§cConclua /2fa antes."); return; }
            switch (slot) {
                case 10 -> maintenance = !maintenance;
                case 11 -> chatLocked = !chatLocked;
                case 12 -> { if (!eventNameIsEmpty()) stopEvent(); else startEvent("eclipse", 600); }
                case 13 -> clearDroppedItems();
                case 14 -> Bukkit.getOnlinePlayers().stream().filter(target -> target != p && isAuthed(target)).forEach(target -> target.teleport(p));
                case 15 -> openThemes(p);
                case 16 -> saveData();
                default -> { }
            }
            saveData();
            if (slot != 15) openAdmin(p);
        } else if (menu.equals("themes")) {
            String picked = switch (slot) { case 10 -> "obsidian"; case 11 -> "scarlet"; case 13 -> "gold"; case 15 -> "amethyst"; case 16 -> "ash"; default -> null; };
            if (picked != null) {
                theme = picked;
                themeMode = "manual";
                updateAutomaticAppearance();
                saveData();
                refreshAppearance();
                sendStyled(p, prefix() + "Tema manual: " + picked);
            } else if (slot == 31) {
                themeMode = "auto";
                updateAutomaticAppearance();
                saveData();
                Bukkit.getOnlinePlayers().forEach(this::renderHud);
                refreshOpenMenus();
                sendStyled(p, prefix() + "Tema automático ativado.");
            }
        } else if (menu.equals("invsee")) {
            handleInvseeClick(p, event, slot);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (isBlocked(p)) { event.setCancelled(true); return; }
        ItemStack cursor = event.getOldCursor();
        if (!operatorBypass(p) && cursor != null && isBannedItem(cursor.getType())) {
            event.setCancelled(true);
            sendStyled(p, "§cEste item está banido neste servidor.");
            return;
        }
        Bukkit.getScheduler().runTask(this, () -> { if (p.isOnline()) enforceItemRules(p); });
        Inventory tracked = guiInventories.get(p.getUniqueId());
        if (tracked != null && tracked == event.getView().getTopInventory()) event.setCancelled(true);
    }


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBannedCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir()) return;
        if ((!operatorBypass(player) && isBannedItem(result.getType())) || wouldExceedItemLimit(player, result.getType(), result.getAmount())) {
            event.setCancelled(true);
            sendStyled(player, "§cReceita bloqueada: item banido ou limite atingido.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBannedHopperMove(InventoryMoveItemEvent event) {
        if (isBannedItem(event.getItem().getType())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBannedInventoryPickup(InventoryPickupItemEvent event) {
        if (isBannedItem(event.getItem().getItemStack().getType())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack stack = event.getItem().getItemStack();
        if (!operatorBypass(player) && isBannedItem(stack.getType())) {
            event.setCancelled(true);
            event.getItem().remove();
            sendStyled(player, "§cEste item está banido neste servidor.");
            return;
        }
        if (wouldExceedItemLimit(player, stack.getType(), stack.getAmount())) {
            event.setCancelled(true);
            sendStyled(player, "§cLimite atingido para " + stack.getType().name() + ".");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBannedUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (operatorBypass(player)) return;
        ItemStack stack = event.getItem();
        if (stack != null && isBannedItem(stack.getType())) {
            event.setCancelled(true);
            sendStyled(player, "§cEste item está banido neste servidor.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBannedDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!operatorBypass(player) && isBannedItem(event.getItemDrop().getItemStack().getType())) {
            event.setCancelled(true);
            sendStyled(player, "§cEste item está banido neste servidor.");
        }
    }

    boolean isBannedItem(Material material) {
        return material != null && getConfig().getStringList("items.banned").stream()
                .anyMatch(name -> name.equalsIgnoreCase(material.name()));
    }

    int itemLimit(Material material) {
        if (material == Material.TOTEM_OF_UNDYING) return Math.max(0, getConfig().getInt("items.limits.totem", 2));
        if (material == Material.MACE) return Math.max(0, getConfig().getInt("items.limits.mace", 1));
        return Integer.MAX_VALUE;
    }

    int countItem(Player player, Material material) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == material) total += stack.getAmount();
        }
        return total;
    }

    boolean wouldExceedItemLimit(Player player, Material material, int incoming) {
        if (material == Material.TOTEM_OF_UNDYING && totemOperatorBypass(player)) return false;
        if (material == Material.MACE && operatorBypass(player)) return false;
        int limit = itemLimit(material);
        return limit != Integer.MAX_VALUE && countItem(player, material) + incoming > limit;
    }

    void enforceItemRules(Player player) {
        if (player == null || !player.isOnline()) return;
        org.bukkit.inventory.PlayerInventory inventory = player.getInventory();
        Map<Material, Integer> counts = new EnumMap<>(Material.class);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) continue;
            Material material = stack.getType();
            if (isBannedItem(material) && !operatorBypass(player)) {
                inventory.setItem(slot, null);
                continue;
            }
            if ((material == Material.TOTEM_OF_UNDYING && totemOperatorBypass(player))
                    || (material == Material.MACE && operatorBypass(player))) continue;
            int previous = counts.getOrDefault(material, 0);
            int limit = itemLimit(material);
            if (limit == Integer.MAX_VALUE) continue;
            int allowed = Math.max(0, Math.min(stack.getAmount(), limit - previous));
            int excess = stack.getAmount() - allowed;
            if (excess > 0) {
                if (allowed == 0) inventory.setItem(slot, null);
                else stack.setAmount(allowed);
                player.getWorld().dropItemNaturally(player.getLocation(), new ItemStack(material, excess));
            }
            counts.put(material, previous + allowed);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        UUID id = p.getUniqueId();
        if (guiInventories.get(id) == event.getInventory()) {
            guiInventories.remove(id);
            guiTypes.remove(id);
            guiTargets.remove(id);
        }
    }

    private void handleVaultClick(Player viewer, InventoryClickEvent event) {
        String rawOwner = guiTargets.get(viewer.getUniqueId());
        if (rawOwner == null) return;
        UUID owner;
        try {
            owner = UUID.fromString(rawOwner);
        } catch (IllegalArgumentException ex) {
            getLogger().warning("Baú virtual descartado: UUID inválido.");
            viewer.closeInventory();
            return;
        }
        if (!owner.equals(viewer.getUniqueId()) && !staffVerified(viewer)) return;

        Inventory top = event.getView().getTopInventory();
        int rawSlot = event.getRawSlot();
        if (event.getClickedInventory() == top && rawSlot >= 0 && rawSlot < 27) {
            ItemStack item = top.getItem(rawSlot);
            if (item == null || item.getType().isAir()) return;
            top.setItem(rawSlot, null);
            Map<Integer, ItemStack> overflow = viewer.getInventory().addItem(item.clone());
            overflow.values().forEach(stack -> viewer.getWorld().dropItemNaturally(viewer.getLocation(), stack));
            profile(owner).vault[rawSlot] = null;
            saveData();
            return;
        }

        if (event.getClickedInventory() != event.getView().getBottomInventory()) return;
        int relativeSlot = rawSlot - top.getSize();
        if (relativeSlot < 0 || relativeSlot >= 36) return;
        int playerSlot = relativeSlot < 27 ? relativeSlot + 9 : relativeSlot - 27;
        ItemStack item = viewer.getInventory().getItem(playerSlot);
        if (item == null || item.getType().isAir()) return;
        if (!VAULT_ITEMS.contains(item.getType().name())) {
            sendStyled(viewer, "§cItem não catalogado no Baú do Fim.");
            return;
        }
        PlayerProfile ownerProfile = profile(owner);
        int freeSlot = -1;
        for (int i = 0; i < ownerProfile.vault.length; i++) {
            if (ownerProfile.vault[i] == null || ownerProfile.vault[i].getType().isAir()) {
                freeSlot = i;
                break;
            }
        }
        if (freeSlot < 0) {
            sendStyled(viewer, "§cBaú cheio (27/27)!");
            return;
        }
        ownerProfile.vault[freeSlot] = new ItemStack(item.getType(), item.getAmount());
        viewer.getInventory().setItem(playerSlot, null);
        top.setItem(freeSlot, ownerProfile.vault[freeSlot].clone());
        saveData();
    }

    private void grant(Player p, long coins, long xp, long multiplier) {
        PlayerProfile pr = profile(p);
        int rank = rankIndex(pr.rank);
        long addedCoins = Math.round(coins * RANK_MULTIPLIER[rank] * Math.max(1, multiplier));
        pr.balance = saturatingAdd(pr.balance, addedCoins);
        // XP nunca promove automaticamente: o jogador precisa comprar o próximo rank
        // com Rubis usando /rankup, evitando saltos gratuitos por farms de mobs.
        pr.xp = saturatingAdd(pr.xp, xp * Math.max(1, multiplier));
    }

    void applyRankPerks(Player player) {
        if (player == null || !player.isOnline()) return;
        int rank = rankIndex(profile(player).rank);
        var maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            double desired = 20.0 + RANK_EXTRA_HEALTH[rank];
            maxHealth.setBaseValue(desired);
            if (player.getHealth() > desired) player.setHealth(desired);
        }
        if (rank == RANKS.length - 1) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 1, false, false, true));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 1, false, false, true));
        } else {
            player.removePotionEffect(PotionEffectType.STRENGTH);
            player.removePotionEffect(PotionEffectType.RESISTANCE);
        }
    }

    static int requiredRankForOffer(int index) {
        return switch (index) {
            case 2, 9, 10, 14, 15, 21 -> 3; // Escarlate/Arcano e acima
            case 16, 19, 20 -> 4;          // Soberano e acima
            case 17, 18 -> 5;              // Imortal e acima
            case 22 -> 2;                  // XP bottles: Escarlate e acima
            default -> 0;
        };
    }

    private long eventMultiplier(String category) {
        if (eventNameIsEmpty() || !"ATIVO".equals(eventPhase)) return 1;
        if ("mineracao".equals(eventKind) && !category.equals("minerio") && !category.equals("netherite")) return 1;
        if ("colheita".equals(eventKind) && !category.equals("colheita")) return 1;
        return Math.max(1, eventMultiplier);
    }

    boolean eventNameIsEmpty() { return eventName == null || eventName.isBlank(); }

    void startEvent(String raw, int seconds) {
        String preset = raw.toLowerCase(Locale.ROOT);
        eventKind = preset;
        eventPhase = "PREPARAÇÃO";
        eventGrace = 0;
        eventMultiplier = 2;
        switch (preset) {
            case "eclipse" -> { eventName = "ECLIPSE ESCARLATE"; eventPhase = "ATIVO"; eventSeconds = Math.max(30, seconds); }
            case "lua", "bloodmoon" -> { eventName = "LUA DE SANGUE"; eventPhase = "ATIVO"; eventSeconds = Math.max(30, seconds); eventKind = "lua"; }
            case "guerra", "war" -> { eventName = "GUERRA DE CLÃS"; eventSeconds = 30; eventGrace = 60; eventActive = Math.max(60, seconds); eventKind = "guerra"; }
            case "mineracao", "mine" -> { eventName = "FEBRE DA MINERAÇÃO"; eventPhase = "ATIVO"; eventSeconds = Math.max(30, seconds); eventKind = "mineracao"; }
            case "colheita", "farm" -> { eventName = "COLHEITA REAL"; eventPhase = "ATIVO"; eventSeconds = Math.max(30, seconds); eventKind = "colheita"; }
            case "torneio", "arena" -> { eventName = "TORNEIO DA COROA"; eventSeconds = 30; eventGrace = 10; eventActive = Math.max(60, seconds); eventMultiplier = 1; eventKind = "torneio"; }
            default -> { eventName = preset.toUpperCase(Locale.ROOT); eventSeconds = 20; eventActive = Math.max(30, seconds); }
        }
        broadcastStyled(prefix() + "§cEvento iniciado: " + eventName + " (" + eventSeconds + "s)");
        if (sounds) Bukkit.getOnlinePlayers().forEach(p -> p.playSound(p.getLocation(), Sound.EVENT_RAID_HORN, .65f, 1f));
        if ("eclipse".equals(preset) || "lua".equals(preset) || "bloodmoon".equals(preset)) {
            for (Player p : Bukkit.getOnlinePlayers()) p.sendTitle(gradientLegacy(eventName, "eclipse"),
                    "§6" + eventPhase + " • " + eventSeconds + "s • " + eventMultiplier + "x XP/Rubis", 10, 65, 15);
        }
    }

    void advanceEvent() {
        if ("PREPARAÇÃO".equals(eventPhase)) {
            if (eventGrace > 0) { eventPhase = "PAZ"; eventSeconds = eventGrace; }
            else { eventPhase = "ATIVO"; eventSeconds = eventActive; }
        } else if ("PAZ".equals(eventPhase)) {
            eventPhase = "ATIVO"; eventSeconds = eventActive;
        } else {
            stopEvent();
            return;
        }
        broadcastStyled(prefix() + "§6" + eventName + " • Fase: " + eventPhase);
        Bukkit.getOnlinePlayers().forEach(p -> p.sendTitle("§c" + eventName, "§6Fase: " + eventPhase, 8, 55, 15));
    }

    void stopEvent() {
        String name = eventName;
        eventName = null;
        eventPhase = null;
        eventKind = null;
        eventSeconds = 0;
        broadcastStyled(prefix() + "§6Evento encerrado: " + name);
    }

    private void clearDroppedItems() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) for (Entity entity : world.getEntities()) {
            if (entity instanceof Item) { entity.remove(); removed++; }
        }
        getLogger().info("ClearLag removeu " + removed + " itens.");
    }

    void teleport(Player p, Location location) {
        if (location == null || location.getWorld() == null) { sendStyled(p, "§cDestino ainda não foi definido."); return; }
        lastLocations.put(p.getUniqueId(), p.getLocation().clone());
        p.teleportAsync(location).thenAccept(ok -> {
            if (ok) sendStyled(p, prefix() + "Teleportado.");
            else sendStyled(p, "§cFalha no teleporte.");
        });
    }

    void openHub(Player p) {
        Inventory inv = createMenu(p, "hub", 27, "§6♛ " + gradientLegacy("Central SimpleSMP", theme) + " ♛", null);
        decorate(inv);
        put(inv, 4, Material.NETHER_STAR, "§6♛ " + p.getName() + " • " + profile(p).rank + " • $" + profile(p).balance);
        put(inv, 10, Material.EMERALD, "§a🛒 Loja: Comprar");
        put(inv, 11, Material.GOLD_INGOT, "§6💰 Loja: Vender");
        put(inv, 12, Material.IRON_SWORD, "§c⚔ Kits do Servidor");
        put(inv, 13, Material.ENDER_CHEST, "§5◈ Baú do Fim Virtual");
        put(inv, 14, Material.BEACON, eventBanner() == null ? "§d✦ Evento / Spawn" : "§d" + eventBanner());
        put(inv, 15, Material.EXPERIENCE_BOTTLE, "§6♛ Subir Rank (/rankup)");
        Guild clan = guildOf(p.getUniqueId());
        put(inv, 16, Material.SHIELD, clan == null ? "§5🛡 /clan criar <TAG> <Nome>" : "§5🛡 Clã [" + clan.tag + "]");
        put(inv, 22, Material.TARGET, "§c♛ Recompensas & Caçadas");
        p.openInventory(inv);
    }

    void openBountyMenu(Player player) {
        Inventory inv = createMenu(player, "bounty", 54,
                "§4♛ §lMERCADO DE RECOMPENSAS §8• §cCaçadas", "main");
        decorate(inv);
        PlayerProfile owner = profile(player);
        put(inv, 4, Material.GOLD_INGOT, "§6Seu saldo: §f" + owner.balance + " Rubis");
        put(inv, 49, Material.WRITABLE_BOOK, "§c♛ CONTRATOS ATIVOS §8• §7Clique para ver e aceitar");
        put(inv, 50, Material.BARRIER, "§7Fechar menu");
        int[] slots = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};
        List<? extends Player> targets = Bukkit.getOnlinePlayers().stream()
                .filter(target -> !target.getUniqueId().equals(player.getUniqueId()))
                .filter(this::isAuthed)
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        for (int i = 0; i < Math.min(slots.length, targets.size()); i++) {
            Player target = targets.get(i);
            BountyContract contract = bounties.get(target.getUniqueId());
            String bountyText = contract == null ? "§7Sem recompensa ativa" : "§6Recompensa: §f" + contract.amount + " Rubis";
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(target);
            meta.displayName(visuals.component(stylizeLegacy("§c♛ §f" + target.getName())));
            meta.lore(List.of(
                    visuals.component(stylizeLegacy(bountyText)),
                    visuals.component(stylizeLegacy("§7Clique para escolher o valor")),
                    visuals.component(stylizeLegacy("§8Alvo: " + target.getName()))
            ));
            meta.getPersistentDataContainer().set(new NamespacedKey(this, "bounty-target"),
                    PersistentDataType.STRING, target.getUniqueId().toString());
            head.setItemMeta(meta);
            inv.setItem(slots[i], head);
        }
        if (targets.isEmpty()) put(inv, 22, Material.BARRIER, "§cNenhum jogador disponível no momento");
        player.openInventory(inv);
    }

    private void openBountyAmountMenu(Player player, UUID targetId) {
        Player target = Bukkit.getPlayer(targetId);
        if (target == null || !isAuthed(target)) {
            sendStyled(player, "§cEsse alvo não está mais disponível.");
            openBountyMenu(player);
            return;
        }
        Inventory inv = createMenu(player, "bounty", 27,
                "§4♛ §lDEFINIR RECOMPENSA §8• §c" + target.getName(), "amount:" + targetId);
        decorate(inv);
        put(inv, 4, Material.PLAYER_HEAD, "§cAlvo: §f" + target.getName());
        long[] amounts = {100, 500, 1_000, 5_000, 10_000};
        int[] slots = {10, 11, 13, 15, 16};
        Material[] icons = {Material.COPPER_INGOT, Material.IRON_INGOT, Material.GOLD_INGOT,
                Material.DIAMOND, Material.EMERALD};
        for (int i = 0; i < amounts.length; i++) {
            ItemStack item = new ItemStack(icons[i]);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(visuals.component(stylizeLegacy("§6+" + amounts[i] + " Rubis")));
            meta.lore(List.of(
                    visuals.component(stylizeLegacy("§7Adicionar este valor à recompensa")),
                    visuals.component(stylizeLegacy("§8Seu saldo: " + profile(player).balance + " Rubis"))
            ));
            meta.getPersistentDataContainer().set(new NamespacedKey(this, "bounty-amount"),
                    PersistentDataType.LONG, amounts[i]);
            item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }
        put(inv, 22, Material.ARROW, "§7Voltar aos jogadores");
        player.openInventory(inv);
    }

    private void openBountyContracts(Player player) {
        Inventory inv = createMenu(player, "bounty", 54,
                "§4♛ §lQUADRO DE CAÇADAS §8• §cContratos", "contracts");
        decorate(inv);
        put(inv, 4, Material.GOLD_INGOT, "§6Seu saldo: §f" + profile(player).balance + " Rubis");
        put(inv, 49, Material.ARROW, "§7Voltar aos alvos");
        put(inv, 50, Material.BARRIER, "§7Fechar menu");
        int[] slots = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};
        List<Map.Entry<UUID, BountyContract>> active = bounties.entrySet().stream()
                .sorted(Map.Entry.<UUID, BountyContract>comparingByValue(
                        Comparator.comparingLong((BountyContract bounty) -> bounty.amount).reversed()))
                .toList();
        int count = Math.min(slots.length, active.size());
        for (int i = 0; i < count; i++) {
            Map.Entry<UUID, BountyContract> entry = active.get(i);
            OfflinePlayer target = Bukkit.getOfflinePlayer(entry.getKey());
            BountyContract contract = entry.getValue();
            String hunterName = contract.hunter == null ? "Livre" : Optional.ofNullable(Bukkit.getOfflinePlayer(contract.hunter).getName()).orElse("Caçador reservado");
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(target);
            meta.displayName(visuals.component(stylizeLegacy("§c♛ §f" + Optional.ofNullable(target.getName()).orElse("Jogador"))));
            meta.lore(List.of(
                    visuals.component(stylizeLegacy("§6Prêmio: §f" + contract.amount + " Rubis")),
                    visuals.component(stylizeLegacy("§7Caçador: §f" + hunterName)),
                    visuals.component(stylizeLegacy(contract.hunter == null ? "§aClique para aceitar a caçada" : "§8Contrato já reservado"))
            ));
            meta.getPersistentDataContainer().set(new NamespacedKey(this, "bounty-contract"),
                    PersistentDataType.STRING, entry.getKey().toString());
            head.setItemMeta(meta);
            inv.setItem(slots[i], head);
        }
        if (active.isEmpty()) put(inv, 22, Material.BARRIER, "§7Nenhum contrato ativo");
        player.openInventory(inv);
    }

    private void handleBountyMenuClick(Player player, InventoryClickEvent event, int slot) {
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) return;
        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;
        var data = meta.getPersistentDataContainer();
        String targetRaw = data.get(new NamespacedKey(this, "bounty-target"), PersistentDataType.STRING);
        String contractRaw = data.get(new NamespacedKey(this, "bounty-contract"), PersistentDataType.STRING);
        Long amount = data.get(new NamespacedKey(this, "bounty-amount"), PersistentDataType.LONG);
        if (slot == 50) { player.closeInventory(); return; }
        String page = guiTargets.getOrDefault(player.getUniqueId(), "main");
        if (slot == 49) {
            if ("contracts".equals(page)) openBountyMenu(player);
            else if ("main".equals(page)) openBountyContracts(player);
            return;
        }
        if (slot == 22 && page.startsWith("amount:")) {
            openBountyMenu(player);
            return;
        }
        if (targetRaw != null) {
            try { openBountyAmountMenu(player, UUID.fromString(targetRaw)); }
            catch (IllegalArgumentException ignored) { sendStyled(player, "§cAlvo inválido."); }
            return;
        }
        if (amount != null) {
            String rawTarget = guiTargets.get(player.getUniqueId());
            if (rawTarget != null && rawTarget.startsWith("amount:")) rawTarget = rawTarget.substring("amount:".length());
            UUID targetId;
            try { targetId = UUID.fromString(rawTarget); }
            catch (RuntimeException ex) { sendStyled(player, "§cSeleção expirada."); openBountyMenu(player); return; }
            PlayerProfile payer = profile(player);
            if (payer.balance < amount) {
                sendStyled(player, "§cSaldo insuficiente para essa recompensa.");
                return;
            }
            Player target = Bukkit.getPlayer(targetId);
            if (target == null || !isAuthed(target) || targetId.equals(player.getUniqueId())) {
                sendStyled(player, "§cO alvo não está mais disponível.");
                openBountyMenu(player);
                return;
            }
            payer.balance -= amount;
            BountyContract existing = bounties.get(targetId);
            if (existing == null) bounties.put(targetId, new BountyContract(amount, null));
            else existing.amount = saturatingAdd(existing.amount, amount);
            saveData();
            broadcastStyled("§4♛ RECOMPENSA ATUALIZADA §8» §f" + target.getName()
                    + " §cvale agora §f" + bounties.get(targetId).amount + " Rubis§c!");
            sendStyled(player, "§aRecompensa adicionada. Saldo restante: " + payer.balance + " Rubis.");
            openBountyMenu(player);
            return;
        }
        if (contractRaw != null) {
            UUID targetId;
            try { targetId = UUID.fromString(contractRaw); }
            catch (IllegalArgumentException ex) { return; }
            BountyContract contract = bounties.get(targetId);
            if (contract == null) { sendStyled(player, "§cEste contrato não está mais ativo."); openBountyContracts(player); return; }
            if (contract.hunter != null && !contract.hunter.equals(player.getUniqueId())) {
                sendStyled(player, "§cEsta caçada já foi aceita por outro jogador.");
                return;
            }
            if (targetId.equals(player.getUniqueId())) {
                sendStyled(player, "§cVocê não pode aceitar uma recompensa sobre si mesmo.");
                return;
            }
            for (Map.Entry<UUID, BountyContract> entry : bounties.entrySet()) {
                if (player.getUniqueId().equals(entry.getValue().hunter) && !entry.getKey().equals(targetId)) {
                    sendStyled(player, "§cVocê já possui outra caçada ativa.");
                    return;
                }
            }
            if (contract.hunter != null) {
                sendStyled(player, "§eVocê já aceitou esta caçada.");
                return;
            }
            contract.hunter = player.getUniqueId();
            saveData();
            sendStyled(player, "§6Caçada aceita! Elimine o alvo para receber " + contract.amount + " Rubis.");
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) sendStyled(target, "§cUm caçador aceitou sua recompensa.");
            if (auditLog != null) auditLog.record("SECURITY", player.getName(),
                    "bounty-accepted target=" + targetId + ";amount=" + contract.amount);
            openBountyContracts(player);
        }
    }

    void openShop(Player p, boolean sell) {
        Inventory inv = createMenu(p, "shop", 54, sell ? "§5❖ Loja SimpleSMP • VENDER ❖" : "§5❖ Loja SimpleSMP • COMPRAR ❖", Boolean.toString(sell));
        decorate(inv);
        int playerRank = rankIndex(profile(p).rank);
        put(inv, 4, Material.SUNFLOWER, "§6✦ Saldo: $" + profile(p).balance + " Rubis");
        put(inv, 46, Material.NETHER_STAR, "§cRank: §f" + profile(p).rank + " §8• §7Multiplicador de venda: " + RANK_MULTIPLIER[playerRank] + "x");
        put(inv, 48, Material.CRIMSON_SIGN, "§5◈ /sell • /sellall • /menu");
        put(inv, 49, sell ? Material.GOLD_INGOT : Material.EMERALD, sell ? "§6🔄 COMPRAR (Clique p/ VENDER)" : "§a🔄 VENDER (Clique p/ COMPRAR)");
        put(inv, 50, Material.NETHER_STAR, "§6✦ Entrega Imediata ✦");
        for (int i = 0; i < OFFERS.length; i++) {
            Material material = Material.matchMaterial(OFFERS[i][0]);
            if (material == null) continue;
            int amount = Integer.parseInt(OFFERS[i][1]);
            ItemStack item = new ItemStack(material, Math.min(amount, material.getMaxStackSize()));
            ItemMeta meta = item.getItemMeta();
            int requiredRank = requiredRankForOffer(i);
            boolean locked = !sell && playerRank < requiredRank;
            long basePrice = Long.parseLong(OFFERS[i][2]);
            long rankPrice = Math.max(1L, Math.round(basePrice * (1.0 - Math.min(0.10, playerRank * 0.02))));
            long sellPrice = Math.round(Long.parseLong(OFFERS[i][3]) * RANK_MULTIPLIER[playerRank]);
            meta.displayName(visuals.component(stylizeLegacy(locked
                    ? "§c🔒 " + OFFERS[i][4] + " — BLOQUEADO"
                    : sell ? "§a💰 " + OFFERS[i][4] + " — +$" + sellPrice
                    : "§6🛒 " + OFFERS[i][4] + " — $" + rankPrice)));
            if (requiredRank > 0) {
                String rankName = RANKS[Math.min(requiredRank, RANKS.length - 1)];
                meta.lore(List.of(visuals.component(locked ? "§cRequer rank: " + rankName : "§7Requisito: " + rankName + " ou superior"),
                        visuals.component(sell ? "§7Venda disponível para todos os ranks" : "§7Desconto de rank aplicado no preço")));
            } else if (!sell) {
                meta.lore(List.of(visuals.component("§7Disponível para todos os ranks"), visuals.component("§7Desconto por rank: " + Math.min(10, playerRank * 2) + "%")));
            }
            meta.getPersistentDataContainer().set(new NamespacedKey(this, "offer"), PersistentDataType.INTEGER, i);
            item.setItemMeta(meta);
            inv.setItem(OFFER_SLOTS[i], item);
        }
        p.openInventory(inv);
    }

    void openKits(Player p) {
        Inventory inv = createMenu(p, "kits", 27, "§c⚔ Kits SimpleSMP ⚔", null);
        decorate(inv);
        put(inv, 10, Material.IRON_SWORD, "§f⚔ Kit Inicial (30m)");
        put(inv, 12, Material.DIAMOND_SWORD, "§c🛡 Kit Combate PvP (30m)");
        put(inv, 14, Material.IRON_PICKAXE, "§5⛏ Kit Minerador (30m)");
        put(inv, 16, Material.GOLDEN_CARROT, "§6🌱 Kit Fazendeiro (30m)");
        p.openInventory(inv);
    }

    void openAdmin(Player p) {
        Inventory inv = createMenu(p, "admin", 27, "§5🛡 Painel Staff SimpleSMP", null);
        decorate(inv);
        put(inv, 10, maintenance ? Material.REDSTONE_TORCH : Material.LEVER,
                (maintenance ? "§c⚠ Manutenção: ON" : "§aManutenção: OFF"));
        put(inv, 11, Material.BARRIER,
                chatLocked ? "§c🔒 Chat Global: TRAVADO" : "§aChat Global: ABERTO");
        put(inv, 12, Material.ENDER_EYE,
                eventNameIsEmpty() ? "§5Eclipse 2x: INICIAR 10m" : "§cEclipse 2x: PARAR");
        put(inv, 13, Material.FEATHER, "§6⚙ Executar ClearLag");
        put(inv, 14, Material.ENDER_PEARL, "§c⚡ Puxar Todos (TpAll)");
        put(inv, 15, Material.PAINTING, "§5🎨 Seletor de Temas");
        put(inv, 16, Material.CHEST, "§a💾 Salvar DB (Som: " + (sounds ? "ON" : "OFF") + ")");
        p.openInventory(inv);
    }

    void openThemes(Player p) {
        Inventory inv = createMenu(p, "themes", 54, "§5🎨 Temas SimpleSMP " + ("auto".equals(themeMode) ? "§a[AUTO]" : "§e[MANUAL]") + " 🎨", null);
        decorate(inv);
        String[] ids = {"obsidian", "scarlet", "gold", "amethyst", "ash"};
        String[] labels = {"Obsidiana Real", "Eclipse Escarlate", "Sombra Dourada", "Ametista & Sangue", "Cinza Carmesim"};
        Material[] icons = {Material.NETHER_STAR, Material.RED_NETHER_BRICKS, Material.GOLD_BLOCK, Material.AMETHYST_SHARD, Material.REDSTONE_BLOCK};
        int[] slots = {10, 11, 13, 15, 16};
        for (int i = 0; i < ids.length; i++) put(inv, slots[i], icons[i], "§f" + labels[i] + (ids[i].equals(theme) ? " §a✔ ATIVO" : ""));
        put(inv, 31, Material.COMPASS, "§a✦ Tema automático: " + ("auto".equals(themeMode) ? "§aATIVO" : "§cDESATIVADO"));
        p.openInventory(inv);
    }

    void openVault(Player viewer, UUID owner) {
        String title = owner.equals(viewer.getUniqueId())
                ? "§5◈ Seu Baú do Fim ◈"
                : "§5👁 EnderSee: " + Bukkit.getOfflinePlayer(owner).getName();
        Inventory inv = createMenu(viewer, "vault", 27, title, owner.toString());
        ItemStack[] contents = profile(owner).vault;
        for (int i = 0; i < contents.length; i++) inv.setItem(i, contents[i]);
        viewer.openInventory(inv);
    }

    private Inventory createMenu(Player p, String type, int size, String title, String target) {
        Inventory inventory = Bukkit.createInventory(p, size, visuals.component(stylizeLegacy(title)));
        playThemeEffect(p);
        UUID id = p.getUniqueId();
        guiTypes.put(id, type);
        guiInventories.put(id, inventory);
        if (target != null) guiTargets.put(id, target);
        else guiTargets.remove(id);
        return inventory;
    }

    private void playThemeEffect(Player p) {
        if (!sounds) return;
        Sound sound = switch (theme) {
            case "scarlet", "crimson", "eclipse" -> Sound.BLOCK_BEACON_POWER_SELECT;
            case "obsidian", "royal" -> Sound.BLOCK_RESPAWN_ANCHOR_CHARGE;
            case "gold" -> Sound.BLOCK_NOTE_BLOCK_BELL;
            case "amethyst" -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
            case "ash" -> Sound.BLOCK_NOTE_BLOCK_BIT;
            default -> Sound.BLOCK_NOTE_BLOCK_BIT;
        };
        p.playSound(p.getLocation(), sound, 0.55f, 1.15f);
    }

    private void decorate(Inventory inv) {
        Material corner;
        Material even;
        Material odd;
        switch (theme) {
            case "scarlet", "crimson", "eclipse" -> {
                corner = Material.MAGENTA_STAINED_GLASS_PANE;
                even = Material.RED_STAINED_GLASS_PANE;
                odd = Material.BLACK_STAINED_GLASS_PANE;
            }
            case "gold", "gilded" -> {
                corner = Material.YELLOW_STAINED_GLASS_PANE;
                even = Material.ORANGE_STAINED_GLASS_PANE;
                odd = Material.BLACK_STAINED_GLASS_PANE;
            }
            case "amethyst", "purple" -> {
                corner = Material.YELLOW_STAINED_GLASS_PANE;
                even = Material.PURPLE_STAINED_GLASS_PANE;
                odd = Material.BLACK_STAINED_GLASS_PANE;
            }
            case "ash", "crimsonash", "midnight" -> {
                corner = Material.RED_STAINED_GLASS_PANE;
                even = Material.PURPLE_STAINED_GLASS_PANE;
                odd = Material.GRAY_STAINED_GLASS_PANE;
            }
            default -> {
                corner = Material.YELLOW_STAINED_GLASS_PANE;
                even = Material.PURPLE_STAINED_GLASS_PANE;
                odd = Material.BLACK_STAINED_GLASS_PANE;
            }
        }
        for (int slot = 0; slot < inv.getSize(); slot++) {
            int row = slot / 9, col = slot % 9;
            if (row == 0 || row == inv.getSize() / 9 - 1 || col == 0 || col == 8) {
                boolean isCorner = (row == 0 || row == inv.getSize() / 9 - 1) && (col == 0 || col == 8);
                Material pane = isCorner ? corner : (row + col) % 2 == 0 ? even : odd;
                put(inv, slot, pane, "§6✧");
            }
        }
    }

    private void put(Inventory inv, int slot, Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(visuals.component(stylizeLegacy(name)));
        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }

    private void transactOffer(Player p, int index, boolean sell) {
        if (index < 0 || index >= OFFERS.length) return;
        String[] offer = OFFERS[index];
        Material material = Material.matchMaterial(offer[0]);
        int quantity = Integer.parseInt(offer[1]);
        long price = Long.parseLong(sell ? offer[3] : offer[2]);
        PlayerProfile pr = profile(p);
        if (sell) price = Math.round(price * RANK_MULTIPLIER[rankIndex(pr.rank)]);
        if (!sell) {
            int requiredRank = requiredRankForOffer(index);
            int currentRank = rankIndex(pr.rank);
            if (currentRank < requiredRank) {
                sendStyled(p, "§cEste item exige o rank " + RANKS[requiredRank] + " ou superior.");
                return;
            }
            price = Math.max(1L, Math.round(price * (1.0 - Math.min(0.10, currentRank * 0.02))));
        }
        if (sell) {
            if (!removeItems(p, material, quantity)) { sendStyled(p, "§cVocê não tem " + offer[4] + " suficiente."); return; }
            pr.balance = saturatingAdd(pr.balance, price);
        } else {
            if (pr.balance < price) { sendStyled(p, "§cSaldo insuficiente. Custa $" + price + "."); return; }
            if (!canFit(p, material, quantity)) { sendStyled(p, "§cInventário sem espaço suficiente."); return; }
            p.getInventory().addItem(new ItemStack(material, quantity));
            pr.balance -= price;
        }
        saveData();
        sendStyled(p, prefix() + (sell ? "Vendido por +$" : "Comprado por -$") + price + ". Saldo: $" + pr.balance);
        openShop(p, sell);
    }

    private boolean canFit(Player p, Material material, int count) {
        int remaining = count;
        int max = material.getMaxStackSize();
        for (ItemStack stack : p.getInventory().getStorageContents()) {
            if (stack == null || stack.getType().isAir()) remaining -= max;
            else if (stack.getType() == material) remaining -= Math.max(0, max - stack.getAmount());
            if (remaining <= 0) return true;
        }
        return false;
    }

    private boolean removeItems(Player p, Material material, int count) {
        if (p.getInventory().contains(material, count) == false) return false;
        int left = count;
        for (int slot = 0; slot < p.getInventory().getSize() && left > 0; slot++) {
            ItemStack item = p.getInventory().getItem(slot);
            if (item == null || item.getType() != material) continue;
            int take = Math.min(left, item.getAmount());
            item.setAmount(item.getAmount() - take);
            left -= take;
            if (item.getAmount() <= 0) p.getInventory().setItem(slot, null);
        }
        return left == 0;
    }

    private void handleInvseeClick(Player staff, InventoryClickEvent event, int slot) {
        String target = guiTargets.get(staff.getUniqueId());
        Player victim = target == null ? null : Bukkit.getPlayerExact(target);
        if (victim == null) { sendStyled(staff, "§cJogador desconectou."); staff.closeInventory(); return; }
        if (slot == 44) {
            victim.getInventory().clear();
            victim.getInventory().setArmorContents(new ItemStack[4]);
            victim.getInventory().setItemInOffHand(null);
            openInvsee(staff, victim);
        } else if (slot >= 0 && slot < 36) {
            ItemStack item = victim.getInventory().getItem(slot);
            if (item != null) {
                victim.getInventory().setItem(slot, null);
                Map<Integer, ItemStack> overflow = staff.getInventory().addItem(item);
                overflow.values().forEach(stack -> staff.getWorld().dropItemNaturally(staff.getLocation(), stack));
                staff.updateInventory();
                openInvsee(staff, victim);
            }
        }
    }

    void openInvsee(Player staff, Player target) {
        Inventory inv = createMenu(staff, "invsee", 45, "§5InvSee: " + target.getName(), target.getName());
        for (int i = 0; i < 36; i++) inv.setItem(i, target.getInventory().getItem(i));
        for (int i = 0; i < 4; i++) inv.setItem(36 + i, target.getInventory().getArmorContents()[i]);
        inv.setItem(40, target.getInventory().getItemInOffHand());
        put(inv, 44, Material.BARRIER, "§cLimpar inventário do alvo");
        staff.openInventory(inv);
    }

    private static int rankIndex(String rank) {
        for (int i = 0; i < RANKS.length; i++) if (RANKS[i].equalsIgnoreCase(rank)) return i;
        return 0;
    }

    static long saturatingAdd(long a, long b) {
        if (b > 0 && a > Long.MAX_VALUE - b) return Long.MAX_VALUE;
        return a + b;
    }

    static String rankProgress(PlayerProfile p) {
        int i = rankIndex(p.rank);
        if (i >= RANKS.length - 1) return "MAX";
        long span = Math.max(1, RANK_XP[i + 1] - RANK_XP[i]);
        long done = Math.max(0, Math.min(span, p.xp - RANK_XP[i]));
        return "★".repeat((int) Math.min(5, done * 5 / span)) + "☆".repeat((int) Math.max(0, 5 - done * 5 / span));
    }

    String rankMiniProgress(PlayerProfile p) {
        int i = rankIndex(p.rank);
        if (i >= RANKS.length - 1) return "§5[★★★★★]";
        long span = Math.max(1, RANK_XP[i + 1] - RANK_XP[i]);
        long done = Math.max(0, Math.min(span, p.xp - RANK_XP[i]));
        int filled = (int) Math.min(5, done * 5 / span);
        return visuals.palette().primary() + "[" + "▪".repeat(filled) + "▫".repeat(5 - filled) + "]";
    }

    String rankTagLegacy(String rank) {
        String st = stylize(rank == null ? "Viajante" : rank, font);
        return switch (rank == null ? "" : rank.toLowerCase(Locale.ROOT)) {
            case "viajante" -> "§7◇ " + st;
            case "iniciado" -> "§d◈ " + st;
            case "escarlate" -> "§6✦ " + gradientLegacy(st, "eclipse");
            case "arcano" -> "§5❖ " + gradientLegacy(st, "amethyst");
            case "soberano" -> "§6♛ " + st;
            case "imortal" -> "§c⚔ " + gradientLegacy(st, "gold");
            case "coroa real" -> "§6♛ " + gradientLegacy(st, "obsidian");
            default -> gradientLegacy(st, theme);
        };
    }

    String stylize(String text, String fontName) { return visuals.font(text); }

    String stylizeLegacy(String input) {
        if (input == null || input.isEmpty()) return "";
        VisualEngine.Palette palette = visuals.palette();
        StringBuilder out = new StringBuilder(input.length() + 24);
        for (int i = 0; i < input.length();) {
            int cp = input.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 167 && i < input.length()) {
                char code = Character.toLowerCase(input.charAt(i++));
                String mapped = switch (code) {
                    case '5', '4' -> palette.primary();
                    case 'd', 'c' -> palette.accent();
                    case '6', 'e' -> palette.highlight();
                    case '7', '8' -> palette.muted();
                    case 'f' -> palette.text();
                    default -> "§" + code;
                };
                out.append(mapped);
                continue;
            }
            out.append(stylize(new String(Character.toChars(cp)), font));
        }
        return out.toString();
    }

    String gradientLegacy(String text, String themeName) { return visuals.gradient(text); }

    String themeFrameColor() { return visuals.palette().primary(); }

    String eventBanner() {
        if (eventNameIsEmpty()) return null;
        String phase = eventPhase == null ? "ATIVO" : eventPhase;
        String multiplier = eventMultiplier > 1 ? " • " + eventMultiplier + "x XP/RUBIS" : "";
        return "§c❖ " + eventName + " §8• " + phase + " §8• " + eventSeconds / 60 + ":" + String.format(Locale.ROOT, "%02d", eventSeconds % 60) + multiplier;
    }

    long authSeconds(Player p) {
        Long started = loginStarted.get(p.getUniqueId());
        if (started == null) return 90;
        return Math.max(0, (AUTH_TIMEOUT_MS - (System.currentTimeMillis() - started) + 999) / 1000);
    }

    Guild guildOf(UUID player) {
        String key = memberGuild.get(player);
        return key == null ? null : guilds.get(key);
    }

    private static byte[] randomBytes(int size) {
        byte[] bytes = new byte[size];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    String hashSecret(String secret) throws GeneralSecurityException {
        byte[] salt = randomBytes(16);
        byte[] hash = pbkdf2(secret, salt, PASSWORD_ITERATIONS);
        return "pbkdf2$" + PASSWORD_ITERATIONS + "$" + hex(salt) + "$" + hex(hash);
    }

    String eventPass(String label) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(passSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(label.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        return "SMP-" + hex(digest).substring(0, 8).toUpperCase(Locale.ROOT);
    }

    boolean needsRehash(String stored) {
        if (stored == null) return false;
        String[] parts = stored.split("\\$", -1);
        try { return parts.length != 4 || !parts[0].equals("pbkdf2") || Integer.parseInt(parts[1]) < PASSWORD_ITERATIONS; }
        catch (NumberFormatException ex) { return true; }
    }

    boolean verifySecret(String secret, String stored) {
        try {
            String[] parts = stored.split("\\$", -1);
            if (parts.length != 4 || !parts[0].equals("pbkdf2")) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 1 || iterations > MAX_PASSWORD_ITERATIONS) return false;
            byte[] salt = unhex(parts[2]), expected = unhex(parts[3]);
            return expected.length == 32 && MessageDigest.isEqual(pbkdf2(secret, salt, iterations), expected);
        } catch (RuntimeException | GeneralSecurityException ex) {
            return false;
        }
    }

    private static byte[] pbkdf2(String secret, byte[] salt, int iterations) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(secret.toCharArray(), salt, iterations, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }

    private String currentIpHash(Player p) {
        if (p.getAddress() == null || p.getAddress().getAddress() == null) return null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(ipSalt, "HmacSHA256"));
            return hex(mac.doFinal(p.getAddress().getAddress().getAddress()));
        } catch (GeneralSecurityException ex) {
            getLogger().warning("HMAC de IP indisponível: " + ex.getMessage());
            return null;
        }
    }

    private static boolean constantEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) out.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return out.toString();
    }

    private static byte[] unhex(String input) {
        if (input.length() % 2 != 0) throw new IllegalArgumentException("hex inválido");
        byte[] out = new byte[input.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(input.substring(i * 2, i * 2 + 2), 16);
        return out;
    }

    static Location readLocation(ConfigurationSection section) {
        if (section == null) return null;
        World world = Bukkit.getWorld(section.getString("world", ""));
        if (world == null) return null;
        return new Location(world, section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                (float) section.getDouble("yaw"), (float) section.getDouble("pitch"));
    }

    static void writeLocation(YamlConfiguration config, String root, Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        config.set(root + ".world", loc.getWorld().getName());
        config.set(root + ".x", loc.getX());
        config.set(root + ".y", loc.getY());
        config.set(root + ".z", loc.getZ());
        config.set(root + ".yaw", loc.getYaw());
        config.set(root + ".pitch", loc.getPitch());
    }

    private static final class WorldPerformanceBaseline {
        final int viewDistance, simulationDistance, sendViewDistance;
        final EnumMap<SpawnCategory, Integer> spawnLimits;
        final EnumMap<SpawnCategory, Long> spawnIntervals;
        WorldPerformanceBaseline(int viewDistance, int simulationDistance, int sendViewDistance,
                EnumMap<SpawnCategory, Integer> spawnLimits, EnumMap<SpawnCategory, Long> spawnIntervals) {
            this.viewDistance = viewDistance;
            this.simulationDistance = simulationDistance;
            this.sendViewDistance = sendViewDistance;
            this.spawnLimits = spawnLimits;
            this.spawnIntervals = spawnIntervals;
        }
    }

    private record PlayerDistanceBaseline(int viewDistance, int simulationDistance, int sendViewDistance) {}

    private static final class AntiCheatState {
        Location sample;
        long sampleAt;
        long airborneSince;
        long lastAlertAt;
        int flags;

        AntiCheatState(Location sample, long sampleAt) {
            this.sample = sample;
            this.sampleAt = sampleAt;
        }

        void reset(Location location, long now) {
            sample = location.clone();
            sampleAt = now;
        }
    }

    static final class TpaRequest {
        final UUID from;
        final boolean here;
        final long expiresAt;
        TpaRequest(UUID from, boolean here, long expiresAt) { this.from = from; this.here = here; this.expiresAt = expiresAt; }
    }

    static final class BountyContract {
        long amount;
        UUID hunter;
        BountyContract(long amount, UUID hunter) { this.amount = amount; this.hunter = hunter; }
    }

    static final class GuildInvite {
        final String guildKey;
        final long expiresAt;
        GuildInvite(String guildKey, long expiresAt) { this.guildKey = guildKey; this.expiresAt = expiresAt; }
    }

    static final class Guild {
        final String tag;
        String name;
        String leader;
        final Set<UUID> members = new HashSet<>();
        final Set<UUID> officers = new HashSet<>();
        final Set<String> allies = new HashSet<>();
        final Set<String> rivals = new HashSet<>();
        long bank;
        long points = 10;
        Location base;
        Guild(String tag, String name, String leader) { this.tag = tag; this.name = name; this.leader = leader; }
        boolean canManage(UUID player) { return leader.equalsIgnoreCase(player.toString()) || officers.contains(player); }
    }
}
