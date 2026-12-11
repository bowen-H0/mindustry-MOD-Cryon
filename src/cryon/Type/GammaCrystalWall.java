package cryon.Type;

import arc.graphics.Color;
import arc.util.Time;
import mindustry.Vars;
import mindustry.entities.Units;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.world.blocks.defense.Wall;

/** Crystal walls discharge a green beam toward the attacker, with a shared retaliation cooldown. */
public class GammaCrystalWall extends Wall{
    public float retaliationReload = 20f;
    public LaserBulletType retaliation;
    public GammaCrystalWall(String name, int footprint){
        super(name);
        size = footprint;
        health = 1200 * footprint * footprint;
        flashHit = true;
        flashColor = Color.valueOf("80e8b1");
        retaliation = new LaserBulletType(footprint == 1 ? 30f : 60f);
        retaliation.length = footprint == 1 ? 120f : 160f;
        retaliation.width = footprint == 1 ? 10f : 14f;
        retaliation.lifetime = 12f;
        retaliation.colors = new Color[]{Color.valueOf("37a96c66"), Color.valueOf("58e894"), Color.white};
        retaliation.lightColor = Color.valueOf("58e894");
        buildType = GammaCrystalWallBuild::new;
    }
    public class GammaCrystalWallBuild extends WallBuild{
        private float nextRetaliation;
        private boolean bulletDamage;
        public void retaliate(float angle){
            if(Vars.net.client() || !isValid() || Time.time < nextRetaliation) return;
            // Set before creating the instant beam to bound wall-to-wall reaction chains.
            nextRetaliation = Time.time + retaliationReload;
            retaliation.create(this, team, x, y, angle);
        }
        @Override public void damage(Bullet bullet, Team source, float amount){
            if(bullet != null && source != null && source != team && amount > 0f){
                float angle = bullet.owner instanceof Posc ? angleTo((Posc)bullet.owner) : bullet.rotation() + 180f;
                retaliate(angle);
            }
            boolean previous = bulletDamage;
            bulletDamage = true;
            try{ super.damage(bullet, source, amount); }
            finally{ bulletDamage = previous; }
        }
        @Override public void damage(Team source, float amount){
            if(!bulletDamage && source != null && source != team && amount > 0f){
                var target = Units.closestTarget(team, x, y, retaliation.length);
                if(target != null) retaliate(angleTo(target));
            }
            super.damage(source, amount);
        }
    }
}
