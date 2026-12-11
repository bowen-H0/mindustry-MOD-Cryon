package cryon.Type;

import arc.graphics.g2d.*;
import arc.math.Angles;
import cryon.Fx.GammaRayFx;
import mindustry.entities.Effect;
import mindustry.gen.*;

/** Long-range instant gamma ray with the strongest compact spatial prison. */
public class GammaRailBulletType extends OrbitalRailBulletType{
    public float prisonRadius = 72f, prisonDuration = 120f, prisonForce = 0.65f;
    public final GammaPrisonTrapType prison = new GammaPrisonTrapType();
    public GammaRailBulletType(){
        hitColor = trailColor = GammaRayFx.green;
        shootEffect = GammaRayFx.shoot;
        hitEffect = pierceEffect = GammaRayFx.hit;
        despawnEffect = mindustry.content.Fx.none;
        pointEffect = new Effect(16f, e -> {
            Draw.color(GammaRayFx.green, e.fout());
            Lines.stroke(1.5f * e.fout());
            Lines.lineAngleCenter(e.x, e.y, e.rotation, 20f);
            Draw.reset();
        });
        pointEffectSpace = 16f;
    }
    @Override public void init(){ super.init(); prison.configure(prisonRadius, prisonDuration, prisonForce); }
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
}
