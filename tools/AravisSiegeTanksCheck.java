import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import arc.util.io.*;
import java.io.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.ai.UnitCommand;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.abilities.MoveEffectAbility;
import mindustry.game.Team;
import mindustry.game.Objectives;
import mindustry.game.Saves;
import mindustry.ctype.UnlockableContent;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.Tile;
import mindustry.world.blocks.payloads.UnitPayload;
import mindustry.world.blocks.units.UnitFactory;

/** Packaged manufacture, combat layers, native hover movement, transport commands and serialization. */
public class AravisSiegeTanksCheck{
    static UnitType unit(String name){return Vars.content.unit("cryon-aravis-"+name);}
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void tick(Building build,int count){for(int i=0;i<count;i++){Time.time++;Time.delta=1f;build.updateConsumption();build.updateTile();}}
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team:new Team[]{Team.sharded,Team.crux}){
            team.data().tree().clear();
            for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);
        }
    }
    public static void main(String[] args){try{run();System.exit(0);}catch(Throwable error){error.printStackTrace();System.exit(1);}}
    static void run() throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi(Files.createTempDirectory("cryon-aravis-rts-").toFile()));
        Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(mod!=null&&!mod.hasContentErrors(),"Packaged content errors");
        ClassLoader loader=mod.main.getClass().getClassLoader();
        for(UnitType type:Vars.content.units())type.uiIcon=new arc.graphics.g2d.TextureRegion();
        loader.loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        Class<?> traits=loader.loadClass("cryon.Features.PlanetTraits");
        traits.getMethod("configure").invoke(null);
        StatusEffect heat=(StatusEffect)loader.loadClass("cryon.Content.PlanetEnvironmentStatuses").getField("heatStress").get(null);
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(120,120,tiles -> {
            tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());
        });
        Time.delta=1f;
        String[] names={"abrade","rattle","usurp","deter","overbear"};
        var upgrades=(arc.struct.ObjectMap<UnitType,UnitType>)loader.loadClass("cryon.Content.AravisSiegeTanks").getField("upgrades").get(null);
        check(upgrades.size==4,"expected four upgrade routes");
        float lastHealth=0,lastArmor=0;
        for(int i=0;i<names.length;i++){
            UnitType type=unit(names[i]);
            check(type!=null && type.constructor.get() instanceof Tankc,"not a tank " + names[i]);
            check(!type.flying && !type.omniMovement && type.targetGround && type.targetAir==(i>=3),"wrong movement/targeting");
            check(type.techNode!=null && type.techNode.parent.content.name.equals("cryon-aravis-siege-factory-"+(i+1)),"incorrect tier research chain");
            check(type.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"wrong planet");
            check(type.health>lastHealth && type.armor>lastArmor,"durability tiers do not progress");
            if(i<4){
                UnitType mech=Vars.content.unit("cryon-"+new String[]{"jaspis","obsidianum","nitrum","hematites"}[i]);
                check(type.health<mech.health && type.armor<mech.armor,"siege tank is not more fragile than same-tier mech");
            }
            check(type.targetFlags[0]==mindustry.world.meta.BlockFlag.turret,"missing siege targeting");
            if(i<4)check(upgrades.get(type)==unit(names[i+1]),"wrong upgrade route");
            else check(upgrades.get(type)==null,"T5 unexpectedly upgrades");
            Unit tank=type.create(Team.sharded);tank.set(300,480);tank.add();
            check(type.supportsEnv(mindustry.world.meta.Env.terrestrial|mindustry.world.meta.Env.scorching)
                && type.immunities.contains(heat),"tank cannot tolerate environmental heat");
            Vars.state.rules.tags.put("cryon-environment-heat","true");
            traits.getMethod("apply",Unit.class,mindustry.game.Rules.class).invoke(null,tank,Vars.state.rules);
            check(!tank.hasEffect(heat),"environmental heat penalized siege tank");
            tank.apply(StatusEffects.burning,60f);
            check(tank.hasEffect(StatusEffects.burning) && !type.immunities.contains(StatusEffects.melting),
                "environment adaptation incorrectly grants fire/melting immunity");
            tank.unapply(StatusEffects.burning);
            check(tank.mounts.length>0,"missing weapon mounts");
            check(tank.mounts[0].weapon.x==0f && tank.mounts[0].weapon.y==0f,
                "main turret is not mounted at the hull center: " + names[i]);
            BulletType shell=type.weapons.first().bullet;
            BulletType payload=payload(shell);
            check(payload.collidesAir==(i>=3) && payload.buildingDamageMultiplier>1f,"missing ground siege damage");
            Vars.world.tile(60,60).setBlock(Blocks.surgeWall,Team.crux);
            Vars.world.tile(62,60).setBlock(Blocks.surgeWall,Team.sharded);
            Building target=Vars.world.build(60,60),friendly=Vars.world.build(62,60);
            target.health=target.maxHealth=100000f;
            float health=target.health,friendHealth=friendly.health;
            Bullet bullet=shell.create(tank,Team.sharded,
                target.x-(shell.spawnUnit==null?0f:100f),target.y+(shell.spawnUnit==null?0f:80f),0f);
            if(shell.spawnUnit!=null){
                check(bullet==null,"unit missile incorrectly spawned a normal bullet");
                Unit rocket=Groups.unit.find(u -> u.type==shell.spawnUnit);
                check(rocket!=null && rocket instanceof TimedKillc,"missile unit was not spawned");
                check(rocket.controller() instanceof mindustry.ai.types.MissileAI
                    && ((mindustry.ai.types.MissileAI)rocket.controller()).shooter==tank,"missile lost native guidance owner");
                check(!rocket.type.useUnitCap && !rocket.type.playerControllable,"missile counts as a normal army unit");
                check(rocket.type.weapons.first().shootOnDeath,"missile has no contact/death warhead");
                tank.aimX=target.x;tank.aimY=target.y;
                rocket.rotation=90f;
                ((TimedKillc)rocket).time(0f);
                ((mindustry.ai.types.MissileAI)rocket.controller()).updateMovement();
                check(Math.abs(rocket.rotation-90f)<0.01f,"missile steers before homing delay: rotation="+rocket.rotation+", time="+((TimedKillc)rocket).time()+", delay="+rocket.type.homingDelay);
                ((TimedKillc)rocket).time(11f);
                ((mindustry.ai.types.MissileAI)rocket.controller()).updateMovement();
                check(rocket.rotation<90f,"missile does not steer toward shooter aim after delay");
                rocket.set(target.x,target.y);
                ((mindustry.ai.types.MissileAI)rocket.controller()).updateMovement();
                check(rocket.dead || !rocket.isAdded(),"native missile did not detonate on building contact");
                Bullet blast=Groups.bullet.find(b -> b.type==payload);
                check(blast!=null,"missile death did not create its warhead");
                blast.update();
                if(names[i].equals("overbear")){
                    check(Groups.bullet.count(child -> child.type==payload.fragBullet)==20,
                        "T5 detonation did not create exactly twenty native homing fragments");
                    for(Bullet child:Groups.bullet)if(child.type==payload.fragBullet)
                        check(child.team==Team.sharded && child.type.collidesAir && child.type.collidesGround,
                            "T5 fragments lost team or air/ground targeting");
                }
            }else{
                if(shell.collides && shell.collidesTiles)target.collision(bullet);
                shell.hit(bullet,target.x,target.y);
            }
            Time.update(); // Native building splash resolves on the following tick.
            float damage=health-target.health;
            check(damage>0f,"weapon does not damage buildings: " + names[i]);
            check(friendly.health==friendHealth,"siege splash hit friendly building");
            for(var block:Vars.content.blocks()){
                if(block instanceof UnitFactory factory && factory.plans.contains(p -> p.unit==type))check(factory.name.equals("cryon-aravis-siege-factory-"+(i+1)),"siege unit available outside its dedicated factory");
                if(block instanceof mindustry.world.blocks.units.Reconstructor reconstructor)
                    check(!reconstructor.upgrades.contains(pair -> pair[0]==type || pair[1]==type),"unexpected reconstructor recipe");
            }
            tank.remove();
            Vars.world.tile(60,60).setAir();Vars.world.tile(62,60).setAir();
            crushing(type);
            lastHealth=type.health;lastArmor=type.armor;
            System.out.println("PASS " + type.name + ": tank, tier research, siege damage=" + damage);
        }
        BulletType energy=unit("rattle").weapons.first().bullet;
        BulletType missile=unit("usurp").weapons.first().bullet;
        BulletType farMissile=unit("overbear").weapons.first().bullet;
        BulletType originalEnergy=UnitTypes.collaris.weapons.first().bullet;
        check(energy!=originalEnergy && energy.fragBullet!=originalEnergy.fragBullet,"native Collaris bullet modified");
        check(energy.fragBullets>0 && energy.fragBullet.homingPower>0f,"missing Collaris-style energy fragments");
        check(missile.spawnUnit instanceof mindustry.type.unit.MissileUnitType,"T3 unit missile missing");
        check(farMissile.spawnUnit instanceof mindustry.type.unit.MissileUnitType,"T5 unit missile missing");
        check(missile.spawnUnit.hitSize>=10f && farMissile.spawnUnit.hitSize>missile.spawnUnit.hitSize,"missile sizes are not enlarged");
        check(Math.abs(missile.spawnUnit.speed*missile.spawnUnit.lifetime-unit("usurp").range)<1f
            && Math.abs(farMissile.spawnUnit.speed*farMissile.spawnUnit.lifetime-unit("overbear").range)<1f,"unit missile flight budget changed range");
        check(unit("rattle").range<unit("abrade").range && unit("deter").range<unit("usurp").range
            && unit("usurp").range<unit("overbear").range,"energy/cannon/missile ranges lack tradeoffs");
        check(energy.damage>payload(missile).splashDamage,"T3 missile balance changed");
        var afflict=((mindustry.world.blocks.defense.turrets.PowerTurret)Blocks.afflict).shootType;
        var siegeWarhead=payload(farMissile);
        check(siegeWarhead.splashDamage==60f && siegeWarhead.fragBullets==afflict.fragBullets
            && siegeWarhead.fragBullet!=afflict.fragBullet && siegeWarhead.fragBullet.damage==afflict.fragBullet.damage
            && siegeWarhead.fragBullet.homingPower==afflict.fragBullet.homingPower,
            "T5 warhead damage or Afflict submunitions changed");
        check(energy.fragBullet.speed*energy.fragBullet.lifetime<40f,"energy fragments bypass short-range weakness");
        check(mainDps(unit("overbear"))>mainDps(unit("usurp")),"T5 warhead did not improve on the old low-damage missile");
        check(unit("deter").weapons.first().shoot.shots==2,"T4 twin artillery missing");
        check(unit("overbear").weapons.size==3,"T5 auxiliary guns missing");
        check(unit("overbear").weapons.get(1).x==-unit("overbear").weapons.get(2).x
            && Math.abs(unit("overbear").weapons.get(1).x)==13f,"T5 side guns lost symmetric mounting");
        System.out.println("PASS: packaged five-tier siege tank line, upgrade/research routes, progression, building damage, friendly splash immunity and dedicated direct factory recipes");
    }

    static float mainDps(UnitType type){
        var gun=type.weapons.first();
        BulletType bullet=payload(gun.bullet);
        return (bullet.damage+bullet.splashDamage)*gun.shoot.shots*60f/gun.reload;
    }

    static BulletType payload(BulletType carrier){
        return carrier.spawnUnit==null ? carrier : carrier.spawnUnit.weapons.first().bullet;
    }

    static void crushing(UnitType type){
        Tile tile=Vars.world.tile(80,80);
        tile.setBlock(Blocks.conveyor,Team.crux);
        Building building=tile.build;building.health=building.maxHealth=100000f;
        Unit tank=type.create(Team.sharded);tank.set(tile.worldx(),tile.worldy());tank.add();
        // Teleporting into the test fixture must not count as movement.
        tank.lastX=tank.x;tank.lastY=tank.y;tank.deltaX=tank.deltaY=0f;
        ((Tankc)tank).walked(false);
        tank.controller(new mindustry.entities.units.AIController(){@Override public void updateUnit(){}});
        float health=building.health;
        tank.update();
        check(building.health==health,"stationary tank crushed building");
        tank.moveAt(new arc.math.geom.Vec2(1f,0f));tank.update();
        check(building.health<health,"moving tank did not crush enemy building: "+type.name);
        tile.setBlock(Blocks.conveyor,Team.sharded);
        building=tile.build;health=building.health;
        tank.moveAt(new arc.math.geom.Vec2(1f,0f));tank.update();
        check(building.health==health,"tank crushed friendly building");
        tile.setBlock(Blocks.conveyor,Team.crux);
        building=tile.build;health=building.health;
        tank.apply(StatusEffects.disarmed,60f);
        tank.moveAt(new arc.math.geom.Vec2(1f,0f));tank.update();
        check(building.health==health,"disarmed tank still crushed building");
        tank.remove();tile.setAir();
    }
}
