package cryon.Content;

import arc.graphics.Color;
import arc.math.geom.Rect;
import arc.struct.ObjectMap;
import cryon.Fx.SiegeTankFx;
import mindustry.content.Fx;
import mindustry.content.Blocks;
import mindustry.world.blocks.defense.turrets.PowerTurret;
import mindustry.content.UnitTypes;
import mindustry.entities.bullet.*;
import mindustry.entities.effect.ExplosionEffect;
import mindustry.entities.effect.MultiEffect;
import mindustry.entities.pattern.ShootBarrel;
import mindustry.entities.part.RegionPart;
import mindustry.entities.part.DrawPart.PartProgress;
import mindustry.gen.*;
import mindustry.graphics.Layer;
import mindustry.type.*;
import mindustry.type.unit.MissileUnitType;
import mindustry.world.meta.BlockFlag;
import mindustry.world.meta.Env;

/** A five-tier siege line. Upgrade routes are reserved for future production buildings. */
public final class AravisSiegeTanks{
    public static UnitType abrade, rattle, usurp, deter, overbear;
    public static final ObjectMap<UnitType, UnitType> upgrades = new ObjectMap<>();
    public static UnitType[] tiers;
    private static final Color shellColor = Color.valueOf("d5aa72");

    public static void load(){
        abrade = tank("abrade", 360f, 3f, 1.05f, 12f, 48, 144f, 0.3f);
        gun(abrade, shell(5f, 32f, 144f, 1.65f), 55f);

        rattle = tank("rattle", 600f, 5f, 0.86f, 17f, 68, 104f, 0.6f);
        // Retain Collaris's fragment behavior with a distinct, compact orange energy effect.
        BasicBulletType energy = (BasicBulletType)UnitTypes.collaris.weapons.first().bullet.copy();
        energy.damage = 135f;
        energy.speed = 5.5f;
        energy.lifetime = rattle.range / energy.speed;
        energy.rangeOverride = rattle.range;
        energy.collidesAir = false;
        energy.keepVelocity = false;
        energy.buildingDamageMultiplier = 1.4f;
        energy.splashDamage = 32f;
        energy.splashDamageRadius = 18f;
        energy.fragBullets = 4;
        energy.width = 6f;
        energy.height = 9f;
        energy.trailWidth = 1.2f;
        energy.trailLength = 6;
        energy.despawnShake = 0.2f;
        Color energyColor = Color.valueOf("f5a45d");
        energy.backColor = energy.hitColor = energy.trailColor = energy.lightColor = energyColor;
        energy.frontColor = Color.valueOf("fff1cf");
        energy.lightRadius = 14f;
        energy.lightOpacity = 0.45f;
        energy.shootEffect = SiegeTankFx.muzzle(energyColor, 0.65f);
        energy.smokeEffect = energy.trailEffect = Fx.none;
        energy.hitEffect = new MultiEffect(energyImpact(energyColor, 8f, 16f, 5), SiegeTankFx.impact(energyColor, 0.6f));
        energy.despawnEffect = Fx.none;
        energy.hitSound = Sounds.explosion;
        energy.hitSoundVolume = 0.45f;
        energy.hitSoundPitch = 1.35f;
        energy.hitShake = 0.7f;
        energy.despawnSound = Sounds.none;
        energy.fragBullet = energy.fragBullet.copy();
        energy.fragBullet.damage = 13f;
        energy.fragBullet.splashDamage = 3f;
        energy.fragBullet.splashDamageRadius = 6f;
        energy.fragBullet.lifetime = 6f;
        energy.fragBullet.rangeOverride = 33f;
        energy.fragBullet.buildingDamageMultiplier = 1.4f;
        BasicBulletType energyFragment = (BasicBulletType)energy.fragBullet;
        energyFragment.width = 3f;
        energyFragment.height = 5f;
        energyFragment.backColor = energyFragment.hitColor = energyFragment.trailColor = energyFragment.lightColor = energyColor;
        energyFragment.frontColor = energy.frontColor;
        energyFragment.trailWidth = 0.65f;
        energyFragment.trailLength = 3;
        energyFragment.lightRadius = 6f;
        energyFragment.lightOpacity = 0.35f;
        energyFragment.shootEffect = energyFragment.smokeEffect = energyFragment.trailEffect = Fx.none;
        energyFragment.hitEffect = energyFragment.despawnEffect = energyImpact(energyColor, 3f, 10f, 3);
        energyFragment.hitSound = energyFragment.despawnSound = Sounds.none;
        Weapon energyGun = gun(rattle, energy, 90f);
        energyGun.shootSound = Sounds.shootLaser;
        energyGun.recoil = 1.6f;
        energyGun.recoilTime = 10f;
        energyGun.cooldownTime = 24f;
        energyGun.shake = 0.5f;

        usurp = tank("usurp", 2200f, 10f, 0.68f, 23f, 92, 368f, 1.2f);
        Weapon missileRack = gun(usurp, missile("aravis-usurp-missile", 4.8f, 28f, 6f, 368f, 1.35f, 10f, 70f), 95f);
        missileRack.shoot.shots = 2;
        missileRack.shoot.shotDelay = 10f;
        missileRack.shootSound = Sounds.shootMissileLarge;
        missileRack.shootSoundVolume = 0.65f;
        missileRack.recoil = 0.9f;
        missileRack.shake = 0.25f;

        deter = tank("deter", 6800f, 15f, 0.53f, 31f, 124, 276f, 2.6f);
        ArtilleryBulletType heavy = artillery(4.5f, 260f, 110f, 30f, 276f, 1.9f);
        deter.targetAir = true;
        heavy.collides = true;
        heavy.collidesAir = heavy.collidesGround = true;
        heavy.splashDamage = 520f;
        heavy.splashDamageRadius = 44f;
        heavy.lightning = 4;
        heavy.lightningDamage = 32f;
        heavy.lightningLength = 9;
        heavy.lightningLengthRand = 4;
        heavy.lightningColor = Color.valueOf("ffb56b");
        heavy.hitColor = heavy.lightningColor;
        heavy.hitEffect = new MultiEffect(heavy.hitEffect, Fx.hitLancer);
        Weapon twins = gun(deter, heavy, 150f);
        ShootBarrel barrels = new ShootBarrel();
        barrels.barrels = new float[]{-4f, 0f, 0f, 4f, 0f, 0f};
        barrels.shots = 2;
        barrels.shotDelay = 8f;
        twins.shoot = barrels;
        twins.recoil = 4.5f;
        twins.recoilTime = 18f;
        twins.cooldownTime = 40f;
        twins.shake = 2f;
        twins.soundPitchMin = 0.85f;
        twins.soundPitchMax = 0.95f;

        overbear = tank("overbear", 15000f, 20f, 0.4f, 42f, 168, 552f, 5f);
        Weapon siegeGun = gun(overbear, missile("aravis-overbear-missile", 5.2f, 18f, 4f, 552f, 1.2f, 14f, 100f), 130f);
        overbear.targetAir = true;
        siegeGun.bullet.collidesAir = true;
        siegeGun.bullet.spawnUnit.targetAir = true;
        siegeGun.bullet.spawnUnit.controller = ignored -> new cryon.Type.DualTargetMissileAI();
        // Keep Afflict's submunitions with a reduced-damage, shielded missile warhead.
        BulletType afflict = ((PowerTurret)Blocks.afflict).shootType;
        BulletType warhead = siegeGun.bullet.spawnUnit.weapons.first().bullet;
        warhead.collidesAir = true;
        warhead.splashDamage = 60f;
        warhead.splashDamageRadius = 32f;
        warhead.fragBullets = afflict.fragBullets;
        warhead.fragBullet = afflict.fragBullet.copy();
        warhead.fragBullet.collidesAir = true;
        warhead.fragBullet.collidesGround = true;
        warhead.fragBullet.buildingDamageMultiplier = warhead.buildingDamageMultiplier;
        warhead.fragBullet.hitColor = warhead.fragBullet.trailColor = warhead.fragBullet.lightColor = shellColor;
        if(warhead.fragBullet instanceof BasicBulletType fragment){
            fragment.backColor = shellColor;
            fragment.frontColor = Color.white;
        }
        warhead.fragRandomSpread = 0f;
        warhead.fragSpread = 360f / Math.max(1, warhead.fragBullets);
        warhead.fragVelocityMin = afflict.fragVelocityMin;
        warhead.fragVelocityMax = afflict.fragVelocityMax;
        warhead.fragLifeMin = afflict.fragLifeMin;
        warhead.fragLifeMax = afflict.fragLifeMax;
        warhead.shootEffect = SiegeTankFx.impact(shellColor, 1.4f);
        warhead.hitShake = 1.5f;
        siegeGun.bullet.spawnUnit.weapons.first().shootOnDeathEffect = warhead.shootEffect;
        siegeGun.bullet.spawnUnit.abilities.add(new mindustry.entities.abilities.ForceFieldAbility(20f, 0.5f, 180f, 300f));
        siegeGun.shoot.shots = 3;
        siegeGun.shoot.shotDelay = 12f;
        siegeGun.shootSound = Sounds.shootMissileLarge;
        siegeGun.shootSoundVolume = 0.75f;
        siegeGun.recoil = 1.5f;
        siegeGun.shake = 0.5f;
        Weapon escorts = new Weapon(overbear.name + "-aux");
        escorts.x = 13f;
        escorts.y = -5f;
        escorts.mirror = true;
        escorts.rotate = true;
        escorts.rotateSpeed = 3f;
        escorts.reload = 60f;
        escorts.shootY = 5.5f;
        escorts.shootCone = 8f;
        escorts.bullet = shell(6f, 12f, 147.2f, 1.2f);
        escorts.bullet.collidesAir = true;
        escorts.shootSound = Sounds.shoot;
        overbear.weapons.add(escorts);

        tiers = new UnitType[]{abrade, rattle, usurp, deter, overbear};
        upgrades.clear();
        for(int i = 0; i < tiers.length - 1; i++) upgrades.put(tiers[i], tiers[i + 1]);
    }

    private static UnitType tank(String name, float health, float armor, float speed,
                                 float hitSize, int pixels, float range, float crushDamage){
        UnitType unit = new UnitType("aravis-" + name);
        unit.constructor = TankUnit::create;
        unit.health = health;
        unit.armor = armor;
        unit.speed = speed;
        unit.hitSize = hitSize;
        unit.range = range;
        unit.rotateSpeed = Math.max(1.1f, 3.5f - hitSize * 0.05f);
        unit.accel = 0.045f;
        unit.drag = 0.08f;
        unit.omniMovement = false;
        unit.rotateMoveFirst = true;
        unit.targetAir = false;
        unit.targetGround = true;
        unit.envEnabled |= Env.scorching;
        unit.envDisabled &= ~Env.scorching;
        unit.targetFlags = new BlockFlag[]{BlockFlag.turret, BlockFlag.reactor, BlockFlag.core, null};
        unit.outlineColor = Color.valueOf("282333");
        unit.treadRects = new Rect[]{new Rect(-pixels * 0.44f, -pixels * 0.34f,
            pixels * 0.18f, pixels * 0.68f)};
        unit.treadFrames = 4;
        unit.crushDamage = crushDamage;
        unit.crushFragile = true;
        return unit;
    }

    private static BasicBulletType shell(float speed, float damage, float range, float buildingBonus){
        BasicBulletType bullet = new BasicBulletType(speed, damage);
        bullet.lifetime = range / speed;
        bullet.rangeOverride = range;
        bullet.width = 7f;
        bullet.height = 13f;
        bullet.collidesAir = false;
        bullet.buildingDamageMultiplier = buildingBonus;
        bullet.keepVelocity = false;
        bullet.backColor = bullet.trailColor = shellColor;
        bullet.frontColor = Color.white;
        bullet.trailLength = 5;
        bullet.trailWidth = 1.5f;
        float strength = Math.max(0.35f, Math.min(1f, damage / 50f));
        bullet.shootEffect = SiegeTankFx.muzzle(shellColor, strength);
        bullet.hitEffect = SiegeTankFx.impact(shellColor, strength);
        bullet.despawnEffect = Fx.none;
        bullet.hitSound = Sounds.explosion;
        bullet.hitSoundVolume = 0.25f + 0.2f * strength;
        bullet.hitSoundPitch = 1.2f;
        bullet.hitShake = 0.45f * strength;
        return bullet;
    }

    private static ArtilleryBulletType artillery(float speed, float damage, float splash,
                                                 float radius, float range, float buildingBonus){
        // Arcing artillery resolves its damage through the landing explosion.
        ArtilleryBulletType bullet = new ArtilleryBulletType(speed, 0f);
        bullet.lifetime = range / speed;
        bullet.rangeOverride = range;
        bullet.width = 12f;
        bullet.height = 18f;
        bullet.collidesAir = false;
        bullet.splashDamage = damage + splash;
        bullet.splashDamageRadius = radius;
        bullet.buildingDamageMultiplier = buildingBonus;
        bullet.keepVelocity = false;
        bullet.backColor = bullet.trailColor = shellColor;
        bullet.frontColor = Color.white;
        bullet.trailLength = 12;
        bullet.trailWidth = 2.5f;
        bullet.hitEffect = new MultiEffect(Fx.blastExplosion, SiegeTankFx.impact(shellColor, 1.4f));
        bullet.despawnEffect = Fx.none;
        bullet.despawnSound = Sounds.explosionDull;
        bullet.hitShake = 1.8f;
        bullet.shootEffect = SiegeTankFx.muzzle(shellColor, 1.3f);
        return bullet;
    }

    private static BulletType missile(String name, float speed, float damage, float splash,
                                      float range, float buildingBonus, float hitSize, float health){
        // Disrupt-style independent, interceptable missile using native MissileAI.
        MissileUnitType missile = new MissileUnitType(name);
        missile.speed = speed;
        missile.lifetime = range / speed;
        missile.hitSize = hitSize;
        missile.health = health;
        missile.homingDelay = 10f;
        missile.rotateSpeed = 2.5f;
        missile.targetAir = false;
        missile.lowAltitude = true;
        missile.maxRange = 5f;
        missile.engineColor = missile.trailColor = shellColor;
        missile.engineSize = hitSize * 0.25f;
        missile.engineOffset = hitSize * 0.8f;
        missile.engineLayer = Layer.effect;
        missile.trailLength = 14;
        missile.loopSoundVolume = 0.1f;
        missile.deathSound = Sounds.explosion;
        missile.deathExplosionEffect = Fx.none;
        missile.deathShake = 0.5f;
        RegionPart fins = new RegionPart("-fin");
        fins.mirror = true;
        fins.under = true;
        fins.progress = PartProgress.life;
        fins.x = hitSize * 0.25f;
        fins.y = -hitSize * 0.45f;
        fins.rotation = -6f;
        fins.moveRot = 32f;
        fins.moveY = 1.5f;
        missile.parts.add(fins);

        Weapon warhead = new Weapon();
        warhead.x = warhead.y = warhead.shootY = 0f;
        warhead.mirror = false;
        warhead.shootCone = 360f;
        warhead.reload = 1f;
        warhead.shootOnDeath = true;
        warhead.shootOnDeathEffect = Fx.none;
        warhead.shootSound = Sounds.none;
        ExplosionBulletType explosion = new ExplosionBulletType(damage + splash, 10f);
        explosion.collidesAir = false;
        explosion.buildingDamageMultiplier = buildingBonus;
        explosion.shootEffect = SiegeTankFx.impact(shellColor, 0.7f);
        explosion.hitEffect = explosion.despawnEffect = Fx.none;
        explosion.hitShake = 0.25f;
        warhead.bullet = explosion;
        warhead.shootOnDeathEffect = explosion.shootEffect;
        missile.weapons.add(warhead);

        BulletType launch = new BulletType(0f, 0f);
        launch.rangeOverride = range;
        launch.keepVelocity = false;
        launch.collidesAir = false;
        launch.hitColor = shellColor;
        launch.shootEffect = new MultiEffect(Fx.sparkShoot, Fx.shootSmokeMissile);
        launch.smokeEffect = Fx.none;
        launch.spawnUnit = missile;
        return launch;
    }

    private static ExplosionEffect energyImpact(Color color, float radius, float life, int sparks){
        ExplosionEffect effect = new ExplosionEffect();
        effect.waveColor = effect.sparkColor = color;
        effect.lifetime = life;
        effect.waveLife = life * 0.4f;
        effect.waveRad = effect.sparkRad = radius;
        effect.waveRadBase = 0.5f;
        effect.waveStroke = 1f;
        effect.sparkLen = 2f;
        effect.sparkStroke = 0.8f;
        effect.sparks = sparks;
        effect.smokes = 0;
        effect.smokeSize = effect.smokeSizeBase = 0f;
        return effect;
    }

    private static Weapon gun(UnitType unit, BulletType bullet, float reload){
        Weapon gun = new Weapon(unit.name + "-weapon");
        // Weapon defaults to x=5 for mirrored side guns; these are central turrets.
        gun.x = 0f;
        gun.y = 0f;
        gun.mirror = false;
        gun.rotate = true;
        gun.rotateSpeed = 2.5f;
        gun.shootCone = 5f;
        gun.reload = reload;
        gun.shootY = unit.hitSize * 0.47f;
        gun.recoil = 2.5f;
        gun.recoilTime = 12f;
        gun.cooldownTime = 30f;
        gun.shake = 0.65f;
        gun.bullet = bullet;
        gun.shootSound = Sounds.shootArtillery;
        unit.weapons.add(gun);
        return gun;
    }
}
