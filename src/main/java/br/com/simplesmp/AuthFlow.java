package br.com.simplesmp;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Explicit authentication state machine. Existing persisted profile hashes remain the
 * credential store; this class owns phase selection and the permission boundary.
 */
final class AuthFlow {
    enum Stage { REGISTER, PASSWORD, TWO_FACTOR, AUTHENTICATED }

    private final SimpleSmp plugin;

    AuthFlow(SimpleSmp plugin) { this.plugin = plugin; }

    Stage stage(Player player) {
        UUID id = player.getUniqueId();
        if (plugin.authenticated.contains(id)) return Stage.AUTHENTICATED;
        PlayerProfile profile = plugin.profile(player);
        if ((player.isOp() || player.hasPermission("simplesmp.staff")) && profile.passwordHash != null
                && plugin.passwordVerified.contains(id) && !plugin.verifiedStaff.contains(id)) {
            return Stage.TWO_FACTOR;
        }
        return profile.passwordHash == null ? Stage.REGISTER : Stage.PASSWORD;
    }

    boolean authenticated(Player player) { return stage(player) == Stage.AUTHENTICATED; }

    boolean blocked(Player player) {
        return !plugin.isAuthed(player) || plugin.profile(player).frozen;
    }

    String prompt(Player player) {
        return switch (stage(player)) {
            case REGISTER -> "Use /register <senha> <confirmar>";
            case PASSWORD -> "Use /login <senha>";
            case TWO_FACTOR -> plugin.profile(player).pinHash == null
                    ? "Defina seu PIN: /2fa <novo_pin>" : "Confirme sua equipe: /2fa <pin>";
            case AUTHENTICATED -> "Sessão autenticada";
        };
    }

    void begin(Player player) {
        UUID id = player.getUniqueId();
        plugin.authenticated.remove(id);
        plugin.passwordVerified.remove(id);
        plugin.verifiedStaff.remove(id);
    }

    void clear(Player player) { begin(player); }
}
