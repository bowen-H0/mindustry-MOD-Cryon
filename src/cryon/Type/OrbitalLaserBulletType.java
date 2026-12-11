package cryon.Type;

import cryon.Features.OrbitalTargeting;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.gen.Bullet;

/** Native instantaneous laser including orbital units along its beam. */
public class OrbitalLaserBulletType extends LaserBulletType{
    @Override public void init(Bullet bullet){OrbitalTargeting.run(()->super.init(bullet));}
}
