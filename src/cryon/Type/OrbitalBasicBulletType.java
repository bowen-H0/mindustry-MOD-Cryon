package cryon.Type;

import cryon.Features.OrbitalTargeting;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Bullet;

/** Native physical round with opt-in orbital collisions, guidance and splash. */
public class OrbitalBasicBulletType extends BasicBulletType implements OrbitalTargetingProjectile{
    @Override public void update(Bullet bullet){OrbitalTargeting.run(()->super.update(bullet));}
    @Override public void createSplashDamage(Bullet bullet,float x,float y){OrbitalTargeting.run(()->super.createSplashDamage(bullet,x,y));}
}
