package cryon.Type;

import arc.graphics.g2d.*;
import arc.math.Angles;
import cryon.Features.OrbitalTargeting;
import cryon.Fx.GammaRayFx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.*;

/** Fast radiation streak carrying a small spatial prison on actual impact. */
public class GammaRayBulletType extends BasicBulletType implements OrbitalTargetingProjectile{
    public float prisonRadius = 36f, prisonDuration = 45f, prisonForce = 0.25f;
    public final GammaPrisonTrapType prison = new GammaPrisonTrapType();
    public GammaRayBulletType(){
        backColor = trailColor = hitColor = GammaRayFx.green;
        frontColor = GammaRayFx.pale;
        shootEffect = GammaRayFx.shoot;
        hitEffect = GammaRayFx.hit;
        despawnEffect = mindustry.content.Fx.none;
        trailLength = 12;
        trailWidth = 1.4f;
        width = 5f;
        height = 25f;
    }
    @Override public void init(){ super.init(); prison.configure(prisonRadius, prisonDuration, prisonForce); }
    @Override public void update(Bullet b){ OrbitalTargeting.run(() -> super.update(b)); }
    @Override public void hitEntity(Bullet b, Hitboxc target, float health){
        super.hitEntity(b, target, health);
        Bullet well = prison.spawn(b, target.x(), target.y());
        if(target instanceof Unit unit)
            ((EonPhaseBulletType.GravityWellState)well.data).captured.addUnique(unit);
    }
    @Override public void hitTile(Bullet b, Building build, float x, float y, float health, boolean direct){
        super.hitTile(b, build, x, y, health, direct);
        if(direct && build.team != b.team) prison.spawn(b, x, y);
    }
    @Override public void draw(Bullet b){
        super.draw(b);
        Draw.color(GammaRayFx.green);
        Lines.stroke(1.2f);
        for(int side = -1; side <= 1; side += 2){
            float x = b.x + Angles.trnsx(b.rotation() + 90f, side * 3f);
            float y = b.y + Angles.trnsy(b.rotation() + 90f, side * 3f);
            Lines.lineAngle(x, y, b.rotation() + 180f, 10f + height * 0.45f);
        }
        Draw.color(GammaRayFx.pale);
        Lines.stroke(0.8f);
        Lines.lineAngleCenter(b.x, b.y, b.rotation(), height * 1.5f);
        Draw.reset();
    }
}
