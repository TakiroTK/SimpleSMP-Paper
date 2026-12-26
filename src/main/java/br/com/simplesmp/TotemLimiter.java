package br.com.simplesmp;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** TotemLimiter independente, reconstruído para Paper com a identidade SimpleSMP. */
final class TotemLimiter implements Listener, CommandExecutor, TabCompleter {
    private static final String ROOT = "items.totem.";
    private final SimpleSmp plugin;
    private final Map<UUID, Long> notices = new HashMap<>();
    private BukkitTask task;
    private long removedTotal;

    TotemLimiter(SimpleSmp plugin) {
        this.plugin = plugin;
        plugin.getConfig().addDefault(ROOT+"enabled", true);
        plugin.getConfig().addDefault(ROOT+"default-limit", 1);
        plugin.getConfig().addDefault(ROOT+"mode", "remove");
        plugin.getConfig().addDefault(ROOT+"creative-bypass", false);
        plugin.getConfig().addDefault(ROOT+"fx-enabled", true);
        plugin.getConfig().addDefault(ROOT+"check-period-ticks", 10);
        plugin.getConfig().addDefault(ROOT+"operator-bypass.enabled", true);
        plugin.getConfig().addDefault(ROOT+"player-limits", new HashMap<>());
        plugin.getConfig().addDefault(ROOT+"total-removed", 0L);
        plugin.getConfig().options().copyDefaults(true);
        removedTotal = Math.max(0, plugin.getConfig().getLong(ROOT+"total-removed", 0));
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        reschedule();
    }
    boolean bypasses(Player p) {
        return p != null && (p.hasPermission("simplesmp.totem.bypass")
                || (p.isOp() && plugin.getConfig().getBoolean(ROOT+"operator-bypass.enabled", true)));
    }
    int limit(Player p) {
        String uuid=ROOT+"player-limits."+p.getUniqueId();
        String named=ROOT+"player-limits.name-"+p.getName().toLowerCase(Locale.ROOT);
        return clamp(plugin.getConfig().getInt(uuid,plugin.getConfig().getInt(named,
                plugin.getConfig().getInt(ROOT+"default-limit",1))),0,2304);
    }
    private boolean enabled(){return plugin.getConfig().getBoolean(ROOT+"enabled",true);}
    private boolean creative(Player p){return plugin.getConfig().getBoolean(ROOT+"creative-bypass",false)
            && (p.getGameMode()==GameMode.CREATIVE||p.getGameMode()==GameMode.SPECTATOR);}
    private String mode(){return "drop".equalsIgnoreCase(plugin.getConfig().getString(ROOT+"mode","remove"))?"drop":"remove";}
    private static int clamp(int n,int a,int b){return Math.max(a,Math.min(b,n));}
    private static boolean totem(ItemStack i){return i!=null&&!i.getType().isAir()&&i.getType()==Material.TOTEM_OF_UNDYING&&i.getAmount()>0;}
    private static final class Report{
        int limit,storage,offhand,cursor,removed; boolean override,bypassed; String mode;
        int total(){return storage+offhand+cursor;}
    }
    private Report enforceNow(Player p,boolean forceNotice){
        Report r=new Report(); r.limit=limit(p); r.mode=mode();
        r.override=plugin.getConfig().contains(ROOT+"player-limits."+p.getUniqueId())
                ||plugin.getConfig().contains(ROOT+"player-limits.name-"+p.getName().toLowerCase(Locale.ROOT));
        if(!enabled())return r;
        if(bypasses(p)||creative(p)){r.bypassed=true;return r;}
        PlayerInventory inv=p.getInventory();
        for(ItemStack i:inv.getStorageContents())if(totem(i))r.storage+=i.getAmount();
        ItemStack off=inv.getItemInOffHand(); if(totem(off))r.offhand=off.getAmount();
        ItemStack cursor=p.getItemOnCursor(); if(totem(cursor))r.cursor=cursor.getAmount();
        int excess=r.total()-r.limit; if(excess<=0)return r;
        // Prioridade: cursor, inventário de trás para frente e off-hand.
        if(r.cursor>0&&excess>0){int n=Math.min(excess,r.cursor);setCursor(p,cursor,n,r.mode);excess-=n;r.removed+=n;}
        for(int slot=35;slot>=0&&excess>0;slot--){
            ItemStack stack=inv.getItem(slot);if(!totem(stack))continue;
            int n=Math.min(excess,stack.getAmount());setSlot(p,inv,slot,stack,n,r.mode);excess-=n;r.removed+=n;
        }
        if(excess>0&&r.offhand>0){int n=Math.min(excess,r.offhand);setOffhand(p,off,n,r.mode);excess-=n;r.removed+=n;}
        if(r.removed>0){
            removedTotal=addSafe(removedTotal,r.removed);plugin.getConfig().set(ROOT+"total-removed",removedTotal);
            long now=System.currentTimeMillis(),last=notices.getOrDefault(p.getUniqueId(),0L);
            if(forceNotice||now-last>=1000L){notices.put(p.getUniqueId(),now);notify(p,r);}
        }
        return r;
    }
    private void setCursor(Player p,ItemStack original,int n,String mode){
        if(n>=original.getAmount())p.setItemOnCursor(null);else{ItemStack k=original.clone();k.setAmount(original.getAmount()-n);p.setItemOnCursor(k);}drop(p,original,n,mode);
    }
    private void setSlot(Player p,PlayerInventory inv,int slot,ItemStack original,int n,String mode){
        if(n>=original.getAmount())inv.setItem(slot,null);else{ItemStack k=original.clone();k.setAmount(original.getAmount()-n);inv.setItem(slot,k);}drop(p,original,n,mode);
    }
    private void setOffhand(Player p,ItemStack original,int n,String mode){
        if(n>=original.getAmount())p.getInventory().setItemInOffHand(null);else{ItemStack k=original.clone();k.setAmount(original.getAmount()-n);p.getInventory().setItemInOffHand(k);}drop(p,original,n,mode);
    }
    private void drop(Player p,ItemStack original,int n,String mode){
        if(!"drop".equals(mode)||n<=0)return;ItemStack item=original.clone();item.setAmount(n);p.getWorld().dropItemNaturally(p.getLocation(),item);
    }
    private void notify(Player p,Report r){
        send(p,"§cLimite de §f"+r.limit+" §ctotem(ns) atingido: §f"+r.removed+" §cexcedente(s) "+("drop".equals(r.mode)?"solto(s).":"removido(s)."));
        if(!plugin.getConfig().getBoolean(ROOT+"fx-enabled",true))return;
        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.5f,.65f);
        p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,p.getLocation().add(0,1,0),14,.35,.9,.35,.12);
    }
    private void send(CommandSender s,String m){s.sendMessage(plugin.prefix()+plugin.visuals.font("§8» "+m));}
    void enforce(Player p){if(p!=null&&p.isOnline())enforceNow(p,false);}
    void enforceAll(){for(Player p:Bukkit.getOnlinePlayers())enforce(p);}
    private void schedule(Player p){if(p!=null)Bukkit.getScheduler().runTask(plugin,()->enforce(p));}
    @EventHandler(priority=EventPriority.MONITOR) public void join(PlayerJoinEvent e){schedule(e.getPlayer());}
    @EventHandler(priority=EventPriority.MONITOR) public void respawn(PlayerRespawnEvent e){schedule(e.getPlayer());}
    @EventHandler(priority=EventPriority.MONITOR) public void click(InventoryClickEvent e){if(e.getWhoClicked() instanceof Player p)schedule(p);}
    @EventHandler(priority=EventPriority.MONITOR) public void drag(InventoryDragEvent e){if(e.getWhoClicked() instanceof Player p)schedule(p);}
    @EventHandler(priority=EventPriority.MONITOR) public void close(InventoryCloseEvent e){if(e.getPlayer() instanceof Player p)schedule(p);}
    @EventHandler(priority=EventPriority.MONITOR) public void swap(PlayerSwapHandItemsEvent e){schedule(e.getPlayer());}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void pickup(EntityPickupItemEvent e){
        if(!(e.getEntity() instanceof Player p)||!totem(e.getItem().getItemStack())||!enabled()||bypasses(p)||creative(p))return;
        if(count(p)>=limit(p)){e.setCancelled(true);send(p,"§cVocê já atingiu seu limite de §f"+limit(p)+" §ctotem(ns).");}else schedule(p);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void craft(CraftItemEvent e){
        if(!(e.getWhoClicked() instanceof Player p))return;ItemStack result=e.getRecipe().getResult();
        if(!totem(result)||!enabled()||bypasses(p)||creative(p))return;
        if(count(p)+result.getAmount()>limit(p)){e.setCancelled(true);send(p,"§cA receita excederia seu limite de §f"+limit(p)+" §ctotem(ns).");}else schedule(p);
    }
    private int count(Player p){
        int n=0;for(ItemStack i:p.getInventory().getStorageContents())if(totem(i))n+=i.getAmount();
        ItemStack off=p.getInventory().getItemInOffHand();if(totem(off))n+=off.getAmount();
        ItemStack cursor=p.getItemOnCursor();if(totem(cursor))n+=cursor.getAmount();return n;
    }
    private void reschedule(){
        if(task!=null)task.cancel();int ticks=clamp(plugin.getConfig().getInt(ROOT+"check-period-ticks",10),2,200);
        plugin.getConfig().set(ROOT+"check-period-ticks",ticks);
        task=Bukkit.getScheduler().runTaskTimer(plugin,this::enforceAll,ticks,ticks);
    }
    void shutdown(){if(task!=null)task.cancel();plugin.getConfig().set(ROOT+"total-removed",removedTotal);plugin.saveConfig();}
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        try { execute(sender, args); }
        catch (IllegalArgumentException ex) { send(sender, "§c" + ex.getMessage()); }
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> values;
        if (args.length == 1) values = List.of("help","status","toggle","on","off","set","res","reset","mode","creative","fx","interval","check","player","clear","bypass");
        else values = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "mode" -> List.of("remove","drop");
            case "creative","fx","toggle","on","off","bypass" -> List.of("on","off","status");
            case "interval" -> List.of("2","5","10","20","40");
            case "check","clear","player" -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            default -> List.of();
        };
        String prefix = args[args.length-1].toLowerCase(Locale.ROOT);
        return values.stream().filter(v -> v.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    void execute(CommandSender s,String[] a){
        if(a.length==0){help(s);return;}
        switch(a[0].toLowerCase(Locale.ROOT)){
            case "help"->help(s);case "status"->status(s);case "toggle"->enable(s,!enabled());
            case "on","ativar","ligar"->enable(s,true);case "off","desativar","desligar"->enable(s,false);
            case "set"->{need(a,2,"/tl set <0..2304>");setDefault(s,number(a[1],0,2304));}
            case "res","reset"->reset(s);case "mode"->setMode(s,a);case "creative"->setCreative(s,a);
            case "fx"->setFx(s,a);case "interval"->setInterval(s,a);case "check"->check(s,a);
            case "player"->setPlayer(s,a);case "clear"->clearPlayer(s,a);case "bypass"->bypass(s,a);
            default->{if(a.length==1&&a[0].matches("\\d+"))setDefault(s,number(a[0],0,2304));else throw new IllegalArgumentException("Subcomando inválido. Use /totemlimit help.");}
        }
    }
    private void help(CommandSender s){
        send(s,"§4§lTOTEM LIMITER §8• §fSIMPLESMP");
        send(s,"§c/tl <quantidade> §8— §fLimite global (0–2304).");
        send(s,"§c/tl player <nick> <qtd|clear> §8— §fExceção individual.");
        send(s,"§c/tl check [nick] §8— §fInspecionar e aplicar agora.");
        send(s,"§c/tl status §8— §fEstado, modo, FX e exceções.");
        send(s,"§c/tl res §8— §fRestaurar padrão 1 e limpar exceções.");
        send(s,"§c/tl mode <remove|drop> §8— §fDestino do excesso.");
        send(s,"§c/tl creative <on|off> §8— §fBypass Criativo/Espectador.");
        send(s,"§c/tl fx <on|off> §8— §fSom e partículas.");
        send(s,"§c/tl interval <2..200> §8— §fIntervalo em ticks.");
        send(s,"§c/tl toggle §8— §fPausar/ativar.");
        send(s,"§c/tl bypass <on|off|status> §8— §fBypass exclusivo de OP.");
    }
    private void status(CommandSender s){
        var section=plugin.getConfig().getConfigurationSection(ROOT+"player-limits");int overrides=section==null?0:section.getKeys(false).size();
        send(s,"§4§lTOTEM LIMITER §8• §fPAINEL");
        send(s,"§7Estado: "+(enabled()?"§aATIVO":"§cPAUSADO")+" §8• §7Padrão: §f"+plugin.getConfig().getInt(ROOT+"default-limit",1)+" §8• §7Modo: §f"+mode().toUpperCase(Locale.ROOT));
        send(s,"§7Criativo: "+(plugin.getConfig().getBoolean(ROOT+"creative-bypass",false)?"§aON":"§cOFF")+" §8• §7FX: "+(plugin.getConfig().getBoolean(ROOT+"fx-enabled",true)?"§aON":"§cOFF")+" §8• §7Intervalo: §f"+plugin.getConfig().getInt(ROOT+"check-period-ticks",10));
        send(s,"§7Bypass OP: "+(plugin.getConfig().getBoolean(ROOT+"operator-bypass.enabled",true)?"§aON":"§cOFF")+" §8• §7Exceções: §f"+overrides+" §8• §7Totens tratados: §f"+removedTotal);
    }
    private void setDefault(CommandSender s,int n){plugin.getConfig().set(ROOT+"default-limit",n);plugin.saveConfig();enforceAll();send(s,"§aLimite padrão atualizado para §f"+n+"§a.");}
    private void reset(CommandSender s){plugin.getConfig().set(ROOT+"default-limit",1);plugin.getConfig().set(ROOT+"player-limits",null);plugin.saveConfig();enforceAll();send(s,"§aLimites restaurados: padrão §f1§a e exceções removidas.");}
    private void setMode(CommandSender s,String[] a){need(a,2,"/tl mode <remove|drop>");String v=a[1].toLowerCase(Locale.ROOT);if(!v.equals("remove")&&!v.equals("drop"))throw new IllegalArgumentException("Use remove ou drop.");plugin.getConfig().set(ROOT+"mode",v);plugin.saveConfig();send(s,"§aModo de excesso: §f"+v.toUpperCase(Locale.ROOT)+"§a.");}
    private void setCreative(CommandSender s,String[] a){need(a,2,"/tl creative <on|off>");boolean v=toggle(a[1]);plugin.getConfig().set(ROOT+"creative-bypass",v);plugin.saveConfig();if(!v)enforceAll();send(s,"§aBypass Criativo "+(v?"§aATIVADO":"§cDESATIVADO")+"§a.");}
    private void setFx(CommandSender s,String[] a){need(a,2,"/tl fx <on|off>");boolean v=toggle(a[1]);plugin.getConfig().set(ROOT+"fx-enabled",v);plugin.saveConfig();send(s,"§aEfeitos "+(v?"§aATIVADOS":"§cDESATIVADOS")+"§a.");}
    private void setInterval(CommandSender s,String[] a){need(a,2,"/tl interval <2..200>");int n=number(a[1],2,200);plugin.getConfig().set(ROOT+"check-period-ticks",n);plugin.saveConfig();reschedule();send(s,"§aVarredura definida para §f"+n+" ticks §8(§f"+String.format(Locale.ROOT,"%.2f",n/20.0)+"s§8).");}
    private void check(CommandSender s,String[] a){
        if(a.length==1){if(s instanceof Player p)report(s,p,enforceNow(p,true));else{enforceAll();send(s,"§aVarredura concluída em todos os jogadores online.");}return;}
        Player p=Bukkit.getPlayerExact(a[1]);if(p==null)throw new IllegalArgumentException("Jogador '"+a[1]+"' precisa estar online.");report(s,p,enforceNow(p,true));
    }
    private void report(CommandSender s,Player p,Report r){send(s,"§6"+p.getName()+" §8• §7Limite: §f"+r.limit+" §8("+(r.override?"Exceção":"Padrão")+")"+(r.bypassed?" §a[BYPASS]":""));send(s,"§7Inventário: §f"+r.storage+" §8• §7Off-hand: §f"+r.offhand+" §8• §7Cursor: §f"+r.cursor+" §8• §7Removidos agora: §f"+r.removed);}
    private void setPlayer(CommandSender s,String[] a){
        need(a,3,"/tl player <nick> <quantidade|clear>");String nick=a[1];if(!nick.matches("[A-Za-z0-9_]{3,16}"))throw new IllegalArgumentException("Nick inválido.");
        if(a[2].equalsIgnoreCase("clear")){clearPlayer(s,new String[]{"clear",nick});return;}
        int n=number(a[2],0,2304);Player p=Bukkit.getPlayerExact(nick);String key=p==null?"name-"+nick.toLowerCase(Locale.ROOT):p.getUniqueId().toString();
        plugin.getConfig().set(ROOT+"player-limits."+key,n);plugin.saveConfig();if(p!=null)enforce(p);send(s,"§aLimite de §f"+nick+" §adefinido para §f"+n+"§a.");
    }
    private void clearPlayer(CommandSender s,String[] a){
        need(a,2,"/tl clear <nick>");String nick=a[1];if(!nick.matches("[A-Za-z0-9_]{3,16}"))throw new IllegalArgumentException("Nick inválido.");
        Player p=Bukkit.getPlayerExact(nick);if(p!=null)plugin.getConfig().set(ROOT+"player-limits."+p.getUniqueId(),null);
        plugin.getConfig().set(ROOT+"player-limits.name-"+nick.toLowerCase(Locale.ROOT),null);plugin.saveConfig();if(p!=null)enforce(p);send(s,"§aExceção removida para §f"+nick+"§a.");
    }
    private void enable(CommandSender s,boolean v){plugin.getConfig().set(ROOT+"enabled",v);plugin.saveConfig();if(v)enforceAll();send(s,"§aTotemLimiter "+(v?"§aATIVADO":"§cPAUSADO")+"§a.");}
    private void bypass(CommandSender s,String[] a){
        if(s instanceof Player p&&!p.isOp())throw new IllegalArgumentException("Somente OP pode alterar o bypass exclusivo de operador.");
        need(a,2,"/tl bypass <on|off|status>");
        if(a[1].equalsIgnoreCase("status")){send(s,"§7Bypass OP: "+(plugin.getConfig().getBoolean(ROOT+"operator-bypass.enabled",true)?"§aATIVADO":"§cDESATIVADO"));return;}
        boolean v=toggle(a[1]);plugin.getConfig().set(ROOT+"operator-bypass.enabled",v);plugin.saveConfig();if(!v)enforceAll();send(s,"§aBypass OP "+(v?"§aATIVADO":"§cDESATIVADO")+"§a.");
    }
    private static boolean toggle(String v){return switch(v.toLowerCase(Locale.ROOT)){case "on","true","yes","sim","ligar","ativar"->true;case "off","false","no","nao","não","desligar","desativar"->false;default->throw new IllegalArgumentException("Use on ou off.");};}
    private static int number(String v,int min,int max){try{int n=Integer.parseInt(v);if(n<min||n>max)throw new NumberFormatException();return n;}catch(NumberFormatException e){throw new IllegalArgumentException("Use um inteiro entre "+min+" e "+max+".");}}
    private static void need(String[] a,int n,String usage){if(a.length<n)throw new IllegalArgumentException("Uso: "+usage);}
    private static long addSafe(long a,long b){return b>Long.MAX_VALUE-a?Long.MAX_VALUE:a+b;}
}
