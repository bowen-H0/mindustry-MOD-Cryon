import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.Tile;
import mindustry.world.blocks.power.NuclearReactor;
import mindustry.world.blocks.power.NuclearReactor.NuclearReactorBuild;
import mindustry.world.meta.Env;

public class AravisFissionReactorCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static NuclearReactor block;
    static NuclearReactorBuild place(int x,int y){Vars.world.tile(x,y).setBlock(block,Team.sharded);return (NuclearReactorBuild)Vars.world.build(x,y);}
    static void step(NuclearReactorBuild b,int ticks){for(int i=0;i<ticks&&b.isValid();i++){b.updateTile();Time.update();}}
    static arc.struct.Seq<Fire> fires(){arc.struct.Seq<Fire> found=new arc.struct.Seq<>();for(Tile tile:Vars.world.tiles){Fire fire=mindustry.entities.Fires.get(tile);if(fire!=null&&fire.isAdded())found.add(fire);}return found;}
    static void clearFires(){for(Fire fire:fires())fire.remove();}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-aravis-fission-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.env=Env.terrestrial|Env.oxygen;Vars.state.rules.fire=true;Vars.state.rules.reactorExplosions=true;
        Vars.world.loadGenerator(180,180,tiles->{for(int x=0;x<180;x++)for(int y=0;y<180;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(5,5).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        block=(NuclearReactor)Vars.content.block("cryon-aravis-fission-reactor");var uranium=Vars.content.item("cryon-uranium");
        check(block.explodeEffect instanceof mindustry.entities.effect.MultiEffect&&block.explodeEffect!=Fx.reactorExplosion,"Stock purple reactor explosion still used");
        check(block.size==4&&block.fuelItem==uranium&&block.heatOutput==0&&block.powerProduction==90,"Wrong dimensions/resources/output");
        var b=place(40,40);check(b.acceptItem(b,uranium)&&!b.acceptItem(b,Items.thorium),"Wrong fuel filter");
        check(b.acceptLiquid(b,Liquids.water)&&!b.acceptLiquid(b,Liquids.cryofluid),"Wrong coolant filter");
        step(b,30);check(b.getPowerProduction()==0&&b.heat==0,"No-fuel reactor runs");
        b.items.set(uranium,30);b.liquids.set(Liquids.water,120);step(b,60);
        check(Math.abs(b.getPowerProduction()*60-5400)<1&&b.heat==0&&Math.abs(b.liquids.get(Liquids.water)-117)<.02,"Full output/cooling mismatch");
        check(b.heat()==0&&b.heatFrac()==0,"Reactor exports heat despite Delta being fire");
        b.items.set(uranium,15);b.updateTile();check(Math.abs(b.getPowerProduction()*60-2700)<1,"Native fullness scaling lost");
        b.enabled=false;step(b,20);check(b.getPowerProduction()==0&&b.heat==0,"Disabled reactor generates power/heats");
        b.tile.remove();b=place(40,40);b.items.set(uranium,30);b.liquids.set(Liquids.water,120);Time.setInternalTime(0);step(b,121);check(b.items.get(uranium)==29,"Native two-second fuel consumption lost");b.tile.remove();
        var rbmk=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Type.RBMKReactor");
        var zones=(arc.struct.Seq<?>)rbmk.getField("zones").get(null);
        b=place(90,90);b.items.set(uranium,30);
        Vars.world.tile(110,90).setBlock(Blocks.titaniumWall,Team.sharded);Building survivor=Vars.world.build(110,90);survivor.health=survivor.maxHealth=1000000;
        Vars.world.tile(95,96).setBlock(Blocks.titaniumWall,Team.sharded);
        Vars.world.tile(135,90).setBlock(Blocks.titaniumWall,Team.sharded);
        step(b,140);check(!b.isValid()&&Vars.world.build(90,90)==null,"Dry reactor did not overheat and explode");
        check(Vars.world.tile(95,96).block()==Blocks.air&&Vars.world.tile(135,90).block()==Blocks.titaniumWall,"Massive blast boundary wrong");
        check(survivor.isValid()&&survivor.health<1000000,"Surviving building was not actually damaged");
        check(fires().size==1&&mindustry.entities.Fires.get(survivor.tile)!=null,"Only damaged surviving building must ignite: "+fires().size);
        for(Fire f:fires())check(f.tile.build!=null&&f.tile.build.isValid()&&f.lifetime>=1800,"Fire appeared on empty/destroyed ground");
        check(mindustry.entities.Fires.get(Vars.world.tile(95,96))==null&&mindustry.entities.Fires.get(Vars.world.tile(90,90))==null,"Rubble/empty ground ignited");
        check(zones.size==7,"RBMK fallout patches missing: "+zones.size);
        Object center=zones.first();check(Math.abs(center.getClass().getField("radius").getFloat(center)-40*8)<.01&&center.getClass().getField("maxLife").getFloat(center)==10800,"RBMK fallout extent/lifetime wrong");
        Vars.state.rules.unitCap=100;
        Unit exposed=UnitTypes.dagger.spawn(Team.sharded,90*8,90*8),outside=UnitTypes.dagger.spawn(Team.sharded,170*8,90*8);
        Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();
        for(int i=0;i<21;i++)Events.fire(mindustry.game.EventType.Trigger.update);
        var radiation=Vars.content.statusEffect("cryon-radiated");
        check(exposed.hasEffect(radiation)&&!outside.hasEffect(radiation),"RBMK residual radiation status/range failed");
        clearFires();int oldZones=zones.size;b=place(40,40);b.kill();Time.update();check(fires().isEmpty()&&zones.size==oldZones,"Empty cold reactor created catastrophic effects");
        b=place(40,40);b.items.set(uranium,30);b.productionEfficiency=1;Vars.state.rules.reactorExplosions=false;b.kill();Time.update();check(fires().isEmpty()&&zones.size==oldZones,"Disabled explosions still create fallout/fire");
        Vars.state.rules.reactorExplosions=true;Vars.state.rules.fire=false;b=place(90,90);b.items.set(uranium,30);b.productionEfficiency=1;b.kill();Time.update();check(fires().isEmpty()&&zones.size==oldZones+7,"Fire rule changed RBMK fallout or allowed ignition");
        System.out.println("ARAVIS_FISSION_REACTOR_PASS: native thorium-style 4x4 uranium/water reactor, 5400 power/s full output, fuel scaling and burn, cooling, no heat output, dry meltdown, huge blast boundary, only actually damaged surviving buildings ignite, seven native RBMK fallout patches and real residual contamination, empty-cold and rule safety");System.exit(0);
    }
}
