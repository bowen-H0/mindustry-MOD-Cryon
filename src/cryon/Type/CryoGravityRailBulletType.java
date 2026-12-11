package cryon.Type;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.struct.Seq;
import cryon.Features.OrbitalTargeting;
import mindustry.content.Fx;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.*;

/** Instant rail pellets leave non-damaging gravity wells only on actual unit/building impacts. */
public class CryoGravityRailBulletType extends OrbitalRailBulletType{
    public final GravityTrapType gravityTrap = new GravityTrapType();

    @Override public void hitEntity(Bullet b, Hitboxc target, float health){
        super.hitEntity(b, target, health);
        gravityTrap.spawn(b, target.x(), target.y());
    }
    @Override public void hitTile(Bullet b, Building build, float x, float y, float health, boolean direct){
        super.hitTile(b, build, x, y, health, direct);
        if(direct && build.team != b.team) gravityTrap.spawn(b, x, y);
    }

    public static class GravityTrapType extends BulletType{
        public float pullRadius = 64f, pullStrength = 0.55f, mergeRadius = 32f;
        public int maxTrapsPerOwner = 24;
        private final Seq<Bullet> active = new Seq<>();
        public Color color = Color.valueOf("feb380");
        public GravityTrapType(){
            speed = damage = splashDamage = 0f;
            lifetime = 120f;
            collides = collidesTiles = false;
            absorbable = hittable = reflectable = keepVelocity = false;
            despawnHit = false;
            hitEffect = despawnEffect = shootEffect = smokeEffect = Fx.none;
            drawSize = 180f;
        }
        public Bullet spawn(Bullet source, float x, float y){
            active.removeAll(b -> !b.isAdded() || b.type != this);
            int count = 0;
            Bullet oldest = null;
            for(Bullet well : active){
                if(well.owner != source.owner || well.team != source.team) continue;
                count++;
                if(well.within(x, y, mergeRadius)){
                    well.time = 0f;
                    return well;
                }
                if(oldest == null || well.time > oldest.time) oldest = well;
            }
            if(count >= maxTrapsPerOwner && oldest != null){
                oldest.set(x, y);
                oldest.time = 0f;
                oldest.data = new EonPhaseBulletType.GravityWellState();
                return oldest;
            }
            Bullet well = create(source.owner, source.team, x, y, 0f);
            well.data = new EonPhaseBulletType.GravityWellState();
            active.add(well);
            return well;
        }
        @Override public void update(Bullet b){
            OrbitalTargeting.run(() -> EonPhaseBulletType.pull(b, pullRadius, pullStrength, true));
        }
        @Override public void removed(Bullet b){ active.remove(b, true); super.removed(b); }
        @Override public void draw(Bullet b){
            float opacity = Mathf.clamp((b.lifetime - b.time) / 20f);
            Draw.color(color, opacity * 0.75f);
            Lines.stroke(1f);
            Lines.circle(b.x, b.y, pullRadius);
            for(int i = 0; i < 3; i++){
                float radius = 8f + Mathf.mod(44f - b.time * 0.7f + i * 15f, 44f);
                Lines.arc(b.x, b.y, radius, 0.24f, b.time * 2f + i * 120f);
            }
            Draw.color(Color.black, opacity);
            Fill.circle(b.x, b.y, 5f);
            Draw.color(Color.white, color, 0.6f);
            Draw.alpha(opacity);
            Lines.circle(b.x, b.y, 6f);
            Draw.reset();
        }
    }
}
