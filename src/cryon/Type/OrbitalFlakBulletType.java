package cryon.Type;

import cryon.Features.OrbitalTargeting;
import arc.math.Mathf;
import mindustry.entities.bullet.FlakBulletType;
import mindustry.gen.Bullet;

/** Native flak with orbital proximity detection, guidance, collisions and splash. */
public class OrbitalFlakBulletType extends FlakBulletType implements OrbitalTargetingProjectile{
    @Override public void update(Bullet bullet){OrbitalTargeting.run(()->super.update(bullet));}
    @Override public void updateBulletInterval(Bullet bullet){
        // Native interval bullets and the flak fuse both use timer 2; keep the arc clock separate.
        if(intervalBullet!=null&&bullet.time>=intervalDelay&&bullet.timer.get(3,bulletInterval)){
            float angle=bullet.rotation();
            for(int i=0;i<intervalBullets;i++)intervalBullet.create(bullet,bullet.x,bullet.y,
                angle+Mathf.range(intervalRandomSpread)+intervalAngle+(i-(intervalBullets-1f)/2f)*intervalSpread);
        }
    }
    @Override public void createSplashDamage(Bullet bullet,float x,float y){OrbitalTargeting.run(()->super.createSplashDamage(bullet,x,y));}
}
