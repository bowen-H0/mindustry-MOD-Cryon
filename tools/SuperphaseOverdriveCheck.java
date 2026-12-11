import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.net.Net;
import mindustry.type.Liquid;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.OverdriveProjector;
import mindustry.world.blocks.defense.OverdriveProjector.OverdriveBuild;

/** Exercises native liquid consumption, pulse coverage and actual recipient time scales. */
public class SuperphaseOverdriveCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void step(OverdriveBuild source,Building near,Building far,int ticks){
        for(int i=0;i<ticks;i++){
            source.power.status=1;source.updateConsumption();source.updateTile();
            near.update();far.update();Time.update();
        }
    }
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-superphase-overdrive-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");Vars.logic=new Logic();Vars.logic.reset();
        Vars.world.loadGenerator(100,100,tiles->{for(int x=0;x<100;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        Vars.world.tile(10,10).setBlock(Blocks.coreShard,Team.sharded);
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        var block=(OverdriveProjector)Vars.content.block("cryon-overdrive-tower");Liquid fuel=Vars.content.liquid("cryon-superphase-matter");
        block.checkStats();
        var stats=block.stats.toMap();
        check(!stats.get(mindustry.world.meta.Stat.productionTime.category).containsKey(mindustry.world.meta.Stat.productionTime),"Item consumption timer still shown as production time");
        check(stats.get(mindustry.world.meta.Stat.booster.category).containsKey(mindustry.world.meta.Stat.booster),"Liquid boosted-mode stats missing");
        Vars.world.tile(40,40).setBlock(block,Team.sharded);var source=(OverdriveBuild)Vars.world.build(40,40);
        Vars.world.tile(43,40).setBlock(Blocks.mechanicalDrill,Team.sharded);Building near=Vars.world.build(43,40);
        Vars.world.tile(48,40).setBlock(Blocks.mechanicalDrill,Team.sharded);Building far=Vars.world.build(48,40);
        check(source.acceptLiquid(null,fuel)&&!source.acceptLiquid(null,Liquids.water),"Wrong liquid filter");
        step(source,near,far,180);
        check(Math.abs(source.realBoost()-1.5f)<.001f&&near.timeScale()>1.49f&&far.timeScale()>1.49f,"Unfuelled normal mode failed");
        source.liquids.set(fuel,30);step(source,near,far,240);
        check(Math.abs(source.realBoost()-5)<.001f&&Math.abs(block.range+source.phaseHeat*block.phaseRangeBoost-40)<.001f,"Boosted rate/radius failed");
        check(Math.abs(source.range()-40)<.001f,"Live range readout does not match boosted pulse");
        check(near.timeScale()>4.99f&&far.timeScale()==1,"Actual half-radius pulse coverage failed: "+near.timeScale()+" / "+far.timeScale());
        check(Math.abs(source.liquids.get(fuel)-18)<.02f,"Continuous liquid consumption wrong: "+source.liquids.get(fuel));
        source.liquids.clear();step(source,near,far,240);
        check(Math.abs(source.realBoost()-1.5f)<.001f&&far.timeScale()>1.49f,"Fuel exhaustion did not restore normal mode");
        source.liquids.set(fuel,20);source.enabled=false;source.updateConsumption();float before=source.liquids.get(fuel);source.updateTile();
        check(source.realBoost()==0&&source.liquids.get(fuel)==before,"Disabled tower consumes/boosts");
        source.enabled=true;source.power.status=0;source.updateConsumption();source.updateTile();check(source.realBoost()==0,"Unpowered tower boosts");
        System.out.println("SUPERPHASE_OVERDRIVE_PASS: normal 1.5x/80 radius, fuelled 5x/40 radius, actual recipient coverage, 3 liquid/sec consumption, depletion fallback, disabled/unpowered shutdown");System.exit(0);
    }
}
