import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.entities.Puddles;
import mindustry.entities.bullet.LiquidBulletType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.Tile;

public class CryonOrbitalTurretsCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){
        Vars.state.teams.updateTeamStats();for(Team team:new Team[]{Team.sharded,Team.crux}){team.data().tree().clear();for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);}
    }
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        var loader=Vars.mods.locateMod("cryon").main.getClass().getClassLoader();loader.loadClass("cryon.Features.MapAlliances").getMethod("install").invoke(null);
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;
        Vars.world.loadGenerator(140,100,tiles->{for(int x=0;x<140;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        Unit orbit=Vars.content.unit("cryon-startrail").spawn(Team.crux,480,400),ally=Vars.content.unit("cryon-startrail").spawn(Team.sharded,500,420);
        orbit.health=orbit.maxHealth=ally.health=ally.maxHealth=1000000;
        var find=mindustry.world.blocks.defense.turrets.Turret.TurretBuild.class.getDeclaredMethod("findTarget");find.setAccessible(true);
        var valid=mindustry.world.blocks.defense.turrets.Turret.TurretBuild.class.getDeclaredMethod("validateTarget");valid.setAccessible(true);
        var marker=loader.loadClass("cryon.Type.OrbitalTargetingProjectile");
        for(String name:new String[]{"gem","spark"}){
            var type=(mindustry.world.blocks.defense.turrets.Turret)Vars.content.block("cryon-"+name);
            check(type.getClass().getName().contains(name.equals("gem")?"OrbitalPowerTurret":"OrbitalItemTurret"),"Missing opt-in target class");
            Vars.world.tile(50,50).setBlock(type,Team.sharded);var gun=(mindustry.world.blocks.defense.turrets.Turret.TurretBuild)Vars.world.build(50,50);
            gun.power.status=1;if(gun instanceof mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild itemGun)itemGun.handleStack(Items.graphite,10,null);gun.updateConsumption();index();find.invoke(gun);
            check(gun.target==orbit&&(boolean)valid.invoke(gun),"Cannot acquire/retain orbit target: "+name);
            var bullets=new arc.struct.Seq<mindustry.entities.bullet.BulletType>();
            if(type instanceof mindustry.world.blocks.defense.turrets.ItemTurret item)for(var ammo:item.ammoTypes.values())bullets.add(ammo);else bullets.add(((mindustry.world.blocks.defense.turrets.PowerTurret)type).shootType);
            for(var ammo:bullets){
                check(marker.isInstance(ammo)&&ammo.collidesAir,"Physical projectile lacks orbital collision opt-in");
                var shot=ammo.create(gun,Team.sharded,orbit.x,orbit.y,0);check(shot.collides(orbit)&&!shot.collides(ally),"Physical collision or ally safety failed");
                float hp=orbit.health;shot.collision(orbit,orbit.x,orbit.y);check(orbit.health<hp,"Actual projectile hit causes no orbital damage: "+name);shot.remove();
                if(ammo instanceof mindustry.entities.bullet.FlakBulletType){
                    index();var proximity=ammo.create(gun,Team.sharded,orbit.x-15,orbit.y,0);proximity.time=ammo.lifetime-1;
                    for(int tick=0;tick<25&&proximity.fdata>=0;tick++){Time.update();ammo.update(proximity);}
                    check(proximity.fdata<0,"Flak proximity does not detect orbit");proximity.remove();
                    var splash=ammo.create(gun,Team.sharded,orbit.x,orbit.y,0);hp=orbit.health;ammo.createSplashDamage(splash,orbit.x,orbit.y);check(orbit.health<hp,"Flak splash misses orbit");splash.remove();
                    var frag=ammo.fragBullet;
                    check(frag!=null,"Lost original fragments");
                    if(frag instanceof mindustry.entities.bullet.LaserBulletType){hp=orbit.health;frag.create(gun,Team.sharded,orbit.x-20,orbit.y,0);check(orbit.health<hp,"Split laser misses orbit");}
                    else if(frag instanceof mindustry.entities.bullet.LightningBulletType){
                        check(marker.isInstance(frag.lightningType),"Lightning damage nodes cannot hit orbit");
                        var arc=frag.create(gun,Team.sharded,orbit.x,orbit.y,0);check(Groups.bullet.contains(b->b.type==frag.lightningType&&b.collides(orbit)),"No orbital lightning damage nodes");arc.remove();
                    }else check(marker.isInstance(frag),"Physical fragments cannot hit orbit");
                    if(ammo.intervalBullet!=null)check(ammo.intervalBullet.lightningType!=null&&marker.isInstance(ammo.intervalBullet.lightningType),"Interval arcs cannot hit orbit");
                }
                check(!orbit.checkTarget(true,true)&&!orbit.targetable(Team.sharded),"Orbital targeting scope leaked");
                for(var b:Groups.bullet.copy())b.remove();
            }
            orbit.set(900,700);index();gun.target=null;find.invoke(gun);check(gun.target==null,"Targets orbital units beyond range");
            for(var ordinary:new mindustry.type.UnitType[]{UnitTypes.flare,UnitTypes.dagger}){
                Unit normal=ordinary.spawn(Team.crux,480,400);index();find.invoke(gun);check(gun.target==normal,"Lost ordinary target layer: "+name+"/"+ordinary.name);normal.remove();gun.target=null;
            }
            orbit.set(480,400);gun.tile.setAir();
        }
        index();Vars.world.tile(50,50).setBlock(Blocks.scatter,Team.sharded);var ordinaryAA=(mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild)Vars.world.build(50,50);ordinaryAA.handleStack(Items.lead,10,null);find.invoke(ordinaryAA);check(ordinaryAA.target==null,"Upgrade exposed orbital layer to vanilla AA");
        var normal=new mindustry.entities.bullet.BasicBulletType(4,10);var shot=normal.create(null,Team.sharded,orbit.x,orbit.y,0);check(!shot.collides(orbit),"Ordinary bullets gained orbital collision");
        System.out.println("CRYON_ORBITAL_TURRETS_PASS: Gem and all three Spark ammo lock/retain orbital targets, physical damage, orbital flak proximity/splash, split lasers/lightning/fragments, ally and range safety, ordinary air/ground targeting retained, vanilla layer isolation preserved");System.exit(0);
    }
}
