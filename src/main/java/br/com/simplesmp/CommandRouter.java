package br.com.simplesmp;

import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

final class CommandRouter implements CommandExecutor, TabCompleter {
    private final SimpleSmp plugin;

    CommandRouter(SimpleSmp plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        plugin.commandCount++;
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (!(sender instanceof Player) && plugin.auditLog != null) {
            String raw = "/" + name + (args.length == 0 ? "" : " " + String.join(" ", args));
            plugin.auditLog.record("COMMAND", sender.getName(), AuditLog.sanitizeCommand(raw));
        }
        try {
            switch (name) {
                case "register" -> register(sender, args);
                case "login" -> login(sender, args);
                case "2fa" -> twofa(sender, args);
                case "changepass" -> changePass(sender, args);
                case "autologin" -> autoLogin(sender, args);
                case "logout" -> logout(sender);
                case "opguard" -> opguard(sender, args);
                case "seclog" -> { staff(sender); sendStyled(sender, plugin.audit.isEmpty() ? "§aSem incidentes." : String.join("\n", plugin.audit)); }
                case "log" -> showLog(sender, args);
                case "opbypass" -> operatorBypass(sender, args);
                case "nightvision" -> nightVision(sender, args);
                case "mc" -> vanilla(sender, args);
                case "say", "me", "teammsg", "op", "deop", "ban-ip", "pardon-ip", "save-all", "reload", "stop", "tick", "transfer", "rotate", "test" -> nativeCommand(sender, name, args);
                case "gm0" -> gamemodeShortcut(sender, "survival", args);
                case "gm1" -> gamemodeShortcut(sender, "creative", args);
                case "gm2" -> gamemodeShortcut(sender, "adventure", args);
                case "gm3" -> gamemodeShortcut(sender, "spectator", args);
                case "gmc" -> gamemodeShortcut(sender, "creative", args);
                case "gms" -> gamemodeShortcut(sender, "survival", args);
                case "gma" -> gamemodeShortcut(sender, "adventure", args);
                case "gmsp" -> gamemodeShortcut(sender, "spectator", args);
                case "give", "effect", "clear", "kill", "time", "weather", "gamerule", "summon", "fill", "clone", "setblock", "locate", "particle", "playsound", "title", "tellraw", "advancement", "attribute", "bossbar", "damage", "item", "loot", "scoreboard", "team", "worldborder", "experience", "forceload", "recipe", "ride", "spreadplayers", "spectate", "spawnpoint", "setworldspawn", "difficulty", "seed", "list", "whitelist", "trigger", "execute", "function", "datapack", "stopsound", "random", "place", "schedule", "return", "debug", "perf", "jfr", "setidletimeout" ->
                        nativeCommand(sender, name, args);
                case "enchant" -> enchant(sender, args);
                case "skin" -> { if (sender instanceof Player) authed(sender); plugin.skinManager.command(sender, args); }
                case "totemlimit", "totemlimiter", "totems", "tl", "macelimit", "macectrl", "mobclean", "groundclean", "entityclean" ->
                        plugin.serverSystems.execute(sender, switch (name) {
                            case "totemlimiter", "totems", "tl" -> "totemlimit";
                            case "macectrl" -> "macelimit";
                            default -> name;
                        }, args);
                case "anticheat" -> { verifiedStaff(sender); plugin.xrayGuard.report(sender, args); sendStyled(sender, "§7Movimento: SPEED + FLY • X-ray: Paper Anti-Xray + análise conservadora. Sem punição automática."); }
                case "passe" -> pass(sender, args);
                case "menu" -> plugin.openHub(authed(sender));
                case "admin" -> { verifiedStaff(sender); plugin.openAdmin(player(sender)); }
                case "kit" -> kit(sender, args);
                case "evento" -> event(sender, args);
                case "clan" -> clan(sender, args);
                case "c" -> clanChat(sender, args);
                case "simplesmp" -> info(sender);
                case "ajuda" -> help(sender);
                case "staffajuda" -> staffHelp(sender);
                case "ec" -> { Player p = authed(sender); plugin.openVault(p, p.getUniqueId()); }
                case "spawn" -> { Player p = authed(sender); plugin.teleport(p, plugin.spawn); }
                case "setspawn" -> { verifiedStaff(sender); plugin.spawn = player(sender).getLocation().clone(); plugin.saveData(); sendStyled(sender, plugin.prefix() + "Spawn salvo."); }
                case "sethome" -> setHome(sender, args);
                case "home" -> home(sender, args);
                case "delhome" -> delHome(sender, args);
                case "homes" -> { Player p = authed(sender); sendStyled(sender, "§6Homes: " + String.join(", ", plugin.profile(p).homes.keySet())); }
                case "setwarp" -> { verifiedStaff(sender); need(args, 1, "/setwarp <nome>"); plugin.warps.put(safeKey(args[0], "warp"), player(sender).getLocation().clone()); plugin.saveData(); sendStyled(sender, "§aWarp salva."); }
                case "warp" -> { authed(sender); need(args, 1, "/warp <nome>"); Location destination = plugin.warps.get(safeKey(args[0], "warp")); if (destination == null) throw new UserError("Warp não encontrada."); plugin.teleport(player(sender), destination); }
                case "delwarp" -> { verifiedStaff(sender); need(args, 1, "/delwarp <nome>"); if (plugin.warps.remove(safeKey(args[0], "warp")) == null) throw new UserError("Warp não encontrada."); plugin.saveData(); sendStyled(sender, "§aWarp removida."); }
                case "warps" -> { authed(sender); sendStyled(sender, "§6Warps: " + String.join(", ", plugin.warps.keySet())); }
                case "tpa" -> tpa(sender, args, false);
                case "tpahere" -> tpa(sender, args, true);
                case "tpaccept" -> tpAccept(sender);
                case "tpdeny" -> { Player p = authed(sender); if (plugin.tpaRequests.remove(p.getUniqueId()) == null) throw new UserError("Sem pedidos pendentes."); sendStyled(p, "§cTPA recusado."); }
                case "back" -> { Player p = authed(sender); Location loc = plugin.lastLocations.remove(p.getUniqueId()); if (loc == null) loc = plugin.profile(p).lastLocation; if (loc == null) throw new UserError("Sem ponto anterior."); plugin.teleport(p, loc); }
                case "msg" -> message(sender, args);
                case "reply" -> reply(sender, args);
                case "afk" -> toggleAfk(sender, args);
                case "bounty" -> plugin.openBountyMenu(authed(sender));
                case "ping" -> ping(sender, args);
                case "resources" -> { verifiedStaff(sender); sendStyled(sender, "§6[SimpleSMP Recursos] §f" + plugin.resourceStatus()); }
                case "coords" -> coords(sender);
                case "stats" -> stats(sender, args);
                case "report" -> report(sender, args);
                case "bal" -> balance(sender, args);
                case "pay" -> pay(sender, args);
                case "baltop" -> balanceTop(sender);
                case "eco" -> eco(sender, args);
                case "shop" -> { plugin.openShop(player(authed(sender)), false); }
                case "sell" -> sellHand(sender);
                case "sellall" -> sellAll(sender);
                case "rank" -> rank(sender);
                case "rankup" -> rankUp(player(authed(sender)));
                case "setrank" -> setRank(sender, args);
                case "itemban" -> itemBan(sender, args);
                case "itemlimit" -> itemLimit(sender, args);
                case "nick" -> nick(sender, args);
                case "tag" -> tag(sender, args);
                case "theme" -> theme(sender, args);
                case "themes" -> { verifiedStaff(sender); plugin.openThemes(player(sender)); }
                case "font" -> setFont(sender, args);
                case "logo" -> { verifiedStaff(sender); need(args, 1, "/logo <simple|eclipse|arcane>"); plugin.logo = args[0].toLowerCase(Locale.ROOT); plugin.saveData(); sendStyled(sender, "§aLogo alterada."); }
                case "hud" -> { Player p = authed(sender); plugin.profile(p).hud = !plugin.profile(p).hud; sendStyled(sender, "§aHUD " + (plugin.profile(p).hud ? "ON" : "OFF")); }
                case "tps" -> sendStyled(sender, "§6TPS: §f" + String.format(Locale.ROOT, "%.1f", Bukkit.getTPS()[0]) + " §8• §6Online: §f" + Bukkit.getOnlinePlayers().size());
                case "gm" -> gamemode(sender, args);
                case "vanish" -> vanish(sender);
                case "invsee" -> invsee(sender, args);
                case "endersee" -> endersee(sender, args);
                case "tp" -> teleportCommand(sender, args);
                case "tphere" -> teleportHere(sender, args);
                case "tpall" -> { verifiedStaff(sender); for (Player p : Bukkit.getOnlinePlayers()) if (p != sender && plugin.isAuthed(p)) plugin.teleport(p, player(sender).getLocation()); }
                case "heal" -> heal(sender, args);
                case "feed" -> feed(sender, args);
                case "freeze" -> freeze(sender, args, true);
                case "unfreeze" -> freeze(sender, args, false);
                case "kick" -> punishment(sender, args, false);
                case "ban" -> punishment(sender, args, true);
                case "unban" -> unban(sender, args);
                case "mute" -> mute(sender, args, true);
                case "unmute" -> mute(sender, args, false);
                case "sc" -> staffChat(sender, args);
                case "spy" -> spy(sender);
                case "bc" -> broadcast(sender, args);
                case "clearlag" -> { verifiedStaff(sender); clearLag(); sendStyled(sender, "§aClearLag executado."); }
                case "lockchat" -> { verifiedStaff(sender); plugin.chatLocked = !plugin.chatLocked; plugin.saveData(); sendStyled(sender, "§6Chat " + (plugin.chatLocked ? "TRAVADO" : "ABERTO")); }
                case "clearchat" -> { verifiedStaff(sender); for (Player p : Bukkit.getOnlinePlayers()) for (int i = 0; i < 100; i++) sendStyled(p, ""); plugin.broadcastStyled(plugin.prefix() + "§eChat limpo pela equipe."); }
                case "slowchat" -> { verifiedStaff(sender); need(args, 1, "/slowchat <segundos>"); plugin.slowChat = Math.max(0, Integer.parseInt(args[0])); plugin.saveData(); sendStyled(sender, "§aSlowChat: " + plugin.slowChat + "s."); }
                case "maintenance" -> { verifiedStaff(sender); plugin.maintenance = !plugin.maintenance; plugin.saveData(); sendStyled(sender, "§6Manutenção " + (plugin.maintenance ? "ATIVA" : "OFF")); }
                case "salvar" -> { verifiedStaff(sender); plugin.saveData(); sendStyled(sender, "§aBanco salvo em disco."); }
                case "som" -> { verifiedStaff(sender); plugin.sounds = !plugin.sounds; plugin.saveData(); sendStyled(sender, "§aSons " + (plugin.sounds ? "ON" : "OFF")); }
                case "day" -> setWorldTime(sender, 1000L);
                case "noon" -> setWorldTime(sender, 6000L);
                case "sunset" -> setWorldTime(sender, 12000L);
                case "night" -> setWorldTime(sender, 13000L);
                case "midnight" -> setWorldTime(sender, 18000L);
                case "sun" -> setWeather(sender, false, false);
                case "rain" -> setWeather(sender, true, false);
                case "thunder" -> setWeather(sender, true, true);
                case "fly" -> flight(sender, args);
                case "speed" -> speed(sender, args);
                case "ptime" -> playerTime(sender, args);
                case "workbench" -> { Player p = authed(sender); p.openWorkbench(null, true); }
                case "anvil" -> { Player p = authed(sender); p.openAnvil(null, true); }
                case "grindstone" -> { Player p = authed(sender); p.openGrindstone(null, true); }
                case "stonecutter" -> { Player p = authed(sender); p.openStonecutter(null, true); }
                case "cartography" -> { Player p = authed(sender); p.openCartographyTable(null, true); }
                case "loom" -> { Player p = authed(sender); p.openLoom(null, true); }
                case "smithing" -> { Player p = authed(sender); p.openSmithingTable(null, true); }
                case "hat" -> hat(sender);
                case "near" -> near(sender, args);
                case "whois" -> whois(sender, args);
                case "ext" -> extinguish(sender, args);
                case "feedall" -> feedAll(sender);
                case "healall" -> healAll(sender);
                case "repair" -> repair(sender, args);
                case "ptime-reset" -> { Player p = authed(sender); p.resetPlayerTime(); sendStyled(p, "§aHorário visual sincronizado com o servidor."); }
                default -> sendStyled(sender, "§cComando ainda não implementado.");
            }
        } catch (UserError ex) {
            sendStyled(sender, "§c" + ex.getMessage());
        } catch (NumberFormatException ex) {
            sendStyled(sender, "§cValor inválido.");
        } catch (GeneralSecurityException ex) {
            plugin.getLogger().severe("Erro de criptografia: " + ex.getMessage());
            sendStyled(sender, "§cFalha segura ao processar sua conta.");
        } catch (IllegalArgumentException ex) {
            sendStyled(sender, "§cArgumento inválido: " + ex.getMessage());
        } catch (Exception ex) {
            plugin.getLogger().warning("Falha em /" + command.getName() + ": " + ex.getMessage());
            sendStyled(sender, "§cNão foi possível concluir o comando.");
        }
        return true;
    }

    /** Executes commands from the active Minecraft version without copying vanilla command logic. */
    private void nativeCommand(CommandSender sender, String root, String[] args) {
        if (sender instanceof Player) authed(sender);
        String command = root.toLowerCase(Locale.ROOT);
        if (command.startsWith("minecraft:")) command = command.substring("minecraft:".length());
        if (!command.matches("[a-z0-9_-]{1,64}")) throw new UserError("Nome de comando inválido.");
        String line = "minecraft:" + command + (args.length == 0 ? "" : " " + String.join(" ", args));
        boolean dispatched = Bukkit.getCommandMap().dispatch(sender, line);
        if (!dispatched) throw new UserError("Comando nativo não disponível nesta versão: " + command);
    }

    private void vanilla(CommandSender sender, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendStyled(sender, "§4§lSIMPLESMP §8» §cPONTE DE COMANDOS NATIVOS");
            sendStyled(sender, "§c/mc <comando> [argumentos] §8— §fExecuta comandos vanilla disponíveis nesta versão.");
            sendStyled(sender, "§c/mc list [página] §8— §fLista todos os comandos vanilla disponíveis, em páginas.");
            sendStyled(sender, "§7Exemplos: /mc give @s diamond 64 • /mc effect give @s speed 999999 2");
            sendStyled(sender, "§7Atalhos: /gms, /gmc, /gma, /gmsp, /gm0–/gm3, /i, /eff, /gr, /xp.");
            sendStyled(sender, "§7A ponte mantém seletores, sintaxe, sugestões e permissões originais do Minecraft/Paper.");
            return;
        }
        if (args[0].equalsIgnoreCase("list")) {
            List<String> roots = Bukkit.getCommandMap().getKnownCommands().keySet().stream()
                    .filter(key -> key.startsWith("minecraft:"))
                    .map(key -> key.substring("minecraft:".length()))
                    .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
            int pageSize = 18;
            int pages = Math.max(1, (roots.size() + pageSize - 1) / pageSize);
            int page = 1;
            if (args.length > 1) {
                try { page = Integer.parseInt(args[1]); }
                catch (NumberFormatException ex) { throw new UserError("Página inválida. Use /mc list 1-" + pages + "."); }
            }
            if (page < 1 || page > pages) throw new UserError("Página inválida. Use /mc list 1-" + pages + ".");
            int from = (page - 1) * pageSize;
            int to = Math.min(roots.size(), from + pageSize);
            sendStyled(sender, "§6Comandos Minecraft (" + roots.size() + ") §8• §fPágina " + page + "/" + pages);
            for (int i = from; i < to; i += 3)
                sendStyled(sender, "§7/" + String.join(" §8• §f/", roots.subList(i, Math.min(to, i + 3))));
            sendStyled(sender, "§7Use /mc <comando> [argumentos] para executar qualquer comando nativo listado.");
            return;
        }
        String root = args[0];
        if (root.contains(":") && !root.toLowerCase(Locale.ROOT).startsWith("minecraft:"))
            throw new UserError("A ponte /mc aceita apenas comandos do namespace minecraft:.");
        nativeCommand(sender, root, Arrays.copyOfRange(args, 1, args.length));
    }

    private List<String> nativeTabComplete(CommandSender sender, String root, String[] args) {
        if (sender instanceof Player player && !plugin.isAuthed(player)) return List.of();
        String normalized = root.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("minecraft:")) normalized = normalized.substring("minecraft:".length());
        if (!normalized.matches("[a-z0-9_-]{1,64}")) return List.of();

        // Ask the exact Brigadier dispatcher used by the running Minecraft server.
        // This preserves argument-aware suggestions for every vanilla command and
        // every registry-backed argument (items, blocks, entities, effects, etc.).
        String line = normalized + (args.length == 0 ? " " : " " + String.join(" ", args));
        List<String> brigadier = brigadierSuggestions(sender, line);
        if (brigadier != null) return brigadier;

        // Compatibility fallback for environments where Paper's internal dispatcher
        // cannot be reached reflectively. Keep the give stages argument-aware.
        if (normalized.equals("give")) {
            if (args.length <= 1) {
                ArrayList<String> targets = new ArrayList<>(List.of("@s", "@p", "@a", "@r", "@e"));
                targets.addAll(onlinePlayerNames(sender));
                return targets;
            }
            if (args.length == 2) return itemMaterialNames();
            if (args.length == 3) return List.of("1", "16", "32", "64");
            return List.of();
        }

        org.bukkit.command.Command nativeCommand = Bukkit.getCommandMap().getCommand("minecraft:" + normalized);
        if (nativeCommand == null || !nativeCommand.testPermissionSilent(sender)) return List.of();
        try {
            List<String> values = nativeCommand.tabComplete(sender, normalized, args);
            return values == null ? List.of() : values.stream().filter(java.util.Objects::nonNull).distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER).toList();
        } catch (IllegalArgumentException | UnsupportedOperationException ignored) {
            return List.of();
        }
    }

    /**
     * Uses the live server's Mojang Brigadier dispatcher through reflection so the
     * plugin can compile against paper-api without linking CraftBukkit/NMS classes.
     * Returns null only when the internal API is unavailable; an empty list is a
     * valid Brigadier result and must not fall back to generic player-name guesses.
     */
    private List<String> brigadierSuggestions(CommandSender sender, String commandLine) {
        try {
            Object minecraftServer = invokeNoArgs(Bukkit.getServer(), "getServer");
            if (minecraftServer == null) return null;

            Object sourceStack;
            if (sender instanceof Player player) {
                Object handle = invokeNoArgs(player, "getHandle");
                sourceStack = handle == null ? null : invokeNoArgs(handle, "createCommandSourceStack");
            } else {
                sourceStack = invokeNoArgs(minecraftServer, "createCommandSourceStack");
            }
            if (sourceStack == null) return null;

            ClassLoader loader = minecraftServer.getClass().getClassLoader();
            Class<?> readerClass = Class.forName("com.mojang.brigadier.StringReader", true, loader);
            Object reader = readerClass.getConstructor(String.class).newInstance(commandLine);
            Object commands = invokeNoArgs(minecraftServer, "getCommands");
            Object dispatcher = commands == null ? null : invokeNoArgs(commands, "getDispatcher");
            if (dispatcher == null) return null;

            Object parse = null;
            for (java.lang.reflect.Method method : dispatcher.getClass().getMethods()) {
                if (!method.getName().equals("parse") || method.getParameterCount() != 2) continue;
                if (!method.getParameterTypes()[0].isAssignableFrom(readerClass)
                        || !method.getParameterTypes()[1].isInstance(sourceStack)) continue;
                parse = method.invoke(dispatcher, reader, sourceStack);
                break;
            }
            if (parse == null) return null;

            Object futureObject = null;
            for (java.lang.reflect.Method method : dispatcher.getClass().getMethods()) {
                if (!method.getName().equals("getCompletionSuggestions") || method.getParameterCount() != 2) continue;
                if (!method.getParameterTypes()[0].isInstance(parse)
                        || method.getParameterTypes()[1] != int.class) continue;
                futureObject = method.invoke(dispatcher, parse, commandLine.length());
                break;
            }
            if (!(futureObject instanceof java.util.concurrent.CompletableFuture<?> future)) return null;
            Object suggestions = future.get(150, java.util.concurrent.TimeUnit.MILLISECONDS);
            Object listObject = suggestions.getClass().getMethod("getList").invoke(suggestions);
            if (!(listObject instanceof Iterable<?> list)) return List.of();

            ArrayList<String> values = new ArrayList<>();
            for (Object suggestion : list) {
                Object value = suggestion.getClass().getMethod("getText").invoke(suggestion);
                if (value instanceof String text && !text.isBlank()) values.add(text);
            }
            return values.stream().distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        } catch (ReflectiveOperationException | java.util.concurrent.TimeoutException
                | java.util.concurrent.ExecutionException | InterruptedException | RuntimeException ignored) {
            if (ignored instanceof InterruptedException) Thread.currentThread().interrupt();
            return null;
        }
    }

    private Object invokeNoArgs(Object target, String methodName) throws ReflectiveOperationException {
        if (target == null) return null;
        for (java.lang.reflect.Method method : target.getClass().getMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == 0) {
                return method.invoke(target);
            }
        }
        return null;
    }

    private List<String> nativeRoots(String prefix, CommandSender sender) {
        if (sender instanceof Player player && !plugin.isAuthed(player)) return List.of();
        String filter = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return Bukkit.getCommandMap().getKnownCommands().entrySet().stream()
                .filter(entry -> entry.getKey().startsWith("minecraft:"))
                .filter(entry -> entry.getValue() != null && entry.getValue().testPermissionSilent(sender))
                .map(entry -> entry.getKey().substring("minecraft:".length()))
                .filter(key -> key.startsWith(filter))
                .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }


    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        String[] current = args == null ? new String[]{""} : args;
        if (!command.testPermissionSilent(sender)) return List.of();
        if (sender instanceof Player player && !plugin.isAuthed(player)
                && !Set.of("register", "login", "2fa").contains(name)) return List.of();

        List<String> values;
        if (name.equals("give")) {
            values = giveTabComplete(sender, current);
        } else if (name.equals("mc")) {
            values = current.length <= 1
                    ? nativeRoots(current.length == 0 ? "" : current[0], sender)
                    : nativeTabComplete(sender, current[0], Arrays.copyOfRange(current, 1, current.length));
        } else if (Set.of("gm", "gamemode").contains(name)) {
            values = current.length <= 1
                    ? List.of("survival", "creative", "adventure", "spectator", "s", "c", "a", "sp")
                    : onlinePlayerNames(sender);
        } else if (Set.of("gms", "gmc", "gma", "gmsp", "gm0", "gm1", "gm2", "gm3").contains(name)) {
            String mode = switch (name) {
                case "gmc", "gm1" -> "creative";
                case "gma", "gm2" -> "adventure";
                case "gmsp", "gm3" -> "spectator";
                default -> "survival";
            };
            String[] delegated = new String[current.length + 1];
            delegated[0] = mode;
            System.arraycopy(current, 0, delegated, 1, current.length);
            values = nativeTabComplete(sender, "gamemode", delegated);
        } else if (Bukkit.getCommandMap().getCommand("minecraft:" + name) != null) {
            values = nativeTabComplete(sender, name, current);
        } else {
            values = customTabComplete(sender, name, current);
        }
        String prefix = current.length == 0 ? "" : current[current.length - 1];
        if (name.equals("give") && current.length == 1 && isGiveTarget(current[0], sender)) prefix = "";
        return filterCompletions(values, prefix);
    }

    private List<String> giveTabComplete(CommandSender sender, String[] args) {
        if (sender instanceof Player player && !plugin.isAuthed(player)) return List.of();
        if (args.length == 0 || (args.length == 1 && !isGiveTarget(args[0], sender))) {
            String prefix = args.length == 0 ? "" : args[0];
            ArrayList<String> targets = new ArrayList<>(List.of("@s", "@p", "@a", "@r", "@e"));
            targets.addAll(onlinePlayerNames(sender));
            return filterCompletions(targets, prefix);
        }
        if (args.length == 1 || args.length == 2) {
            String prefix = args.length == 1 ? "" : args[1];
            boolean namespaced = prefix.toLowerCase(Locale.ROOT).startsWith("minecraft:");
            return Arrays.stream(Material.values())
                    .filter(Material::isItem)
                    .filter(material -> !material.isAir())
                    .map(material -> namespaced ? material.getKey().toString() : material.getKey().getKey())
                    .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT)))
                    .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        }
        if (args.length == 3) return List.of("1", "16", "32", "64");
        return List.of();
    }

    private boolean isGiveTarget(String value, CommandSender sender) {
        if (value == null || value.isBlank()) return false;
        if (Set.of("@s", "@p", "@a", "@r", "@e").contains(value.toLowerCase(Locale.ROOT))) return true;
        return Bukkit.getOnlinePlayers().stream().anyMatch(player ->
                (!(sender instanceof Player viewer) || viewer.canSee(player))
                        && player.getName().equalsIgnoreCase(value));
    }

    private List<String> customTabComplete(CommandSender sender, String name, String[] args) {
        int n = args.length;
        String sub = n == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        List<String> players = onlinePlayerNames(sender);
        List<String> onOff = List.of("on", "off");
        List<String> ranks = List.of("Viajante", "Iniciado", "Escarlate", "Arcano", "Soberano", "Imortal", "Coroa Real");
        return switch (name) {
            case "autologin" -> n == 1 ? List.of("on", "off", "status") : List.of();
            case "opguard" -> n == 1 ? List.of("add", "remove", "list", "status")
                    : n == 2 && Set.of("add", "remove").contains(sub) ? players : List.of();
            case "opbypass" -> n == 1 ? List.of("on", "off", "status") : List.of();
            case "nightvision" -> n == 1 ? List.of("on", "off", "toggle", "status") : n == 2 ? players : List.of();
            case "enchant" -> n == 1 ? List.of("sharpness", "protection", "unbreaking", "efficiency", "fortune",
                    "silk_touch", "fire_aspect", "looting", "mending", "power", "punch", "flame", "infinity",
                    "feather_falling", "thorns", "sweeping_edge", "swift_sneak", "wind_burst", "density", "breach")
                    : n == 2 ? List.of("1", "2", "3", "4", "5", "10", "255", "32767")
                    : n == 3 ? players : List.of();
            case "skin" -> n == 1 ? List.of("set", "reset", "update", "info", "help")
                    : n == 2 && Set.of("reset", "update", "info").contains(sub) ? players
                    : n == 3 && sub.equals("set") ? players : List.of();
            case "evento" -> n == 1 ? List.of("status", "entrar", "join", "setlocal", "iniciar", "start",
                    "parar", "stop", "avancar", "fase", "premio")
                    : n == 2 && Set.of("start", "iniciar").contains(sub)
                    ? List.of("eclipse", "lua", "bloodmoon", "guerra", "mineracao", "colheita", "torneio", "war", "mine", "farm", "arena")
                    : n == 2 && sub.equals("premio") ? players : List.of();
            case "clan" -> n == 1 ? List.of("criar", "convidar", "aceitar", "entrar", "sair", "desfazer",
                    "expulsar", "promover", "setbase", "base", "top", "listar", "banco", "aliado", "guerra")
                    : n == 2 && Set.of("convidar", "expulsar", "promover").contains(sub) ? players
                    : n == 2 && Set.of("aceitar", "entrar", "aliado", "guerra").contains(sub)
                    ? plugin.guilds.values().stream().map(g -> g.tag).distinct().toList()
                    : n == 2 && sub.equals("banco") ? List.of("dep", "sacar")
                    : n == 3 && sub.equals("banco") ? List.of("100", "500", "1000", "5000", "10000") : List.of();
            case "kit" -> n == 1 ? List.of("inicial", "starter", "combate", "pvp", "minerador", "fazendeiro") : List.of();
            case "totemlimit", "totems", "tl" -> n == 1
                    ? List.of("help", "status", "toggle", "on", "off", "set", "res", "reset", "mode",
                            "creative", "fx", "interval", "check", "player", "clear", "bypass")
                    : n == 2 && Set.of("creative", "fx").contains(sub) ? onOff
                    : n == 2 && sub.equals("bypass") ? List.of("on", "off", "status")
                    : n == 2 && Set.of("check", "clear", "player").contains(sub) ? players
                    : n == 2 && sub.equals("mode") ? List.of("remove", "drop")
                    : n == 2 && Set.of("set", "interval").contains(sub) ? List.of("0", "1", "5", "10", "20", "40", "100")
                    : n == 3 && sub.equals("player") ? List.of("0", "1", "2", "3", "5", "10", "64") : List.of();
            case "macelimit" -> n == 1 ? List.of("on", "off", "status", "set")
                    : n == 2 && sub.equals("set") ? List.of("0", "1", "2", "3", "5", "10", "50", "200") : List.of();
            case "itemban" -> n == 1 ? List.of("add", "remove", "list", "help")
                    : n == 2 && Set.of("add", "remove").contains(sub) ? itemMaterialNames() : List.of();
            case "itemlimit" -> n == 1 ? List.of("totem", "mace")
                    : n == 2 ? List.of("0", "1", "2", "3", "5", "10", "16", "32", "64") : List.of();
            case "eco" -> n == 1 ? List.of("give", "take", "set")
                    : n == 2 ? players : n == 3 ? List.of("100", "500", "1000", "5000", "10000") : List.of();
            case "setrank" -> n == 1 ? players : n == 2 ? ranks : List.of();
            case "theme" -> n == 1 ? combined(List.of("auto", "obsidian", "scarlet", "gold", "amethyst",
                    "ash", "royal", "eclipse", "ocean", "forest", "rose", "midnight", "ice", "custom"),
                    plugin.configCache == null ? List.of() : new ArrayList<>(plugin.configCache.customThemes.keySet())) : List.of();
            case "themes" -> combined(List.of("obsidian", "scarlet", "gold", "amethyst", "ash", "auto"),
                    plugin.configCache == null ? List.of() : new ArrayList<>(plugin.configCache.customThemes.keySet()));
            case "font" -> n == 1 ? List.of("auto", "smallcaps", "serif", "runic", "clean", "bold", "italic", "double", "mono") : List.of();
            case "logo" -> n == 1 ? List.of("simple", "eclipse", "arcane") : List.of();
            case "nick", "tag" -> n == 1 ? List.of("off") : List.of();
            case "sethome" -> n == 1 ? List.of("principal", "base", "farm", "mina") : List.of();
            case "home", "delhome" -> n == 1 && sender instanceof Player p
                    ? new ArrayList<>(plugin.profile(p).homes.keySet()) : List.of();
            case "warp", "delwarp" -> n == 1 ? new ArrayList<>(plugin.warps.keySet()) : List.of();
            case "tp", "tphere", "tpa", "tpahere", "msg", "report", "whois", "stats",
                    "bal", "invsee", "endersee", "heal", "feed", "freeze", "unfreeze", "kick",
                    "ban", "unban", "mute", "unmute", "ext", "fly" -> n == 1 ? players : List.of();
            case "pay" -> n == 1 ? players
                    : n == 2 ? List.of("10", "50", "100", "250", "500", "1000", "5000", "10000") : List.of();
            case "afk" -> n == 1 ? List.of("on", "off", "toggle", "status") : List.of();
            case "anticheat" -> n == 1 ? List.of("status", "xray")
                    : n == 2 && sub.equals("xray") ? players : List.of();
            case "log" -> n == 1 ? List.of("security", "command", "chat", "transaction", "report", "economy", "login", "admin")
                    : n == 2 ? List.of("1", "2", "3", "4", "5", "10", "20") : List.of();
            case "slowchat" -> n == 1 ? List.of("0", "1", "2", "3", "5", "10", "15", "30", "60") : List.of();
            case "speed" -> n == 1 ? List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10")
                    : n == 2 ? players : List.of();
            case "ptime" -> n == 1 ? List.of("day", "night", "reset") : List.of();
            case "near" -> n == 1 ? List.of("10", "25", "50", "100", "250", "500") : List.of();
            default -> contextualFallback(sender, name, args, players);
        };
    }

    private List<String> onlinePlayerNames(CommandSender sender) {
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> !(sender instanceof Player viewer) || viewer.canSee(p))
                .map(Player::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private List<String> itemMaterialNames() {
        return Arrays.stream(Material.values()).filter(Material::isItem).filter(m -> !m.isAir())
                .map(material -> material.getKey().toString()).toList();
    }

    private List<String> combined(List<String> first, List<String> second) {
        ArrayList<String> values = new ArrayList<>(first);
        values.addAll(second);
        return values;
    }

    private List<String> filterCompletions(List<String> values, String prefix) {
        if (values == null || values.isEmpty()) return List.of();
        String normalized = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return values.stream().filter(java.util.Objects::nonNull)
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(normalized))
                .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private List<String> contextualFallback(CommandSender sender, String name, String[] args, List<String> players) {
        if (args.length == 0) return List.of();
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (Set.of("msg", "tell", "w", "reply", "r", "tpa", "tpahere", "tpaccept",
                "tpdeny", "tp", "tphere", "heal", "feed", "freeze", "unfreeze", "kick",
                "ban", "unban", "mute", "unmute", "invsee", "endersee", "whois", "stats",
                "nightvision").contains(name) && args.length == 1) return players;
        return switch (name) {
            case "register" -> args.length == 1 ? List.of() : List.of();
            case "autologin" -> args.length == 1 ? List.of("on", "off", "status") : List.of();
            case "rankup", "rank", "bounty", "menu", "shop", "sell", "sellall", "bal",
                    "baltop", "spawn", "homes", "warps", "back", "coords", "ping", "hud" -> List.of();
            case "nick", "tag" -> args.length == 1 ? List.of("off") : List.of();
            case "sethome" -> args.length == 1 ? List.of("principal", "base", "farm", "mina") : List.of();
            case "eco" -> args.length == 1 ? List.of("give", "take", "set")
                    : args.length == 2 ? players : List.of("100", "500", "1000", "5000", "10000");
            case "setrank" -> args.length == 1 ? players
                    : List.of("Viajante", "Iniciado", "Escarlate", "Arcano", "Soberano", "Imortal", "Coroa Real");
            case "theme", "themes" -> args.length == 1
                    ? List.of("auto", "obsidian", "scarlet", "gold", "amethyst", "ash", "royal", "eclipse") : List.of();
            case "font" -> args.length == 1
                    ? List.of("auto", "smallcaps", "serif", "runic", "clean", "bold", "italic", "double", "mono") : List.of();
            default -> {
                org.bukkit.command.Command nativeCommand = Bukkit.getCommandMap().getCommand("minecraft:" + name);
                if (nativeCommand != null) yield nativeTabComplete(sender, name, args);
                yield List.of();
            }
        };
    }

    private void enchant(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 2, "/enchant <encantamento> <nível> [jogador]");
        Player target = args.length >= 3 ? online(args[2]) : player(sender);
        int level = Integer.parseInt(args[1]);
        int maxLevel = Math.max(1, Math.min(32_767, plugin.getConfig().getInt("commands.enchant.max-level", 32_767)));
        if (level < 1 || level > maxLevel) throw new UserError("O nível precisa ficar entre 1 e " + maxLevel + ".");
        String rawKey = args[0].toLowerCase(Locale.ROOT);
        if (!rawKey.contains(":")) rawKey = "minecraft:" + rawKey;
        NamespacedKey key = NamespacedKey.fromString(rawKey);
        if (key == null) throw new UserError("ID de encantamento inválido.");
        var enchantment = Registry.ENCHANTMENT.get(key);
        if (enchantment == null) throw new UserError("Encantamento não encontrado: " + rawKey);
        ItemStack item = target.getInventory().getItemInMainHand();
        if (item.getType().isAir()) throw new UserError("O jogador precisa estar segurando um item.");
        item.addUnsafeEnchantment(enchantment, level);
        sendStyled(sender, "§6✦ Encantamento aplicado: §f" + key.getKey()
                + " §6nível §f" + level + " §6em §f" + target.getName() + "§6.");
        if (target != sender) sendStyled(target, "§6Sua mão principal recebeu §f" + key.getKey() + " " + level + "§6.");
        if (plugin.auditLog != null) plugin.auditLog.record("SECURITY", sender.getName(),
                "unsafe-enchant=" + key + ";level=" + level + ";target=" + target.getName()
                        + ";item=" + item.getType().name());
    }

    private void operatorBypass(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sendStyled(sender, "§6Bypass de operador: "
                    + (plugin.getConfig().getBoolean("security.operator-bypass.enabled", true) ? "§aATIVADO" : "§cDESATIVADO"));
            sendStyled(sender, "§7Use /opbypass on ou /opbypass off.");
            return;
        }
        boolean enabled = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "on", "ativar", "ligar" -> true;
            case "off", "desativar", "desligar" -> false;
            default -> throw new UserError("Use /opbypass <on|off|status>.");
        };
        plugin.getConfig().set("security.operator-bypass.enabled", enabled);
        plugin.saveConfig();
        for (Player online : Bukkit.getOnlinePlayers()) plugin.enforceItemRules(online);
        if (plugin.serverSystems != null) plugin.serverSystems.refreshAll();
        sendStyled(sender, "§6Bypass global de operador " + (enabled ? "§aATIVADO" : "§cDESATIVADO")
                + "§6. As regras de itens e AntiCheat foram atualizadas.");
        if (plugin.auditLog != null) plugin.auditLog.record("SECURITY", sender.getName(),
                "operator-bypass=" + (enabled ? "on" : "off"));
    }

    private void nightVision(CommandSender sender, String[] args) {
        Player target;
        String action = args.length == 0 ? "toggle" : args[0].toLowerCase(Locale.ROOT);
        if (Set.of("on", "off", "toggle", "ligar", "desligar").contains(action)) {
            if (args.length > 1) {
                verifiedStaff(sender);
                target = online(args[1]);
            } else {
                target = player(sender);
                authed(sender);
            }
        } else {
            verifiedStaff(sender);
            target = online(args[0]);
            action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "toggle";
        }
        boolean enabled = switch (action) {
            case "on", "ligar" -> true;
            case "off", "desligar" -> false;
            case "toggle" -> !target.hasPotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);
            default -> throw new UserError("Use /nightvision <on|off|toggle> [jogador].");
        };
        if (enabled) target.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false, true));
        else target.removePotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);
        sendStyled(sender, "§6Night Vision " + (enabled ? "§aativada" : "§cdesativada") + " §6para " + target.getName() + ".");
        if (target != sender) sendStyled(target, "§6Sua visão noturna foi " + (enabled ? "§aativada" : "§cdesativada") + " pela equipe.");
    }

    private void showLog(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        String category = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "all";
        if (!Set.of("all", "commands", "comandos", "security", "seguranca", "chat").contains(category))
            throw new UserError("Use /log <all|commands|security|chat> [página].");
        int page = 1;
        if (args.length > 1) {
            try { page = Integer.parseInt(args[1]); }
            catch (NumberFormatException ex) { throw new UserError("A página deve ser um número."); }
        }
        if (page < 1) throw new UserError("A página mínima é 1.");
        if (plugin.auditLog == null) {
            sendStyled(sender, "§cSistema de logs indisponível.");
            return;
        }
        for (String line : plugin.auditLog.page(category, page)) sendStyled(sender, line);
    }

    private void register(CommandSender sender, String[] args) throws GeneralSecurityException {
        Player p = player(sender);
        need(args, 2, "/register <senha> <confirmar>");
        if (plugin.profile(p).passwordHash != null) throw new UserError("Conta já registrada. Use /login.");
        validatePassword(p.getName(), args[0]);
        if (!args[0].equals(args[1])) throw new UserError("As senhas não coincidem.");
        PlayerProfile pr = plugin.profile(p);
        pr.passwordHash = plugin.hashSecret(args[0]);
        pr.lastAuth = System.currentTimeMillis();
        pr.lastIpHash = currentIpHash(p);
        if (p.isOp() || p.hasPermission("simplesmp.staff")) {
            plugin.passwordVerified.add(p.getUniqueId());
            sendStyled(sender, plugin.prefix() + "Conta registrada. Defina seu PIN usando /2fa <novo_pin>.");
        } else {
            plugin.unlock(p);
        }
        plugin.saveData();
    }

    private void login(CommandSender sender, String[] args) throws GeneralSecurityException {
        Player p = player(sender);
        if (plugin.isAuthed(p)) throw new UserError("Você já está autenticado. Use /logout para bloquear sua sessão.");
        if ((p.isOp() || p.hasPermission("simplesmp.staff")) && plugin.passwordVerified.contains(p.getUniqueId()) && !plugin.staffVerified(p))
            throw new UserError("Sua senha já foi validada. Conclua o /2fa antes de tentar outro login.");
        need(args, 1, "/login <senha>");
        PlayerProfile pr = plugin.profile(p);
        if (pr.passwordHash == null) throw new UserError("Conta não registrada. Use /register.");
        long now = System.currentTimeMillis();
        if (pr.loginLockedUntil > now) {
            long secondsLeft = (pr.loginLockedUntil - now + 999) / 1000;
            throw new UserError("Conta bloqueada! Aguarde " + secondsLeft + "s.");
        }
        if (!plugin.verifySecret(args[0], pr.passwordHash)) {
            pr.failedLogins++;
            if (pr.failedLogins >= 5) {
                pr.failedLogins = 0;
                pr.loginLockedUntil = now + 60_000L;
                plugin.saveData();
                throw new UserError("5 tentativas erradas! Bloqueado por 60s.");
            }
            plugin.saveData();
            plugin.record(p.getName() + " | Senha incorreta");
            throw new UserError("Senha incorreta (" + pr.failedLogins + "/5).");
        }
        if (plugin.needsRehash(pr.passwordHash)) pr.passwordHash = plugin.hashSecret(args[0]);
        pr.failedLogins = 0;
        pr.loginLockedUntil = 0;
        pr.lastAuth = System.currentTimeMillis();
        pr.lastIpHash = currentIpHash(p);
        plugin.passwordVerified.add(p.getUniqueId());
        if (p.isOp() || p.hasPermission("simplesmp.staff")) {
            sendStyled(sender, plugin.prefix() + (pr.pinHash == null ? "Defina seu PIN com /2fa <novo_pin>." : "Confirme sua equipe com /2fa <pin>."));
            p.sendTitle(plugin.stylizeLegacy("§c§lVERIFICAÇÃO STAFF"), plugin.stylizeLegacy("§6Use /2fa <pin>"), 5, 70, 10);
        } else {
            plugin.unlock(p);
        }
        plugin.saveData();
    }

    private void twofa(CommandSender sender, String[] args) throws GeneralSecurityException {
        Player p = player(sender);
        if (args.length > 0 && args[0].equalsIgnoreCase("trocar")) {
            need(args, 3, "/2fa trocar <antigo> <novo>");
            if (!plugin.staffVerified(p)) throw new UserError("Conclua /login e /2fa antes de trocar o PIN.");
            validatePin(args[2]);
            PlayerProfile changing = plugin.profile(p);
            long changeNow = System.currentTimeMillis();
            if (changing.loginLockedUntil > changeNow) throw new UserError("Autenticação bloqueada. Aguarde " + ((changing.loginLockedUntil - changeNow + 999) / 1000) + "s.");
            if (changing.pinHash == null || !plugin.verifySecret(args[1], changing.pinHash)) {
                changing.failedLogins++;
                plugin.record(p.getName() + " | Falha ao trocar PIN 2FA");
                if (changing.failedLogins >= 5) {
                    changing.failedLogins = 0;
                    changing.loginLockedUntil = changeNow + 300_000L;
                    plugin.authenticated.remove(p.getUniqueId());
                    plugin.passwordVerified.remove(p.getUniqueId());
                    plugin.verifiedStaff.remove(p.getUniqueId());
                    plugin.loginStarted.put(p.getUniqueId(), changeNow);
                    plugin.lockedLocations.put(p.getUniqueId(), p.getLocation().clone());
                    plugin.lock(p);
                    plugin.saveData();
                    throw new UserError("5 PINs incorretos. Sessão bloqueada por 5 minutos; entre novamente após o prazo.");
                }
                plugin.saveData();
                throw new UserError("PIN atual inválido (" + changing.failedLogins + "/5).");
            }
            changing.failedLogins = 0;
            changing.loginLockedUntil = 0L;
            changing.pinHash = plugin.hashSecret(args[2]);
            plugin.saveData();
            sendStyled(sender, "§aPIN 2FA alterado.");
            return;
        }
        if (plugin.staffVerified(p)) throw new UserError("Seu 2FA já foi concluído nesta sessão. Use /2fa trocar <antigo> <novo> para alterar o PIN.");
        need(args, 1, "/2fa <pin>");
        if (!p.isOp() && !p.hasPermission("simplesmp.staff")) throw new UserError("2FA disponível apenas para equipe.");
        PlayerProfile pr = plugin.profile(p);
        long authNow = System.currentTimeMillis();
        if (pr.loginLockedUntil > authNow) throw new UserError("Autenticação temporariamente bloqueada. Aguarde " + ((pr.loginLockedUntil - authNow + 999) / 1000) + "s.");
        if (!plugin.passwordVerified.contains(p.getUniqueId())) throw new UserError("Faça /login <senha> antes de confirmar o 2FA.");
        if (pr.pinHash == null) {
            validatePin(args[0]);
            pr.pinHash = plugin.hashSecret(args[0]);
            byte[] raw = new byte[8];
            new java.security.SecureRandom().nextBytes(raw);
            pr.recoveryHash = plugin.hashSecret(java.util.HexFormat.of().formatHex(raw));
            plugin.verifiedStaff.add(p.getUniqueId());
            plugin.authenticated.add(p.getUniqueId());
            plugin.unlock(p);
            sendStyled(sender, "§6Código de recuperação (anote): §e" + java.util.HexFormat.of().formatHex(raw));
        } else if (plugin.verifySecret(args[0], pr.pinHash)) {
            plugin.verifiedStaff.add(p.getUniqueId());
            plugin.unlock(p);
        } else if (pr.recoveryHash != null && plugin.verifySecret(args[0], pr.recoveryHash)) {
            pr.recoveryHash = null;
            plugin.verifiedStaff.add(p.getUniqueId());
            plugin.unlock(p);
            sendStyled(sender, "§eCódigo de recuperação utilizado e invalidado. Gere um novo em caso de necessidade.");
        } else {
            pr.failedLogins++;
            plugin.record(p.getName() + " | Falha 2FA");
            if (pr.failedLogins >= 5) {
                pr.failedLogins = 0;
                pr.loginLockedUntil = authNow + 300_000L;
                plugin.passwordVerified.remove(p.getUniqueId());
                plugin.saveData();
                throw new UserError("5 falhas de 2FA. Acesso bloqueado por 5 minutos; faça login novamente após o prazo.");
            }
            plugin.saveData();
            throw new UserError("PIN ou código de recuperação inválido (" + pr.failedLogins + "/5).");
        }
        pr.failedLogins = 0;
        pr.loginLockedUntil = 0L;
        plugin.trustedOperators.add(p.getUniqueId());
        plugin.saveData();
    }

    private void changePass(CommandSender sender, String[] args) throws GeneralSecurityException {
        Player p = authed(sender);
        need(args, 2, "/changepass <antiga> <nova>");
        PlayerProfile pr = plugin.profile(p);
        if (!plugin.verifySecret(args[0], pr.passwordHash)) throw new UserError("Senha antiga incorreta.");
        validatePassword(p.getName(), args[1]);
        pr.passwordHash = plugin.hashSecret(args[1]);
        pr.autoLogin = false;
        pr.lastIpHash = null;
        pr.lastAuth = 0L;
        plugin.saveData();
        sendStyled(sender, "§aSenha alterada. O AutoLogin foi revogado por segurança.");
    }

    private void autoLogin(CommandSender sender, String[] args) throws GeneralSecurityException {
        Player p = authed(sender);
        PlayerProfile pr = plugin.profile(p);
        String action = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "on", "ativar", "ligar" -> {
                need(args, 2, "/autologin on <sua_senha>");
                if (!plugin.verifySecret(args[1], pr.passwordHash)) throw new UserError("Senha incorreta. O AutoLogin não foi ativado.");
                if (p.isOp() || p.hasPermission("simplesmp.staff")) throw new UserError("Contas da equipe sempre exigem senha e 2FA.");
                String ip = currentIpHash(p);
                if (ip == null) throw new UserError("Não foi possível validar seu dispositivo/rede.");
                pr.autoLogin = true;
                pr.lastIpHash = ip;
                pr.lastAuth = System.currentTimeMillis();
                plugin.saveData();
                sendStyled(sender, "§aAutoLogin ativado para o mesmo endereço IP por até 12 horas. Use /autologin off para revogar.");
            }
            case "off", "desativar", "desligar" -> {
                pr.autoLogin = false;
                pr.lastIpHash = null;
                pr.lastAuth = 0L;
                plugin.saveData();
                sendStyled(sender, "§eAutoLogin desativado e sessão lembrada revogada.");
            }
            case "status" -> sendStyled(sender, "§6AutoLogin: " + (pr.autoLogin ? "§aATIVO" : "§cDESATIVADO") + " §7(12h, comparação exata do IP; staff sempre exige 2FA).");
            default -> throw new UserError("Use /autologin on <senha>, /autologin off ou /autologin status.");
        }
    }

    private void setFont(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/font <auto|smallcaps|serif|runic|clean|bold|italic|double|mono>");
        String value = args[0].toLowerCase(Locale.ROOT);
        if (value.equals("auto")) {
            plugin.fontMode = "auto";
            plugin.updateAutomaticAppearance();
        } else {
            if (!Set.of("smallcaps", "serif", "runic", "clean", "bold", "italic", "double", "mono").contains(value))
                throw new UserError("Fonte desconhecida. Use smallcaps, serif, runic, clean, bold, italic, double, mono ou auto.");
            plugin.font = value;
            plugin.fontMode = "manual";
        }
        plugin.saveData();
        plugin.refreshAppearance();
        sendStyled(sender, value.equals("auto")
            ? "§aTipografia automática PumpkinMC ativada."
            : "§aFonte Unicode SimpleSMP: §c" + plugin.font + "§a.");
    }

    private void logout(CommandSender sender) {
        Player p = authed(sender);
        plugin.authenticated.remove(p.getUniqueId());
        PlayerProfile profile = plugin.profile(p);
        profile.lastIpHash = null;
        profile.lastAuth = 0L;
        plugin.saveData();
        plugin.passwordVerified.remove(p.getUniqueId());
        plugin.verifiedStaff.remove(p.getUniqueId());
        plugin.loginStarted.put(p.getUniqueId(), System.currentTimeMillis());
        plugin.lockedLocations.put(p.getUniqueId(), p.getLocation().clone());
        plugin.lock(p);
    }

    private void opguard(CommandSender sender, String[] args) {
        staff(sender);
        if (args.length == 0) { sendStyled(sender, "§6Operadores confiáveis: " + plugin.trustedOperators.size()); return; }
        need(args, 2, "/opguard <trust|untrust> <jogador>");
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (args[0].equalsIgnoreCase("trust")) plugin.trustedOperators.add(target.getUniqueId());
        else if (args[0].equalsIgnoreCase("untrust")) plugin.trustedOperators.remove(target.getUniqueId());
        else throw new UserError("Use trust ou untrust.");
        plugin.saveData();
        sendStyled(sender, "§aOpGuard atualizado.");
    }

    private void pass(CommandSender sender, String[] args) throws GeneralSecurityException {
        staff(sender);
        need(args, 1, "/passe <etiqueta>");
        sendStyled(sender, "§6Passe de evento para " + args[0] + ": §e" + plugin.eventPass(args[0]));
    }

    private void event(CommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "status" -> sendStyled(sender, plugin.eventName == null ? "§7Sem evento ativo." : "§6" + plugin.eventName + " • " + plugin.eventPhase + " • " + plugin.eventSeconds + "s");
            case "entrar", "join" -> { Player p = authed(sender); plugin.teleport(p, plugin.eventSpawn != null ? plugin.eventSpawn : plugin.spawn); }
            case "setlocal" -> { verifiedStaff(sender); plugin.eventSpawn = player(sender).getLocation().clone(); plugin.saveData(); sendStyled(sender, "§aLocal de evento definido."); }
            case "iniciar", "start" -> { verifiedStaff(sender); String preset = args.length > 1 ? args[1] : "eclipse"; int duration = args.length > 2 ? Integer.parseInt(args[2]) : 600; plugin.startEvent(preset, duration); }
            case "parar", "stop" -> { verifiedStaff(sender); if (plugin.eventName == null) throw new UserError("Nenhum evento ativo."); plugin.stopEvent(); }
            case "avancar", "fase" -> { verifiedStaff(sender); if (plugin.eventName == null) throw new UserError("Nenhum evento ativo."); plugin.advanceEvent(); }
            case "premio" -> {
                verifiedStaff(sender); need(args, 3, "/evento premio <jogador> <rubis>");
                long amount = Long.parseLong(args[2]); if (amount < 1) throw new UserError("Valor deve ser positivo.");
                Player target = online(args[1]); plugin.profile(target).balance = SimpleSmp.saturatingAdd(plugin.profile(target).balance, amount);
                plugin.saveData(); plugin.broadcastStyled(plugin.prefix() + "§6" + target.getName() + " ganhou $" + amount + " Rubis!");
            }
            default -> { verifiedStaff(sender); int duration = args.length > 2 ? Integer.parseInt(args[2]) : 300; plugin.startEvent(action, duration); }
        }
    }

    private void clan(CommandSender sender, String[] args) {
        Player p = authed(sender);
        if (args.length == 0) {
            SimpleSmp.Guild g = plugin.guildOf(p.getUniqueId());
            sendStyled(sender, "§6/clan criar <TAG> <nome> ($1000) • convidar <nick> • aceitar <TAG> • sair • desfazer • expulsar <nick> • promover <nick> • banco <dep|sacar> <valor> • setbase • base • top");
            if (g != null) sendStyled(sender, "§6[" + g.tag + "] " + g.name + " • " + g.members.size() + " membros • Banco $" + g.bank + " • " + g.points + " pontos");
            return;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "criar" -> createGuild(p, args);
            case "convidar" -> inviteGuild(p, args);
            case "aceitar", "entrar" -> acceptGuild(p, args);
            case "sair" -> leaveGuild(p);
            case "desfazer" -> disbandGuild(p);
            case "expulsar" -> kickGuild(p, args);
            case "promover" -> promoteGuild(p, args);
            case "setbase" -> setGuildBase(p);
            case "base" -> { SimpleSmp.Guild g = requireGuild(p); if (g.base == null) throw new UserError("Clã sem base definida."); plugin.teleport(p, g.base); }
            case "top", "listar" -> guildTop(sender);
            case "banco" -> guildBank(p, args);
            case "aliado", "guerra" -> guildRelation(p, args, sub.equals("aliado"));
            default -> throw new UserError("Subcomando de clã inválido. Use /clan.");
        }
    }

    private void createGuild(Player p, String[] args) {
        need(args, 3, "/clan criar <TAG> <nome>");
        String tag = args[1].toUpperCase(Locale.ROOT), key = tag.toLowerCase(Locale.ROOT);
        String guildName = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        if (tag.length() < 2 || tag.length() > 5 || !tag.matches("[A-Z0-9]+")) throw new UserError("TAG deve ter 2 a 5 letras/números.");
        if (guildName.length() < 3 || guildName.length() > 20) throw new UserError("Nome deve ter de 3 a 20 caracteres.");
        if (plugin.guildOf(p.getUniqueId()) != null) throw new UserError("Você já pertence a um clã.");
        if (plugin.guilds.containsKey(key)) throw new UserError("Essa TAG já está em uso.");
        PlayerProfile pr = plugin.profile(p);
        if (pr.balance < 1000) throw new UserError("Criar clã custa $1000 Rubis.");
        SimpleSmp.Guild g = new SimpleSmp.Guild(tag, guildName, p.getUniqueId().toString());
        g.members.add(p.getUniqueId());
        plugin.guilds.put(key, g);
        plugin.memberGuild.put(p.getUniqueId(), key);
        pr.balance -= 1000;
        pr.clan = tag;
        plugin.saveData();
        plugin.broadcastStyled(plugin.prefix() + p.getName() + " fundou o clã [" + tag + "] " + guildName + "!");
    }

    private void inviteGuild(Player p, String[] args) {
        need(args, 2, "/clan convidar <jogador>");
        SimpleSmp.Guild g = requireGuild(p);
        if (!g.canManage(p.getUniqueId())) throw new UserError("Apenas Líder ou Oficial pode convidar.");
        if (g.members.size() >= 15) throw new UserError("Clã cheio (máx. 15 membros).");
        Player target = online(args[1]);
        if (plugin.guildOf(target.getUniqueId()) != null) throw new UserError("Esse jogador já está em um clã.");
        plugin.guildInvites.put(target.getUniqueId(), new SimpleSmp.GuildInvite(g.tag.toLowerCase(Locale.ROOT), System.currentTimeMillis() + 90_000));
        plugin.sendStyled(target, plugin.prefix() + p.getName() + " convidou você para [" + g.tag + "]. Use /clan aceitar " + g.tag);
        sendStyled(p, "§aConvite enviado para " + target.getName() + ".");
    }

    private void acceptGuild(Player p, String[] args) {
        need(args, 2, "/clan aceitar <TAG>");
        if (plugin.guildOf(p.getUniqueId()) != null) throw new UserError("Você já está em um clã.");
        SimpleSmp.GuildInvite invite = plugin.guildInvites.get(p.getUniqueId());
        if (invite == null || invite.expiresAt < System.currentTimeMillis()) {
            plugin.guildInvites.remove(p.getUniqueId());
            throw new UserError("Sem convite válido.");
        }
        String key = invite.guildKey;
        if (!key.equalsIgnoreCase(args[1])) throw new UserError("Seu convite é de outro clã.");
        plugin.guildInvites.remove(p.getUniqueId());
        SimpleSmp.Guild g = plugin.guilds.get(key);
        if (g == null || g.members.size() >= 15) throw new UserError("Clã não existe ou está cheio.");
        g.members.add(p.getUniqueId());
        plugin.memberGuild.put(p.getUniqueId(), key);
        plugin.profile(p).clan = g.tag;
        plugin.saveData();
        sendStyled(p, "§aVocê entrou no clã [" + g.tag + "].");
    }

    private void leaveGuild(Player p) {
        SimpleSmp.Guild g = requireGuild(p);
        if (g.leader.equalsIgnoreCase(p.getUniqueId().toString()) && g.members.size() > 1) throw new UserError("Líder não pode sair enquanto houver membros; use /clan desfazer.");
        String tag = g.tag;
        removeGuildMember(g, p.getUniqueId());
        if (g.members.isEmpty()) plugin.guilds.remove(tag.toLowerCase(Locale.ROOT));
        plugin.saveData();
        sendStyled(p, "§6Você saiu do clã [" + tag + "].");
    }

    private void disbandGuild(Player p) {
        SimpleSmp.Guild g = requireGuild(p);
        if (!g.leader.equalsIgnoreCase(p.getUniqueId().toString())) throw new UserError("Apenas o Líder pode desfazer o clã.");
        for (UUID member : new ArrayList<>(g.members)) {
            plugin.memberGuild.remove(member);
            plugin.profile(member).clan = null;
        }
        plugin.guilds.remove(g.tag.toLowerCase(Locale.ROOT));
        plugin.saveData();
        sendStyled(p, "§cClã [" + g.tag + "] desfeito.");
    }

    private void kickGuild(Player p, String[] args) {
        need(args, 2, "/clan expulsar <jogador>");
        SimpleSmp.Guild g = requireGuild(p);
        if (!g.canManage(p.getUniqueId())) throw new UserError("Sem permissão.");
        Player target = online(args[1]);
        if (!g.members.contains(target.getUniqueId())) throw new UserError("Esse jogador não está no clã.");
        if (g.leader.equalsIgnoreCase(target.getUniqueId().toString())) throw new UserError("Não pode expulsar o líder.");
        removeGuildMember(g, target.getUniqueId());
        plugin.saveData();
        plugin.sendStyled(target, "§cVocê foi removido do clã [" + g.tag + "].");
    }

    private void promoteGuild(Player p, String[] args) {
        need(args, 2, "/clan promover <jogador>");
        SimpleSmp.Guild g = requireGuild(p);
        if (!g.leader.equalsIgnoreCase(p.getUniqueId().toString())) throw new UserError("Apenas o líder pode promover.");
        Player target = online(args[1]);
        if (!g.members.contains(target.getUniqueId())) throw new UserError("Jogador não é membro.");
        g.officers.add(target.getUniqueId());
        plugin.saveData();
        sendStyled(p, "§6" + target.getName() + " promovido a Oficial.");
    }

    private void setGuildBase(Player p) {
        SimpleSmp.Guild g = requireGuild(p);
        if (!g.canManage(p.getUniqueId())) throw new UserError("Só Líder/Oficial pode definir a base.");
        g.base = p.getLocation().clone();
        plugin.saveData();
        sendStyled(p, "§aBase do clã definida.");
    }

    private void guildTop(CommandSender sender) {
        List<SimpleSmp.Guild> list = plugin.guilds.values().stream()
                .sorted(Comparator.comparingLong((SimpleSmp.Guild g) -> g.points).reversed().thenComparing(Comparator.comparingLong((SimpleSmp.Guild g) -> g.bank).reversed()))
                .limit(6).toList();
        for (int i = 0; i < list.size(); i++) {
            SimpleSmp.Guild g = list.get(i);
            sendStyled(sender, "§6#" + (i + 1) + " [" + g.tag + "] $" + g.bank + " • " + g.members.size() + " membros • " + g.points + " pts");
        }
    }

    private void guildBank(Player p, String[] args) {
        need(args, 3, "/clan banco <depositar|sacar> <valor>");
        SimpleSmp.Guild g = requireGuild(p);
        long amount = Long.parseLong(args[2]);
        if (amount <= 0) throw new UserError("Valor deve ser positivo.");
        PlayerProfile pr = plugin.profile(p);
        if (args[1].equalsIgnoreCase("depositar") || args[1].equalsIgnoreCase("dep")) {
            if (pr.balance < amount) throw new UserError("Saldo insuficiente.");
            pr.balance -= amount;
            g.bank = SimpleSmp.saturatingAdd(g.bank, amount);
        } else if (args[1].equalsIgnoreCase("sacar")) {
            if (!g.canManage(p.getUniqueId())) throw new UserError("Apenas Líder/Oficial pode sacar.");
            if (g.bank < amount) throw new UserError("Saldo insuficiente no banco.");
            g.bank -= amount;
            pr.balance = SimpleSmp.saturatingAdd(pr.balance, amount);
        } else throw new UserError("Use depositar ou sacar.");
        plugin.saveData();
        sendStyled(p, "§6Banco do clã: $" + g.bank);
    }

    private void guildRelation(Player p, String[] args, boolean ally) {
        need(args, 2, "/clan " + (ally ? "aliado" : "guerra") + " <TAG>");
        SimpleSmp.Guild g = requireGuild(p);
        if (!g.canManage(p.getUniqueId())) throw new UserError("Só Líder/Oficial pode alterar relações.");
        String tag = args[1].toUpperCase(Locale.ROOT);
        SimpleSmp.Guild target = plugin.guilds.get(tag.toLowerCase(Locale.ROOT));
        if (target == null) throw new UserError("Clã não encontrado.");
        if (target == g) throw new UserError("Um clã não pode definir relação consigo mesmo.");
        if (ally) {
            g.rivals.remove(target.tag); target.rivals.remove(g.tag);
            g.allies.add(target.tag); target.allies.add(g.tag);
        } else {
            g.allies.remove(target.tag); target.allies.remove(g.tag);
            g.rivals.add(target.tag); target.rivals.add(g.tag);
        }
        plugin.saveData();
        sendStyled(p, "§6" + (ally ? "Aliado" : "Rival") + ": [" + target.tag + "]");
    }

    private void clanChat(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 1, "/c <mensagem>");
        SimpleSmp.Guild g = requireGuild(p);
        String line = "§6[" + g.tag + "] §d" + p.getName() + " §5› §f" + String.join(" ", args);
        for (UUID id : g.members) {
            Player member = Bukkit.getPlayer(id);
            if (member != null) plugin.sendStyled(member, line);
        }
    }

    private void setHome(CommandSender sender, String[] args) {
        Player p = authed(sender);
        String name = args.length == 0 ? "principal" : safeKey(args[0], "home");
        PlayerProfile pr = plugin.profile(p);
        int max = SimpleSmp.RANK_HOMES[rankIndex(pr.rank)];
        if (!pr.homes.containsKey(name) && pr.homes.size() >= max) throw new UserError("Limite de " + max + " homes para seu rank.");
        pr.homes.put(name, p.getLocation().clone());
        plugin.saveData();
        sendStyled(sender, "§aHome '" + name + "' salva.");
    }

    private void home(CommandSender sender, String[] args) {
        Player p = authed(sender);
        String name = args.length == 0 ? "principal" : safeKey(args[0], "home");
        Location loc = plugin.profile(p).homes.get(name);
        if (loc == null) throw new UserError("Home inexistente.");
        plugin.teleport(p, loc);
    }

    private void delHome(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 1, "/delhome <nome>");
        if (plugin.profile(p).homes.remove(safeKey(args[0], "home")) == null) throw new UserError("Home não encontrada.");
        plugin.saveData();
        sendStyled(sender, "§aHome removida.");
    }

    private void tpa(CommandSender sender, String[] args, boolean here) {
        Player p = authed(sender);
        need(args, 1, "/" + (here ? "tpahere" : "tpa") + " <jogador>");
        Player target = online(args[0]);
        if (target == p) throw new UserError("Destino inválido.");
        plugin.tpaRequests.put(target.getUniqueId(), new SimpleSmp.TpaRequest(p.getUniqueId(), here, System.currentTimeMillis() + 60_000));
        plugin.sendStyled(target, plugin.prefix() + p.getName() + (here ? " convidou você até ele" : " quer ir até você") + ". Use /tpaccept ou /tpdeny.");
        sendStyled(p, "§aPedido de teleporte enviado.");
    }

    private void tpAccept(CommandSender sender) {
        Player p = authed(sender);
        SimpleSmp.TpaRequest request = plugin.tpaRequests.remove(p.getUniqueId());
        if (request == null || request.expiresAt < System.currentTimeMillis()) throw new UserError("Sem pedido válido.");
        Player from = Bukkit.getPlayer(request.from);
        if (from == null) throw new UserError("Jogador saiu.");
        if (request.here) plugin.teleport(p, from.getLocation());
        else plugin.teleport(from, p.getLocation());
        sendStyled(p, "§aTPA aceito.");
    }

    private void message(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 2, "/msg <jogador> <mensagem>");
        Player target = online(args[0]);
        if (plugin.profile(p).muted) throw new UserError("Você está silenciado.");
        String msg = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        if (msg.isBlank() || msg.length() > 220) throw new UserError("Mensagem vazia ou maior que 220 caracteres.");
        plugin.sendStyled(target, "§5[PM de " + p.getName() + "] §d› §f" + msg);
        sendStyled(p, "§5[PM p/ " + target.getName() + "] §d› §f" + msg);
        plugin.lastReply.put(target.getUniqueId(), p.getUniqueId());
        for (Player viewer : Bukkit.getOnlinePlayers()) if (viewer != p && viewer != target && plugin.profile(viewer).spy)
            plugin.sendStyled(viewer, "§7[SPY " + p.getName() + "→" + target.getName() + "] " + msg);
    }

    private void reply(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 1, "/reply <mensagem>");
        if (plugin.profile(p).muted) throw new UserError("Você está silenciado.");
        UUID id = plugin.lastReply.get(p.getUniqueId());
        Player target = id == null ? null : Bukkit.getPlayer(id);
        if (target == null) throw new UserError("Sem mensagem privada recente.");
        String msg = String.join(" ", args);
        if (msg.isBlank() || msg.length() > 220) throw new UserError("Mensagem vazia ou maior que 220 caracteres.");
        plugin.sendStyled(target, "§5[PM de " + p.getName() + "] §d› §f" + msg);
        sendStyled(p, "§5[PM p/ " + target.getName() + "] §d› §f" + msg);
        plugin.lastReply.put(target.getUniqueId(), p.getUniqueId());
    }

    private void ping(CommandSender sender, String[] args) {
        Player p = authed(sender);
        Player target = args.length > 0 ? online(args[0]) : p;
        sendStyled(sender, "§6" + target.getName() + ": §f" + target.getPing() + "ms");
    }


    private void coords(CommandSender sender) {
        Player p = authed(sender);
        Location loc = p.getLocation();
        sendStyled(sender, "§6" + p.getWorld().getName() + " §f| " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ());
    }

    private void stats(CommandSender sender, String[] args) {
        Player p = authed(sender);
        Player target = args.length > 0 ? Bukkit.getPlayerExact(args[0]) : p;
        if (target == null) throw new UserError("Jogador não encontrado online.");
        PlayerProfile pr = plugin.profile(target);
        sendStyled(sender, "§6Perfil: " + target.getName() + " §8| §e" + pr.rank + " (" + pr.xp + " XP) §8| §6$" + pr.balance);
        sendStyled(sender, "§5Clã: " + (pr.clan == null ? "Nenhum" : pr.clan) + " §8| §cMortes: " + pr.deaths + " §8| §fBlocos: " + pr.blocksMined + " §8| §aPlantios: " + pr.cropsPlanted);
    }

    private void report(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 2, "/report <jogador> <motivo>");
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        plugin.record("REPORT " + p.getName() + " -> " + args[0] + ": " + reason);
        for (Player staff : Bukkit.getOnlinePlayers()) if (staff.hasPermission("simplesmp.staff"))
            plugin.sendStyled(staff, "§c[DENÚNCIA] " + p.getName() + " → " + args[0] + ": " + reason);
        sendStyled(sender, "§aDenúncia enviada à equipe.");
    }

    private void toggleAfk(CommandSender sender, String[] args) {
        Player player = authed(sender);
        String action = args.length == 0 ? "toggle" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "on", "ativar", "ligar" -> plugin.setAfk(player, true, false);
            case "off", "desativar", "desligar" -> plugin.setAfk(player, false, false);
            case "toggle", "alternar" -> plugin.setAfk(player, !plugin.profile(player).afk, false);
            case "status", "info" -> {
                long idleSeconds = Math.max(0L, plugin.getConfig().getLong("afk.auto-after-seconds", 300L));
                sendStyled(player, "§6Modo AFK: "
                        + (plugin.profile(player).afk ? "§aATIVO" : "§cINATIVO")
                        + " §8• §7AFK automático: " + (idleSeconds == 0 ? "desativado" : idleSeconds + "s"));
            }
            default -> throw new UserError("Use /afk [on|off|toggle|status].");
        }
    }

    private void balance(CommandSender sender, String[] args) {
        Player p = authed(sender);
        if (args.length == 0) sendStyled(sender, "§6Saldo: §e$" + plugin.profile(p).balance);
        else {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(args[0]);
            sendStyled(sender, "§6Saldo de " + args[0] + ": §e$" + plugin.profile(offline.getUniqueId()).balance);
        }
    }

    private void pay(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 2, "/pay <jogador> <valor>");
        Player target = online(args[0]);
        long amount = Long.parseLong(args[1]);
        if (amount <= 0 || target == p) throw new UserError("Transferência inválida.");
        PlayerProfile from = plugin.profile(p), to = plugin.profile(target);
        if (from.balance < amount) throw new UserError("Saldo insuficiente.");
        from.balance -= amount;
        to.balance = SimpleSmp.saturatingAdd(to.balance, amount);
        plugin.saveData();
        plugin.sendStyled(target, "§aVocê recebeu $" + amount + " de " + p.getName() + ".");
        sendStyled(p, "§aTransferiu $" + amount + " para " + target.getName() + ".");
    }

    private void balanceTop(CommandSender sender) {
        authed(sender);
        List<Map.Entry<UUID, PlayerProfile>> top = plugin.profiles.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.comparingLong((PlayerProfile pr) -> pr.balance).reversed()))
                .limit(5).toList();
        for (int i = 0; i < top.size(); i++) sendStyled(sender, "§6#" + (i + 1) + " " + Bukkit.getOfflinePlayer(top.get(i).getKey()).getName() + " — $" + top.get(i).getValue().balance);
    }

    private void eco(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 3, "/eco <give|take|set> <jogador> <valor>");
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        PlayerProfile pr = plugin.profile(target.getUniqueId());
        long amount = Long.parseLong(args[2]);
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give", "add" -> { if (amount <= 0) throw new UserError("Valor deve ser positivo."); pr.balance = SimpleSmp.saturatingAdd(pr.balance, amount); }
            case "take" -> { if (amount <= 0) throw new UserError("Valor deve ser positivo."); pr.balance = Math.max(0, pr.balance - amount); }
            case "set" -> { if (amount < 0) throw new UserError("Saldo não pode ser negativo."); pr.balance = amount; }
            default -> throw new UserError("Use give, take ou set.");
        }
        plugin.saveData();
        sendStyled(sender, "§6" + target.getName() + ": $" + pr.balance);
    }

    private void sellHand(CommandSender sender) {
        Player p = authed(sender);
        ItemStack item = p.getInventory().getItemInMainHand();
        if (item.getType().isAir()) throw new UserError("Segure um item para vender.");
        String[] offer = Arrays.stream(SimpleSmp.OFFERS).filter(row -> row[0].equals(item.getType().name())).findFirst().orElse(null);
        if (offer == null) throw new UserError("Este item não faz parte do catálogo de venda.");
        long base = Math.max(Long.parseLong(offer[3]) * item.getAmount() / Long.parseLong(offer[1]), item.getAmount() * 3L);
        item.setAmount(0);
        PlayerProfile pr = plugin.profile(p);
        long amount = Math.round(base * SimpleSmp.RANK_MULTIPLIER[rankIndex(pr.rank)]);
        pr.balance = SimpleSmp.saturatingAdd(pr.balance, amount);
        plugin.saveData();
        sendStyled(sender, "§aVendido por +$" + amount + ". Saldo: $" + pr.balance);
    }

    private void sellAll(CommandSender sender) {
        Player p = authed(sender);
        long total = 0;
        for (ItemStack item : p.getInventory().getContents()) {
            if (item == null || item.getType().isAir()) continue;
            String[] offer = Arrays.stream(SimpleSmp.OFFERS).filter(row -> row[0].equals(item.getType().name())).findFirst().orElse(null);
            if (offer == null) continue;
            long value = Math.max(Long.parseLong(offer[3]) * item.getAmount() / Long.parseLong(offer[1]), item.getAmount() * 3L);
            total = SimpleSmp.saturatingAdd(total, value);
            item.setAmount(0);
        }
        if (total == 0) throw new UserError("Nenhum item catalogado para venda.");
        PlayerProfile pr = plugin.profile(p);
        total = Math.round(total * SimpleSmp.RANK_MULTIPLIER[rankIndex(pr.rank)]);
        pr.balance = SimpleSmp.saturatingAdd(pr.balance, total);
        plugin.saveData();
        sendStyled(sender, "§aItens vendidos por +$" + total + ". Saldo: $" + pr.balance);
    }

    private void rank(CommandSender sender) {
        Player p = authed(sender);
        PlayerProfile pr = plugin.profile(p);
        int i = rankIndex(pr.rank);
        if (i == SimpleSmp.RANKS.length - 1) {
            sendStyled(sender, "§6♛ " + pr.rank + " • RANK MÁXIMO • " + pr.xp + " XP");
            sendStyled(sender, "§cBônus: 40 HP (2 barras), Força II e Resistência II.");
        } else {
            sendStyled(sender, "§6♛ " + pr.rank + " → " + SimpleSmp.RANKS[i + 1]);
            sendStyled(sender, "§bXP: " + pr.xp + "/" + SimpleSmp.RANK_XP[i + 1] + " • §eCusto: " + SimpleSmp.RANK_COST[i + 1] + " Rubis");
            sendStyled(sender, "§7Use /rankup para evoluir. A evolução não é automática.");
        }
        sendStyled(sender, "§aVida extra do rank atual: +" + (int) SimpleSmp.RANK_EXTRA_HEALTH[i] + " HP • Multiplicador de venda: " + SimpleSmp.RANK_MULTIPLIER[i] + "x");
    }

    private void setRank(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 2, "/setrank <jogador> <rank>");
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String requestedRank = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim().replaceAll("\\s+", " ");
        int index = -1;
        for (int i = 0; i < SimpleSmp.RANKS.length; i++) if (SimpleSmp.RANKS[i].equalsIgnoreCase(requestedRank)) { index = i; break; }
        if (index < 0) throw new UserError("Rank inválido. Use: " + String.join(", ", SimpleSmp.RANKS));
        PlayerProfile pr = plugin.profile(target.getUniqueId());
        pr.rank = SimpleSmp.RANKS[index];
        plugin.saveData();
        Player onlineTarget = Bukkit.getPlayer(target.getUniqueId());
        if (onlineTarget != null) { plugin.applyRankPerks(onlineTarget); plugin.refreshPlayerListName(onlineTarget); }
        sendStyled(sender, "§a" + args[0] + " → " + pr.rank);
    }

    private void nick(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 1, "/nick <nome|off>");
        String value = args[0];
        PlayerProfile profile = plugin.profile(p);
        if (value.equalsIgnoreCase("off") || value.equalsIgnoreCase("reset")) {
            profile.customNick = null;
        } else {
            if (!value.matches("[A-Za-z0-9_]{3,16}"))
                throw new UserError("Nick deve ter de 3 a 16 caracteres: letras, números ou _.");
            profile.customNick = value;
        }
        plugin.saveData();
        plugin.refreshPlayerListName(p);
        sendStyled(p, profile.customNick == null ? "§aNick original restaurado." : "§aNick do TAB: §f" + profile.customNick);
    }

    private void tag(CommandSender sender, String[] args) {
        Player p = authed(sender);
        need(args, 1, "/tag <texto|off>");
        String value = args[0];
        PlayerProfile profile = plugin.profile(p);
        if (value.equalsIgnoreCase("off") || value.equalsIgnoreCase("reset")) {
            profile.customTag = null;
        } else {
            if (!value.matches("[A-Za-z0-9_]{1,12}"))
                throw new UserError("Tag deve ter de 1 a 12 caracteres: letras, números ou _.");
            profile.customTag = value;
        }
        plugin.saveData();
        plugin.refreshPlayerListName(p);
        sendStyled(p, profile.customTag == null ? "§aTag personalizada removida." : "§aTag aplicada no chat e TAB: §d[" + profile.customTag + "]");
    }

    private void theme(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/theme <auto|obsidian|scarlet|gold|amethyst|ash|custom>");
        String value = args[0].toLowerCase(Locale.ROOT);
        if (value.equals("auto")) {
            plugin.themeMode = "auto";
            plugin.updateAutomaticAppearance();
            plugin.saveData();
            plugin.refreshAppearance();
            sendStyled(sender, "§aTema automático ativado; clima, dimensão e horário controlam a aparência.");
            return;
        }
        boolean builtIn = Set.of("custom", "obsidian", "royal", "simplesmp", "eclipse", "scarlet", "gold", "gilded", "amethyst", "purple", "ash", "crimsonash", "crimson", "ocean", "forest", "rose", "midnight", "ice").contains(value);
        boolean configured = plugin.configCache != null && plugin.configCache.customThemes.containsKey(value);
        if (!builtIn && !configured)
            throw new UserError("Tema desconhecido. Use um tema padrão ou adicione uma paleta em visual.themes no config.yml.");
        plugin.theme = switch (value) { case "royal", "simplesmp" -> "obsidian"; case "eclipse", "crimson" -> "scarlet"; case "gilded" -> "gold"; case "purple" -> "amethyst"; case "crimsonash" -> "ash"; default -> value; };
        plugin.themeMode = "manual";
        plugin.updateAutomaticAppearance();
        plugin.saveData();
        Bukkit.getOnlinePlayers().forEach(plugin::renderHud);
            plugin.refreshOpenMenus();
        sendStyled(sender, "§aTema manual: " + plugin.theme);
    }

    private void gamemode(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/gm <survival|creative|adventure|spectator> [jogador|@a|@p|@s]");
        GameMode mode = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "s", "survival", "0" -> GameMode.SURVIVAL;
            case "c", "creative", "1" -> GameMode.CREATIVE;
            case "a", "adventure", "2" -> GameMode.ADVENTURE;
            case "sp", "spectator", "3" -> GameMode.SPECTATOR;
            default -> throw new UserError("Modo inválido. Use s, c, a ou sp.");
        };
        List<Player> targets = args.length > 1 ? selectPlayers(sender, args[1]) : List.of(player(sender));
        for (Player target : targets) target.setGameMode(mode);
        sendStyled(sender, "§aModo " + mode.name() + " aplicado a " + targets.size() + " jogador(es).");
    }

    private void gamemodeShortcut(CommandSender sender, String mode, String[] args) {
        String[] forwarded = new String[args.length + 1];
        forwarded[0] = mode;
        System.arraycopy(args, 0, forwarded, 1, args.length);
        gamemode(sender, forwarded);
    }

    private List<Player> selectPlayers(CommandSender sender, String selector) {
        try {
            List<Player> selected = Bukkit.selectEntities(sender, selector).stream()
                    .filter(Player.class::isInstance).map(Player.class::cast)
                    .filter(Player::isOnline).distinct().toList();
            if (!selected.isEmpty()) return selected;
        } catch (IllegalArgumentException ignored) { }
        Player exact = Bukkit.getPlayerExact(selector);
        if (exact != null) return List.of(exact);
        throw new UserError("Nenhum jogador encontrado para: " + selector);
    }

    private void teleportCommand(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/tp <jogador|seletor|coordenadas> [destino|y z]");
        if (args.length == 1 && sender instanceof Player source) {
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target != null) { plugin.teleport(source, target.getLocation()); return; }
        }
        nativeCommand(sender, "teleport", args);
    }

    private void teleportHere(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/tphere <jogador|seletor>");
        Player source = player(sender);
        List<Player> targets = selectPlayers(sender, args[0]);
        for (Player target : targets) plugin.teleport(target, source.getLocation());
        sendStyled(sender, "§a" + targets.size() + " jogador(es) teleportado(s) até você.");
    }

    private void vanish(CommandSender sender) {
        Player p = player(verifiedStaff(sender));
        PlayerProfile pr = plugin.profile(p);
        pr.vanished = !pr.vanished;
        plugin.applyVanish(p, pr.vanished);
        plugin.saveData();
        sendStyled(sender, "§5Vanish " + (pr.vanished ? "ON" : "OFF"));
    }

    private void invsee(CommandSender sender, String[] args) {
        Player staff = player(verifiedStaff(sender));
        need(args, 1, "/invsee <jogador>");
        plugin.openInvsee(staff, online(args[0]));
    }

    private void endersee(CommandSender sender, String[] args) {
        Player staff = player(verifiedStaff(sender));
        if (args.length == 0) plugin.openVault(staff, staff.getUniqueId());
        else plugin.openVault(staff, online(args[0]).getUniqueId());
    }

    private void heal(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        List<Player> targets = args.length > 0 ? selectPlayers(sender, args[0]) : List.of(player(sender));
        for (Player target : targets) {
            target.setHealth(target.getMaxHealth());
            target.setFireTicks(0);
        }
        sendStyled(sender, "§a" + targets.size() + " jogador(es) curado(s).");
    }

    private void feed(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        List<Player> targets = args.length > 0 ? selectPlayers(sender, args[0]) : List.of(player(sender));
        for (Player target : targets) {
            target.setFoodLevel(20);
            target.setSaturation(20);
        }
        sendStyled(sender, "§a" + targets.size() + " jogador(es) alimentado(s).");
    }

    private void freeze(CommandSender sender, String[] args, boolean frozen) {
        verifiedStaff(sender);
        need(args, 1, "/" + (frozen ? "freeze" : "unfreeze") + " <jogador>");
        Player target = online(args[0]);
        plugin.profile(target).frozen = frozen;
        if (frozen) plugin.lockedLocations.put(target.getUniqueId(), target.getLocation().clone());
        else plugin.lockedLocations.remove(target.getUniqueId());
        plugin.saveData();
        sendStyled(sender, "§6" + target.getName() + (frozen ? " congelado." : " descongelado."));
    }

    private void punishment(CommandSender sender, String[] args, boolean ban) {
        verifiedStaff(sender);
        need(args, 1, "/" + (ban ? "ban" : "kick") + " <jogador> [motivo]");
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Ação da equipe";
        Player target = Bukkit.getPlayerExact(args[0]);
        if (ban) {
            Bukkit.getBanList(BanList.Type.NAME).addBan(args[0], reason, null, sender.getName());
            if (target != null) target.kickPlayer(reason);
        } else {
            if (target == null) throw new UserError("Jogador offline.");
            target.kickPlayer(reason);
        }
        sendStyled(sender, "§a" + (ban ? "Banido" : "Expulso") + ": " + args[0]);
    }

    private void unban(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/unban <jogador>");
        Bukkit.getBanList(BanList.Type.NAME).pardon(args[0]);
        sendStyled(sender, "§aBanimento removido.");
    }

    private void mute(CommandSender sender, String[] args, boolean muted) {
        verifiedStaff(sender);
        need(args, 1, "/" + (muted ? "mute" : "unmute") + " <jogador>");
        Player target = online(args[0]);
        plugin.profile(target).muted = muted;
        plugin.saveData();
        sendStyled(sender, "§6" + target.getName() + (muted ? " silenciado." : " liberado."));
    }

    private void staffChat(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/sc <mensagem>");
        String line = "§c[STAFF] §f" + sender.getName() + " §8» §e" + String.join(" ", args);
        for (Player p : Bukkit.getOnlinePlayers()) if (p.hasPermission("simplesmp.staff")) sendStyled(p, line);
    }

    private void spy(CommandSender sender) {
        verifiedStaff(sender);
        Player p = player(sender);
        plugin.profile(p).spy = !plugin.profile(p).spy;
        sendStyled(sender, "§6SocialSpy " + (plugin.profile(p).spy ? "ON" : "OFF"));
    }

    private void broadcast(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 1, "/bc <mensagem>");
        plugin.broadcastStyled("§8§m──── §c§lAVISO §8§m────");
        plugin.broadcastStyled("§6" + String.join(" ", args));
        plugin.broadcastStyled("§8§m─────────────────");
    }

    private void clearLag() {
        for (org.bukkit.World world : Bukkit.getWorlds()) for (org.bukkit.entity.Entity entity : world.getEntities())
            if (entity instanceof org.bukkit.entity.Item) entity.remove();
    }

    private void kit(CommandSender sender, String[] args) {
        Player p = authed(sender);
        if (args.length == 0) { plugin.openKits(p); return; }
        String name = args[0].toLowerCase(Locale.ROOT);
        long cooldown = plugin.profile(p).kitCooldowns.getOrDefault(name, 0L);
        long left = cooldown - System.currentTimeMillis();
        if (left > 0) throw new UserError("Aguarde " + (left / 60_000 + 1) + " minuto(s) para usar esse kit.");
        List<ItemStack> items = switch (name) {
            case "inicial", "starter" -> List.of(new ItemStack(Material.IRON_SWORD), new ItemStack(Material.IRON_PICKAXE), new ItemStack(Material.COOKED_BEEF, 32));
            case "combate", "pvp" -> List.of(new ItemStack(Material.DIAMOND_SWORD), new ItemStack(Material.SHIELD), new ItemStack(Material.GOLDEN_APPLE, 4), new ItemStack(Material.ARROW, 16));
            case "minerador" -> List.of(new ItemStack(Material.IRON_PICKAXE), new ItemStack(Material.TORCH, 32), new ItemStack(Material.BREAD, 16));
            case "fazendeiro" -> List.of(new ItemStack(Material.IRON_HOE), new ItemStack(Material.WHEAT_SEEDS, 32), new ItemStack(Material.GOLDEN_CARROT, 8), new ItemStack(Material.BONE_MEAL, 16));
            default -> throw new UserError("Kits: inicial, combate, minerador, fazendeiro.");
        };
        for (ItemStack item : items) {
            Map<Integer, ItemStack> overflow = p.getInventory().addItem(item);
            overflow.values().forEach(stack -> p.getWorld().dropItemNaturally(p.getLocation(), stack));
        }
        plugin.profile(p).kitCooldowns.put(name, System.currentTimeMillis() + 1_800_000L);
        plugin.saveData();
        sendStyled(sender, "§aKit " + name + " entregue (30 min cooldown).");
    }

    private void rankUp(Player p) {
        PlayerProfile pr = plugin.profile(p);
        int i = rankIndex(pr.rank);
        if (i >= SimpleSmp.RANKS.length - 1) { sendStyled(p, "§6Você já está no rank máximo."); return; }
        if (pr.xp < SimpleSmp.RANK_XP[i + 1]) {
            sendStyled(p, "§cXP insuficiente: " + pr.xp + "/" + SimpleSmp.RANK_XP[i + 1] + " XP.");
            return;
        }
        if (pr.balance < SimpleSmp.RANK_COST[i + 1]) {
            sendStyled(p, "§cSaldo insuficiente: $" + pr.balance + "/$" + SimpleSmp.RANK_COST[i + 1] + ".");
            return;
        }
        String previousRank = pr.rank;
        pr.balance -= SimpleSmp.RANK_COST[i + 1];
        long rankBonus = SimpleSmp.RANK_BONUS[i + 1];
        pr.balance = SimpleSmp.saturatingAdd(pr.balance, rankBonus);
        pr.rank = SimpleSmp.RANKS[i + 1];
        plugin.applyRankPerks(p);
        plugin.saveData();
        p.sendTitle(plugin.stylizeLegacy("§6§l♛ " + pr.rank), plugin.stylizeLegacy("§eBônus: +" + rankBonus + " Rubis • Vida e vantagens atualizadas!"), 5, 50, 15);
        plugin.broadcastStyled(plugin.prefix() + p.getName() + " evoluiu de " + previousRank + " para " + pr.rank + "!");
    }


    private void itemBan(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendStyled(sender, "§4§lSIMPLESMP §8» §cBANIMENTO DE ITENS");
            sendStyled(sender, "§c/itemban add <material> §8— §fBanir um item e bloquear seu uso.");
            sendStyled(sender, "§c/itemban remove <material> §8— §fLiberar um item banido.");
            sendStyled(sender, "§c/itemban list §8— §fListar todos os materiais banidos.");
            sendStyled(sender, "§7Exemplo: §f/itemban add ELYTRA");
            return;
        }
        List<String> banned = new ArrayList<>(plugin.getConfig().getStringList("items.banned"));
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> sendStyled(sender, banned.isEmpty()
                    ? "§aNenhum item banido."
                    : "§cItens banidos: §f" + String.join(", ", banned));
            case "add", "remove" -> {
                need(args, 2, "/itemban <add|remove> <material>");
                Material material = Material.matchMaterial(args[1].toUpperCase(Locale.ROOT));
                if (material == null || material.isAir()) throw new UserError("Material inválido. Use o ID Bukkit, ex.: ELYTRA.");
                boolean changed;
                if (args[0].equalsIgnoreCase("add")) {
                    changed = banned.stream().noneMatch(value -> value.equalsIgnoreCase(material.name()));
                    if (changed) banned.add(material.name());
                } else {
                    changed = banned.removeIf(value -> value.equalsIgnoreCase(material.name()));
                }
                if (!changed) throw new UserError("O item já estava nesse estado.");
                plugin.getConfig().set("items.banned", banned);
                plugin.saveConfig();
                if (args[0].equalsIgnoreCase("add")) {
                    for (Player online : Bukkit.getOnlinePlayers()) plugin.enforceItemRules(online);
                }
                sendStyled(sender, args[0].equalsIgnoreCase("add")
                        ? "§cItem banido: " + material.name()
                        : "§aBanimento removido: " + material.name());
            }
            default -> throw new UserError("Use add, remove ou list.");
        }
    }

    private void itemLimit(CommandSender sender, String[] args) {
        verifiedStaff(sender);
        need(args, 2, "/itemlimit <totem|mace> <quantidade>");
        String key = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "totem", "totem_of_undying" -> "totem";
            case "mace" -> "mace";
            default -> throw new UserError("Tipo inválido. Use totem ou mace.");
        };
        int amount = Integer.parseInt(args[1]);
        if (amount < 0 || amount > 64) throw new UserError("O limite deve ficar entre 0 e 64.");
        plugin.getConfig().set("items.limits." + key, amount);
        plugin.saveConfig();
        for (Player online : Bukkit.getOnlinePlayers()) plugin.enforceItemRules(online);
        sendStyled(sender, "§aLimite de " + key + " definido para " + amount + " por jogador.");
    }

    private void setWorldTime(CommandSender sender, long time) {
        verifiedStaff(sender);
        int changed = 0;
        int skipped = 0;
        for (var world : Bukkit.getWorlds()) {
            // Nether, End and some custom dimensions do not expose a world clock.
            if (world.getEnvironment() != org.bukkit.World.Environment.NORMAL) {
                skipped++;
                continue;
            }
            try {
                world.setTime(time);
                changed++;
            } catch (IllegalStateException | UnsupportedOperationException ignored) {
                skipped++;
            }
        }
        sendStyled(sender, "§aHorário alterado em " + changed + " mundo(s)."
                + (skipped > 0 ? " §7(" + skipped + " dimensão(ões) sem relógio ignorada(s))" : ""));
    }

    private void setWeather(CommandSender sender, boolean storm, boolean thunder) {
        verifiedStaff(sender);
        for (var world : Bukkit.getWorlds()) {
            world.setStorm(storm); world.setThundering(thunder); world.setWeatherDuration(12_000); world.setThunderDuration(12_000);
        }
        sendStyled(sender, storm ? (thunder ? "§cTempestade ativada." : "§bChuva ativada.") : "§eTempo limpo ativado.");
    }

    private void flight(CommandSender sender, String[] args) {
        Player target = args.length == 0 ? authed(sender) : (verifiedStaff(sender) != null ? online(args[0]) : null);
        boolean enabled = !target.getAllowFlight();
        target.setAllowFlight(enabled);
        if (!enabled && target.isFlying()) target.setFlying(false);
        sendStyled(sender, "§aVoo " + (enabled ? "ativado" : "desativado") + " para " + target.getName() + ".");
        if (target != sender) sendStyled(target, "§eSeu voo foi " + (enabled ? "ativado" : "desativado") + " pela equipe.");
    }

    private void speed(CommandSender sender, String[] args) {
        Player target = args.length >= 2 ? (verifiedStaff(sender) != null ? online(args[1]) : null) : authed(sender);
        need(args, 1, "/speed <1-10> [jogador]");
        int amount = Integer.parseInt(args[0]);
        if (amount < 1 || amount > 10) throw new UserError("Velocidade deve ficar entre 1 e 10.");
        float value = amount / 10.0f;
        target.setWalkSpeed(value); target.setFlySpeed(value);
        sendStyled(sender, "§aVelocidade definida para " + amount + "/10 em " + target.getName() + ".");
    }

    private void playerTime(CommandSender sender, String[] args) {
        Player p = authed(sender); need(args, 1, "/ptime <day|night|reset>");
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "day" -> p.setPlayerTime(1000L, false);
            case "night" -> p.setPlayerTime(13000L, false);
            case "reset" -> p.resetPlayerTime();
            default -> throw new UserError("Use day, night ou reset.");
        }
        sendStyled(p, "§aHorário pessoal atualizado.");
    }

    private void hat(CommandSender sender) {
        Player p = authed(sender); ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) throw new UserError("Segure um item para colocá-lo na cabeça.");
        ItemStack old = p.getInventory().getHelmet();
        p.getInventory().setHelmet(hand.clone()); p.getInventory().setItemInMainHand(old);
        sendStyled(p, "§aItem equipado como chapéu.");
    }

    private void near(CommandSender sender, String[] args) {
        Player p = authed(sender); double radius = args.length == 0 ? 100.0 : Double.parseDouble(args[0]);
        if (radius < 1 || radius > 1000) throw new UserError("Raio deve ficar entre 1 e 1000 blocos.");
        String nearby = Bukkit.getOnlinePlayers().stream().filter(q -> q.getWorld().equals(p.getWorld()) && q != p)
            .filter(q -> q.getLocation().distanceSquared(p.getLocation()) <= radius * radius)
            .sorted(Comparator.comparingDouble(q -> q.getLocation().distanceSquared(p.getLocation())))
            .map(q -> q.getName() + " (" + (int) q.getLocation().distance(p.getLocation()) + "m)")
            .collect(Collectors.joining(", "));
        sendStyled(p, "§6Jogadores próximos: §f" + (nearby.isEmpty() ? "ninguém" : nearby));
    }

    private void whois(CommandSender sender, String[] args) {
        verifiedStaff(sender); need(args, 1, "/whois <jogador>"); Player p = online(args[0]);
        PlayerProfile profile = plugin.profile(p);
        sendStyled(sender, "§6" + p.getName() + " §8• §fUUID: " + p.getUniqueId());
        sendStyled(sender, "§7Mundo: " + p.getWorld().getName() + " • XYZ: " + p.getLocation().getBlockX() + ", " + p.getLocation().getBlockY() + ", " + p.getLocation().getBlockZ());
        sendStyled(sender, "§7Modo: " + p.getGameMode() + " • Ping: " + p.getPing() + "ms • Rank: " + profile.rank + " • Clã: " + (profile.clan == null ? "-" : profile.clan));
    }

    private void extinguish(CommandSender sender, String[] args) {
        Player target = args.length == 0 ? authed(sender) : (verifiedStaff(sender) != null ? online(args[0]) : null);
        target.setFireTicks(0); sendStyled(sender, "§aFogo apagado.");
    }

    private void feedAll(CommandSender sender) { verifiedStaff(sender); for (Player p : Bukkit.getOnlinePlayers()) { p.setFoodLevel(20); p.setSaturation(20f); } sendStyled(sender, "§aTodos os jogadores foram alimentados."); }
    private void healAll(CommandSender sender) { verifiedStaff(sender); for (Player p : Bukkit.getOnlinePlayers()) { p.setHealth(p.getMaxHealth()); p.setFireTicks(0); } sendStyled(sender, "§aTodos os jogadores foram curados."); }

    private void repair(CommandSender sender, String[] args) {
        Player p = authed(sender); ItemStack item = args.length > 0 && args[0].equalsIgnoreCase("all") ? null : p.getInventory().getItemInMainHand();
        if (args.length > 0 && args[0].equalsIgnoreCase("all")) {
            verifiedStaff(sender); int count = 0;
            for (ItemStack stack : p.getInventory().getContents()) if (stack != null && stack.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d && d.hasDamage()) { d.setDamage(0); stack.setItemMeta((org.bukkit.inventory.meta.ItemMeta) d); count++; }
            sendStyled(p, "§aItens reparados: " + count); return;
        }
        if (item.getType().isAir() || !(item.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d) || !d.hasDamage()) throw new UserError("Segure um item danificado.");
        d.setDamage(0); item.setItemMeta((org.bukkit.inventory.meta.ItemMeta) d); sendStyled(p, "§aItem reparado.");
    }
    private void info(CommandSender sender) {
        sendStyled(sender, "§6§lSimpleSMP Paper §8• §fPort para Paper 1.21+");
        sendStyled(sender, "§7Auth 2FA • Clãs • Eventos • Menus • Economia • Moderação");
        sendStyled(sender, "§7Comandos processados: " + plugin.commandCount + " • Use /ajuda ou /menu");
    }

    private void help(CommandSender sender) {
        sendStyled(sender, "§4§lSIMPLESMP §8/ §cCOMANDOS");
        sendStyled(sender, "§cJOGAR §8» §f/menu §7• §f/spawn §7• §f/home §7• §f/warp §7• §f/tpa");
        sendStyled(sender, "§cSOCIAL §8» §f/msg §7• §f/reply §7• §f/clan §7• §f/c §7• §f/report");
        sendStyled(sender, "§cECONOMIA §8» §f/bal §7• §f/pay §7• §f/shop §7• §f/sell §7• §f/rank §7• §f/bounty");
        sendStyled(sender, "§cPERFIL §8» §f/nick §7• §f/tag §7• §f/font §7• §f/theme §7• §f/hud");
        sendStyled(sender, "§cEXTRAS §8» §f/kit §7• §f/evento §7• §f/afk §7• §f/ping §7• §f/nightvision §7• §f/skin");
        sendStyled(sender, "§cMINECRAFT §8» §f/mc help/list §7• §f/gms /gmc /gma /gmsp §7• §f/gm0–/gm3 §7• §f/i /eff /gr /xp");
    }

    private void staffHelp(CommandSender sender) {
        verifiedStaff(sender);
        sendStyled(sender, "§4§lSIMPLESMP §8/ §cEQUIPE §7(2FA)");
        sendStyled(sender, "§cGESTÃO §8» §f/admin §7• §f/vanish §7• §f/gm §7• §f/whois");
        sendStyled(sender, "§cJOGADORES §8» §f/tp §7• §f/tphere §7• §f/heal §7• §f/feed §7• §f/freeze");
        sendStyled(sender, "§cMODERAÇÃO §8» §f/kick §7• §f/ban §7• §f/mute §7• §f/spy §7• §f/seclog");
        sendStyled(sender, "§cSERVIDOR §8» §f/maintenance §7• §f/lockchat §7• §f/clearchat §7• §f/eco");
        sendStyled(sender, "§cMUNDO §8» §f/day §7• §f/night §7• §f/sun §7• §f/rain §7• §f/thunder");
        sendStyled(sender, "§cITENS §8» §f/totemlimit help §7• §f/macelimit help §7• §f/itemban help");
        sendStyled(sender, "§cSISTEMA §8» §f/opbypass §7• §f/nightvision §7• §f/log §7• §f/skin §7• §f/enchant");
        sendStyled(sender, "§cCONFIG §8» §f/theme §7• §f/font §7• §f/logo §7• §f/opguard §7• §f/passe");
        sendStyled(sender, "§cMINECRAFT §8» §f/mc <comando> §7• §f/tp com coordenadas/seletor §7• §f/gm @a");
        sendStyled(sender, "§cTOTEM §8» §f/totemlimit bypass on|off|status §7(somente OP)");
    }

    private void validatePassword(String player, String pass) {
        if (pass.length() < 8 || pass.length() > 128) throw new UserError("Senha precisa ter entre 8 e 128 caracteres.");
        if (pass.equalsIgnoreCase(player)) throw new UserError("Senha não pode ser igual ao seu nick.");
        if (Set.of("123456", "1234567", "12345678", "654321", "000000", "111111", "qwerty", "abcdef",
                "password", "senha123", "admin123", "minecraft", "simplesmp").contains(pass.toLowerCase(Locale.ROOT)))
            throw new UserError("Senha muito fraca.");
    }

    private void validatePin(String pin) {
        if (pin.length() < 6 || pin.length() > 32) throw new UserError("PIN deve ter entre 6 e 32 caracteres.");
        if (Set.of("0000", "1111", "1234", "4321", "123456").contains(pin)) throw new UserError("PIN muito óbvio.");
    }

    private String currentIpHash(Player p) {
        if (p.getAddress() == null || p.getAddress().getAddress() == null) return null;
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(plugin.ipSalt, "HmacSHA256"));
            return java.util.HexFormat.of().formatHex(mac.doFinal(p.getAddress().getAddress().getAddress()));
        } catch (GeneralSecurityException ex) {
            throw new UserError("Falha ao validar endereço de login.");
        }
    }

    private SimpleSmp.Guild requireGuild(Player p) {
        SimpleSmp.Guild g = plugin.guildOf(p.getUniqueId());
        if (g == null) throw new UserError("Você não pertence a um clã.");
        return g;
    }

    private void removeGuildMember(SimpleSmp.Guild g, UUID id) {
        g.members.remove(id);
        g.officers.remove(id);
        plugin.memberGuild.remove(id);
        PlayerProfile pr = plugin.profile(id);
        pr.clan = null;
    }

    private String safeKey(String input, String kind) {
        String key = input.toLowerCase(Locale.ROOT);
        if (key.length() > 24 || !key.matches("[a-z0-9_-]{1,24}"))
            throw new UserError("Nome de " + kind + " inválido. Use letras, números, _ ou - (até 24 caracteres).");
        return key;
    }

    private int rankIndex(String rank) {
        for (int i = 0; i < SimpleSmp.RANKS.length; i++) if (SimpleSmp.RANKS[i].equalsIgnoreCase(rank)) return i;
        return 0;
    }

    private void need(String[] args, int count, String usage) {
        if (args.length < count) throw new UserError("Uso: " + usage);
    }

    private void sendStyled(CommandSender recipient, String message) {
        // Never rewrite one-time recovery codes or event-pass tokens: players must be
        // able to copy and redeem these values exactly as generated.
        boolean exactToken = message.contains("Código de recuperação")
            || message.contains("Passe de evento");
        String lower = message.toLowerCase(Locale.ROOT);
        boolean authenticationMessage = lower.contains("login") || lower.contains("2fa")
                || lower.contains("senha") || lower.contains("pin") || lower.contains("autentica")
                || lower.contains("conta registrada");
        String source = exactToken || !authenticationMessage ? message : "§6" + message;
        String rendered = exactToken ? source : plugin.styleCommandText(source);
        recipient.sendMessage(plugin.visuals.component(rendered));
    }

    private Player player(CommandSender sender) {
        if (!(sender instanceof Player p)) throw new UserError("Este comando só pode ser usado por um jogador.");
        return p;
    }

    private Player authed(CommandSender sender) {
        Player p = player(sender);
        if (!plugin.isAuthed(p)) throw new UserError("Faça /login ou /register primeiro.");
        if (plugin.profile(p).frozen) throw new UserError("Você está congelado para telagem.");
        return p;
    }

    private CommandSender staff(CommandSender sender) {
        if (!(sender.isOp() || sender.hasPermission("simplesmp.staff"))) throw new UserError("Sem permissão de equipe.");
        if (sender instanceof Player p && !plugin.staffVerified(p)) throw new UserError("Conclua /login e /2fa antes de acessar ferramentas da equipe.");
        return sender;
    }

    private CommandSender verifiedStaff(CommandSender sender) {
        staff(sender);
        return sender;
    }

    private Player online(String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null) throw new UserError("Jogador offline ou não encontrado.");
        return p;
    }

    private static final class UserError extends RuntimeException {
        UserError(String message) { super(message); }
    }
}
