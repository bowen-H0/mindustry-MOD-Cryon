package cryon.Content;

import cryon.Features.CryonContent;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.UnitTypes;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.effect.ExplosionEffect;
import mindustry.gen.PayloadUnit;
import mindustry.type.ItemStack;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.blocks.units.UnitFactory;

/** A small Quad-style bomber, fitted to the supplied 64px body rather than a scaled vanilla sprite. */
public final class MiniQuad{
    public static UnitType miniQuad;
    private MiniQuad(){}

    public static void load(){
        UnitType quad = UnitTypes.quad;
        miniQuad = new UnitType("mini-quad");
        miniQuad.constructor = PayloadUnit::create;
        miniQuad.flying = true;
        miniQuad.lowAltitude = false;
        miniQuad.health = 1200f;
        miniQuad.armor = 3f;
        miniQuad.speed = 2.2f;
        miniQuad.accel = 0.07f;
        miniQuad.drag = 0.035f;
        miniQuad.rotateSpeed = 4f;
        miniQuad.hitSize = 12f;
        miniQuad.engineOffset = 5.5f;
        miniQuad.engineSize = 2.3f;
        miniQuad.drawCell = false;
        miniQuad.outlineColor = quad.outlineColor.cpy();
        miniQuad.targetAir = false;
        miniQuad.targetGround = true;
        miniQuad.faceTarget = false;
        miniQuad.circleTarget = true;
        miniQuad.autoDropBombs = true;
        miniQuad.circleTargetRadius = 32f;
        miniQuad.range = 100f;
        miniQuad.targetFlags = quad.targetFlags.clone();
        miniQuad.loopSound = quad.loopSound;
        miniQuad.payloadCapacity = 64f;
        miniQuad.itemCapacity = 30;
        miniQuad.buildSpeed = 0.6f;
        miniQuad.buildBeamOffset = 7f;

        Weapon weapon = quad.weapons.first().copy();
        weapon.reload = 65f;
        weapon.x = weapon.y = 0f;
        weapon.mirror = false;
        weapon.shootY = 0f;
        BasicBulletType bomb = (BasicBulletType)weapon.bullet.copy();
        bomb.width = bomb.height = 12f;
        bomb.maxRange = 16f;
        bomb.lifetime = 50f;
        bomb.splashDamage = 80f;
        bomb.splashDamageRadius = 28f;
        bomb.damage = 56f;
        bomb.healPercent = 5f;
        bomb.hitShake = 1f;
        bomb.hitSoundVolume = 0.55f;
        ExplosionEffect explosion = new ExplosionEffect();
        explosion.lifetime = 28f;
        explosion.waveRad = 28f;
        explosion.waveLife = 12f;
        explosion.waveStroke = 2f;
        explosion.smokes = 5;
        explosion.smokeRad = 15f;
        explosion.smokeSize = 3f;
        explosion.sparks = 7;
        explosion.sparkRad = 23f;
        explosion.sparkLen = 3f;
        explosion.waveColor = bomb.backColor.cpy();
        explosion.sparkColor = bomb.backColor.cpy();
        bomb.hitEffect = Fx.none;
        bomb.despawnEffect = explosion;
        weapon.bullet = bomb;
        miniQuad.weapons.add(weapon);
    }

    public static void configureProduction(){
        UnitFactory factory = (UnitFactory)CryonContent.block("unit-projector");
        if(factory.plans.contains(plan -> plan.unit == miniQuad)) return;
        factory.plans.add(new UnitFactory.UnitPlan(miniQuad, 3600f, ItemStack.with(
                CryonItems.aluminum, 70, CryonItems.magnesium, 40, Items.titanium, 50,
                Items.silicon, 75, Items.graphite, 20)));
        factory.initCapacities();
    }
}
