import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.struct.FloatSeq;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.entities.bullet.*;
import java.nio.file.Files;
import java.lang.reflect.Method;

public class RailgunTrackingCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();for(Team t:new Team[]{Team.sharded,Team.crux}){t.data().tree().clear();for(Unit u:Groups.unit)if(u.team==t)t.data().tree().insert(u);}}
    static void step(){Time.delta=1;Time.time++;index();Groups.unit.updatePhysics();Groups.bullet.updatePhysics();Groups.bullet.update();Groups.bullet.collide();}
    static void clearBullets(){Groups.bullet.copy().each(Bullet::remove);}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-rail-tracking-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        Core.atlas=new arc.graphics.g2d.TextureAtlas(){@Override public AtlasRegion find(String n){return new AtlasRegion();}@Override public boolean has(String n){return false;}};
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();Vars.logic=new Logic();Vars.netServer=new NetServer();Vars.netClient=new NetClient();
        var mod=Vars.mods.locateMod("cryon");mod.main.init();check(!mod.hasContentErrors(),"content errors");Timer.instance().clear();
        Vars.world.loadGenerator(160,160,tiles->{for(int x=0;x<160;x++)for(int y=0;y<160;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        var turret=(ItemTurret)Vars.content.block("cryon-railgun");var alloy=Vars.content.item("cryon-cryo-alloy");var type=turret.ammoTypes.get(alloy);
        check(type.getClass().getName().equals("cryon.Type.HomingRailBulletType"),"cryo form still uses gravity rails");
        check(type.splashDamage==0&&type.fragBullets==0&&type.range>=600,"range or no-area-damage behavior changed");
        check(turret.ammoTypes.get(Items.surgeAlloy).damage==800&&turret.ammoTypes.get(Vars.content.item("cryon-gamma-crystal")).getClass().getName().contains("GammaRail"),"other rail forms changed");
        Vars.world.tile(30,30).setBlock(turret,Team.sharded);var gun=(ItemTurret.ItemTurretBuild)Vars.world.build(30,30);
        gun.handleStack(alloy,2,gun);gun.liquids.set(Liquids.cryofluid,720);gun.power.status=1;gun.updateConsumption();gun.efficiency=gun.potentialEfficiency=1;gun.rotation=0;gun.targetPos.set(gun.x+400,gun.y);Time.delta=1;
        Method reload=Turret.TurretBuild.class.getDeclaredMethod("updateReload");reload.setAccessible(true);Method shoot=Turret.TurretBuild.class.getDeclaredMethod("updateShooting");shoot.setAccessible(true);
        for(int i=0;i<3;i++)reload.invoke(gun);int ammo=gun.totalAmmo;shoot.invoke(gun);
        check(gun.totalShots==5&&gun.totalAmmo==ammo-10,"three-tick five-shot scatter or ammo use lost");
        clearBullets();
        Unit weak=UnitTypes.dagger.spawn(Team.crux,gun.x+70,gun.y-70);weak.health=weak.maxHealth=1000;
        Unit thick=UnitTypes.dagger.spawn(Team.crux,gun.x+300,gun.y+180);thick.maxHealth=20000;thick.health=100;
        index();var originalSort=turret.unitSort;
        Method find=gun.getClass().getDeclaredMethod("findTarget");find.setAccessible(true);find.invoke(gun);
        check(gun.target==thick&&turret.unitSort==originalSort,"turret did not prefer thick enemy or leaked ammo-specific sort");
        Bullet priority=type.create(gun,Team.sharded,gun.x,gun.y,0);priority.time=2;type.update(priority);
        check(priority.rotation()>0&&priority.rotation()<90,"tracking favored nearby weak enemy over high maximum health");
        priority.collided.add(thick.id);priority.time=4;type.update(priority);
        check(priority.rotation()<1||priority.rotation()>270,"tracking did not skip already-hit thick enemy");
        weak.remove();thick.remove();clearBullets();
        for(String targetName:new String[]{"dagger","flare","cryon-startrail"}){
            var unitType=targetName.startsWith("cryon-")?Vars.content.unit(targetName):targetName.equals("dagger")?UnitTypes.dagger:UnitTypes.flare;
            Unit enemy=unitType.spawn(Team.crux,gun.x+250,gun.y+80);enemy.health=enemy.maxHealth=10000;
            Unit ally=UnitTypes.dagger.spawn(Team.sharded,gun.x+120,gun.y+25);ally.health=ally.maxHealth=10000;index();
            Bullet pulse=type.create(gun,Team.sharded,gun.x,gun.y,0);float initial=pulse.rotation();
            int mostPoints=0;boolean turned=false;float straightX=pulse.x;
            for(int tick=0;tick<24&&pulse.isAdded();tick++){
                enemy.set(enemy.x,enemy.y+.7f);step();
                turned|=arc.math.Angles.angleDist(pulse.rotation(),initial)>1;
                if(pulse.data!=null){FloatSeq points=(FloatSeq)pulse.data.getClass().getField("points").get(pulse.data);mostPoints=Math.max(mostPoints,points.size);}
                if(tick==0)straightX=pulse.x;
            }
            check(turned&&mostPoints>=4,"no discrete corner path for "+targetName);
            check(enemy.health<10000,"tracking pulse missed moving "+targetName);
            check(ally.health==10000&&ally.vel.isZero(),"allied unit damaged or pulled");
            for(Bullet b:Groups.bullet)check(!b.type.getClass().getName().contains("GravityTrap"),"cryo impact left a gravity trap");
            enemy.remove();ally.remove();clearBullets();
        }
        index();Bullet miss=type.create(gun,Team.sharded,gun.x,gun.y,0);for(int i=0;i<25;i++)step();check(!miss.isAdded(),"missed pulse did not expire");
        System.out.println("RAIL_TRACKING_PASS: real mod init, three-tick five-shot scatter/ammo use, sharp corner history, actual moving ground/air/orbital hits, allied safety, no gravity traps or splash, harmless miss expiration, other rail forms retained");
    }
}
