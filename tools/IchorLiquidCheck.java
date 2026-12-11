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

public class IchorLiquidCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        var ichor=Vars.content.liquid("cryon-ichor");check(ichor instanceof CellLiquid,"Ichor still a flat generic liquid");var cell=(CellLiquid)ichor;
        check(cell.spreadTarget==Liquids.water&&cell.moveThroughBlocks&&cell.canStayOn.contains(Liquids.water)&&cell.cells>=6,"Neoplasm-style water attachment/growth missing");
        check(cell.colorFrom.r>cell.colorFrom.b&&cell.colorTo.r>cell.colorTo.b,"Golden cellular colors lost");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(140,140,tiles->{for(int x=0;x<140;x++)for(int y=0;y<140;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(5,5).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        Vars.world.tile(40,40).setFloor(Blocks.water.asFloor());Puddles.deposit(Vars.world.tile(40,40),ichor,60);
        check(Puddles.get(Vars.world.tile(40,40)).liquid==ichor,"Ichor sinks/disappears on water");
        Puddles.deposit(Vars.world.tile(50,50),ichor,60);Puddles.deposit(Vars.world.tile(51,50),Liquids.water,60);
        for(int i=0;i<15;i++){var puddle=Puddles.get(Vars.world.tile(50,50));ichor.update(puddle);Time.update();}
        check(Puddles.get(Vars.world.tile(51,50)).liquid==ichor,"Water puddle did not convert into Ichor");
        Vars.world.tile(60,60).setBlock(Blocks.titaniumWall,Team.sharded);var wall=Vars.world.build(60,60);wall.health=wall.maxHealth=1000000;
        Puddles.deposit(wall.tile,ichor,60);Puddle pool=Puddles.get(wall.tile);float health=wall.health;
        ichor.update(pool);ichor.update(pool);
        check(Math.abs(health-wall.health-4)<.01,"Dry building corrosion missing or doubled in same frame: "+(health-wall.health));
        Vars.world.tile(75,75).setBlock(Blocks.liquidTank,Team.sharded);var tank=Vars.world.build(75,75);tank.liquids.set(Liquids.water,100);tank.health=tank.maxHealth=1000000;
        Puddles.deposit(Vars.world.tile(74,75),ichor,60);ichor.update(Puddles.get(Vars.world.tile(74,75)));
        check(tank.liquids.get(Liquids.water)<100&&Puddles.get(tank.tile)!=null,"Water-filled facility not feeding cellular spread");
        var bossType=Vars.content.unit("cryon-sacred-remains");Unit boss=bossType.spawn(Team.malis,wall.x,wall.y);
        Unit victim=UnitTypes.dagger.spawn(Team.sharded,wall.x+8,wall.y);victim.health=victim.maxHealth=100000;
        Unit air=UnitTypes.flare.spawn(Team.sharded,wall.x+8,wall.y);air.health=air.maxHealth=100000;
        index();float bossHealth=boss.health;health=wall.health;float before=pool.amount;
        ichor.getClass().getField("burstInterval").setFloat(ichor,1f);Time.update();ichor.update(pool);
        check(pool.amount<=before-18&&wall.health<health-800&&victim.health<100000,"Strong mass-limited liquid burst failed");
        check(!victim.hasEffect(StatusEffects.burning),"Ichor burst ignites targets without an external source");
        check(boss.health==bossHealth&&air.health==100000&&!boss.hasEffect(ichor.effect),"Burst damaged immune boss or airborne unit");
        LiquidBulletType splash=(LiquidBulletType)ichor.getClass().getField("splash").get(ichor);
        var droplets=Groups.bullet.copy().select(b->b.type==splash);check(droplets.size==6,"Burst did not launch six actual liquid droplets");
        float firstReach=droplets.first().vel.len()*droplets.first().lifetime;boolean varied=false;
        for(var droplet:droplets){float reach=droplet.vel.len()*droplet.lifetime;check(reach<=20f&&reach>=5f,"Acid splash travels too far or stalls: "+reach);if(Math.abs(reach-firstReach)>.1f)varied=true;}
        check(varied&&splash.orbSize<2f&&ichor.getClass().getField("burstRadius").getFloat(ichor)<=16f,"Splash lacks small random local droplets");
        splash.hitEntity(droplets.first(),boss,boss.health);check(boss.health==bossHealth,"Burst droplet damaged immune boss");
        int i=0;for(var bullet:droplets){int x=100+i*2;float targetX=x*8,targetY=100*8;splash.hit(bullet,targetX,targetY,true);bullet.remove();check(Puddles.get(Vars.world.tile(x,100)).liquid==ichor,"Droplet impact did not leave Ichor");i++;}
        check(splash.status==ichor.effect&&splash.damage>=200,"Droplet corrosion/damage lost");
        System.out.println("ICHOR_LIQUID_PASS: golden native cellular appearance, floating on water and water/tank conversion, direct dry-building corrosion, per-building tick cap, strong periodic bursts, six physical droplets and residue, conserved burst cost, boss immunity and airborne safety");System.exit(0);
    }
}
