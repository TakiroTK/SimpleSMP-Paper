package br.com.simplesmp;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/** Optional low-density 3D ornament renderer; never creates persistent entities. */
final class WorldEffectRenderer {
    private final SimpleSmp plugin;
    WorldEffectRenderer(SimpleSmp plugin){this.plugin=plugin;}
    void render(Player player,long tick){
        if(tick%8!=0||!player.isOnline())return;
        Location center=player.getLocation().add(0,1.15,0);
        double phase=(tick%160)*Math.PI/80.0;
        for(int i=0;i<2;i++){
            double angle=phase+i*Math.PI;
            player.spawnParticle(Particle.END_ROD,center.clone().add(Math.cos(angle)*0.48,
                Math.sin(phase*0.5)*0.08,Math.sin(angle)*0.48),1,0,0,0,0);
        }
    }
}
