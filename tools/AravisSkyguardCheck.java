import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.entities.bullet.FlakBulletType;

/** Packaged AA targeting, ammunition supply and air-only explosion integration. */
public class AravisSkyguardCheck{
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static class Probe extends ItemTurret.ItemTurretBuild{
        Probe(ItemTurret turret){turret.super();}
        Posc acquire(){findTarget();return target;}
        void fire(){shoot(peekAmmo());}
    }
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team:new Team[]{Team.sharded,Team.crux}){
            team.data().tree().clear();
            for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);
        }
    }
    public static void main(String[] args)throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/aravis-skyguard-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        ItemTurret turret=(ItemTurret)Vars.content.block("cryon-aravis-skyguard");
        check(turret!=null && turret.size==3 && turret.targetAir && !turret.targetGround,"Missing dedicated AA turret");
        check(!turret.hasPower && turret.coolant!=null && turret.coolant.optional,"Power or mandatory water requirement");
        for(Block entry:Vars.content.blocks())entry.uiIcon=new arc.graphics.g2d.TextureRegion();
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader()
            .loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);
        check(turret.techNode!=null && turret.techNode.parent.content.name.equals("cryon-fusillade"),"Missing research parent");
        check(turret.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing Aravis ownership");
        Vars.logic=new Logic();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;
        Vars.world.loadGenerator(90,90,tiles->{
            for(int x=0;x<90;x++)for(int y=0;y<90;y++)tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));
        });
        turret.buildType=()->new Probe(turret);
        Vars.world.tile(30,30).setBlock(turret,Team.sharded);
        Probe gun=(Probe)Vars.world.build(30,30);
        var ferrum=Vars.content.item("cryon-ferrum");
        var steel=Vars.content.item("cryon-steel");
        gun.handleItem(null,ferrum);
        Unit ground=UnitTypes.dagger.spawn(Team.crux,gun.x+40f,gun.y);
        index();
        check(gun.acquire()==null,"AA turret acquired ground target");
        Unit air=UnitTypes.flare.spawn(Team.crux,gun.x+80f,gun.y);
        Unit nearbyAir=UnitTypes.flare.spawn(Team.crux,gun.x+85f,gun.y);
        ground.set(air.x,air.y);index();
        check(gun.acquire()==air || gun.target==nearbyAir,"AA turret failed to acquire aircraft");
        check(turret.ammoTypes.size==6&&turret.ammoTypes.containsKey(Items.pyratite)&&turret.ammoTypes.containsKey(Items.blastCompound),"Unexpected ammo set");
        for(var item:new mindustry.type.Item[]{ferrum,steel}){
            check(gun.acceptItem(null,item),"Ammo rejected: "+item.name);
            var type=(FlakBulletType)turret.ammoTypes.get(item);
            check(type.collidesAir && !type.collidesGround && !type.collidesTiles,"Projectile can damage ground");
            check(type.range>=turret.range,"Projectile falls short of advertised range");
            air.heal();nearbyAir.heal();ground.heal();index();
            float airHealth=air.health,nearbyHealth=nearbyAir.health,groundHealth=ground.health;
            Bullet bullet=type.create(gun,Team.sharded,air.x,air.y,0f);
            type.hit(bullet,air.x,air.y);
            check(air.health<airHealth && nearbyAir.health<nearbyHealth,"Flak did not damage multiple aircraft");
            check(ground.health==groundHealth,"Flak splash damaged ground unit");
            bullet.remove();
        }
        check(!gun.acceptItem(null,Items.copper),"Copper incorrectly accepted as ammunition");
        gun.updateConsumption();
        check(gun.hasAmmo() && gun.efficiency>0f,"Cannot operate without water");
        int ammoBefore=gun.totalAmmo;
        gun.rotation=0f;gun.targetPos.set(gun.x+100f,gun.y);
        gun.fire();
        Time.setDeltaProvider(()->1f);
        for(int i=0;i<8;i++)Time.update();
        check(Groups.bullet.count(b->b.owner==gun)>=2,"Twin barrel burst did not fire");
        check(gun.totalAmmo<ammoBefore,"Firing did not consume ammunition");
        System.out.println("ARAVIS_SKYGUARD_PASS: packaged content, research, air-only targeting/splash, both ammo types, twin shots and operation without water");
    }
}
