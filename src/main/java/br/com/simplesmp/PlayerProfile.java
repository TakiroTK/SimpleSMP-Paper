package br.com.simplesmp;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

final class PlayerProfile {
    long balance = 500;
    String rank = "Viajante";
    String customNick;
    String customTag;
    String skinSource;
    long xp;
    int kills;
    int deaths;
    long blocksMined;
    long cropsPlanted;
    String clan;
    boolean vanished;
    boolean frozen;
    boolean muted;
    boolean afk;
    boolean spy;
    boolean hud = true;
    boolean autoLogin = false;
    String passwordHash;
    String pinHash;
    String recoveryHash;
    String lastIpHash;
    long lastAuth;
    int failedLogins;
    long loginLockedUntil;
    Location lastLocation;
    final ItemStack[] vault = new ItemStack[27];
    final Map<String, Location> homes = new HashMap<>();
    final Map<String, Long> kitCooldowns = new HashMap<>();
}
