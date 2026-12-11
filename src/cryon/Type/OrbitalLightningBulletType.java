package cryon.Type;

import cryon.Features.OrbitalTargeting;
import mindustry.content.*;
import mindustry.entities.bullet.LightningBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;

/** Native lightning with orbital-aware chain selection and physical damage nodes. */
public class OrbitalLightningBulletType extends LightningBulletType{
    private static class DamageNode extends BulletType implements OrbitalTargetingProjectile{}
    public OrbitalLightningBulletType(){
        lightningType=new DamageNode();
        lightningType.speed=.0001f;lightningType.damage=0;lightningType.lifetime=Fx.lightning.lifetime;
        lightningType.hitEffect=Fx.hitLancer;lightningType.despawnEffect=Fx.none;
        lightningType.status=StatusEffects.shocked;lightningType.statusDuration=10;lightningType.hittable=false;
    }
    @Override public void init(Bullet bullet){OrbitalTargeting.run(()->super.init(bullet));}
}
