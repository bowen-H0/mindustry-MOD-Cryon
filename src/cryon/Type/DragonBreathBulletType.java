package cryon.Type;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import mindustry.content.Fx;
import mindustry.content.StatusEffects;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Bullet;

/** Short-lived incendiary pellets for the T5 Aravis mech's paired spread cannons. */
public class DragonBreathBulletType extends BasicBulletType{
    public DragonBreathBulletType(){
        super(8f, 30f);
        lifetime = 43.7f;
        keepVelocity = false;
        width = 7f;
        height = 19f;
        hitSize = 7f;
        collidesAir = true;
        collidesGround = collidesTiles = true;
        collidesTeam = false;
        pierce = pierceBuilding = false;
        pierceCap = -1;
        splashDamage = 9f;
        splashDamageRadius = 14f;
        buildingDamageMultiplier = 1f;
        status = StatusEffects.burning;
        statusDuration = 360f;
        incendChance = 0.35f;
        incendAmount = 2;
        incendSpread = 10f;
        hittable = reflectable = false;
        backColor = trailColor = hitColor = lightColor = Color.valueOf("ff873c");
        frontColor = Color.valueOf("fff2c4");
        trailLength = 7;
        trailWidth = 1.6f;
        trailEffect = Fx.burning;
        trailChance = 0.12f;
        shootEffect = Fx.shootPyraFlame;
        smokeEffect = Fx.shootSmokeDisperse;
        hitEffect = Fx.hitFlameSmall;
        despawnEffect = Fx.none;
        lightRadius = 20f;
        lightOpacity = 0.65f;
    }

    @Override public void draw(Bullet bullet){
        super.draw(bullet);
        Draw.color(backColor, 0.55f * bullet.fout());
        Fill.circle(bullet.x, bullet.y, 3.5f * bullet.fout() + 0.5f);
        Draw.color(frontColor);
        Fill.circle(bullet.x, bullet.y, 1.4f * bullet.fout());
        Draw.reset();
    }
}
