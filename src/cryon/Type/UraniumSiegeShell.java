package cryon.Type;

import cryon.Features.MapAlliances;
import mindustry.Vars;
import mindustry.content.StatusEffects;
import mindustry.entities.Damage;
import mindustry.entities.Fires;
import mindustry.entities.bullet.ArtilleryBulletType;
import mindustry.gen.Bullet;
import mindustry.world.Tile;

/** Fictional siege warhead: native blast/radiation, followed by bounded ground ignition. */
public class UraniumSiegeShell extends ArtilleryBulletType{
    public float ignitionRadius = 96f;
    public float burnDuration = 600f;

    @Override public void createSplashDamage(Bullet bullet, float x, float y){
        if(bullet.absorbed) return;
        super.createSplashDamage(bullet, x, y);
        if(Vars.net.client() || !Vars.state.rules.fire
            || !Vars.state.rules.hasEnv(mindustry.world.meta.Env.oxygen)) return;
        Damage.status(bullet.team, x, y, ignitionRadius, StatusEffects.burning, burnDuration, false, true);
        // One ignition per 4x4-tile cell; repeated impacts reuse native fire entities.
        int radius = (int)Math.ceil(ignitionRadius / Vars.tilesize);
        int centerX = (int)(x / Vars.tilesize), centerY = (int)(y / Vars.tilesize);
        for(int dx = -radius; dx <= radius; dx += 4){
            for(int dy = -radius; dy <= radius; dy += 4){
                Tile tile = Vars.world.tile(centerX + dx, centerY + dy);
                if(tile == null || tile.floor().isLiquid || !tile.within(x, y, ignitionRadius)) continue;
                if(tile.build != null && MapAlliances.allied(tile.build.team, bullet.team)) continue;
                Fires.create(tile);
            }
        }
    }
}
