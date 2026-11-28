import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.production.SolidPump;
import mindustry.world.consumers.ConsumeItems;
import mindustry.world.meta.Attribute;

/** Packaged footprint averages, exact water rates, weather independence and power/storage guards. */
public class AravisDeepWaterPumpCheck{
    static SolidPump pump;static Tile center;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){try{run();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
    static void run()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/aravis-deep-water-check"));Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        pump=(SolidPump)Vars.content.block("cryon-aravis-deep-water-pump");
        check(pump!=null&&pump.size==3&&pump.result==Liquids.water&&pump.baseEfficiency==0f,"Wrong block configuration");
        check(java.util.Arrays.stream(pump.requirements).anyMatch(s->s.item==Vars.content.item("cryon-uranium")&&s.amount>0),"Missing uranium construction requirement");
        check(java.util.Arrays.stream(pump.consumers).noneMatch(c->c instanceof ConsumeItems),"Uranium is consumed as fuel");
        for(var b:Vars.content.blocks())b.uiIcon=new arc.graphics.g2d.TextureRegion();for(var i:Vars.content.items())i.uiIcon=new arc.graphics.g2d.TextureRegion();
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);
        check(pump.techNode!=null&&pump.techNode.parent.content.name.equals("cryon-aeolian-pump"),"Research parent incorrect");
        check(pump.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing Aravis ownership");
        Vars.logic=new Logic();Vars.state.rules=new Rules();Vars.state.envAttrs.set(Attribute.water,-0.1f);
        Vars.world.loadGenerator(64,64,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});center=Vars.world.tile(30,30);Time.delta=1f;
        String[] names={"cryon-oasis-soil","cryon-vegetated-soil","cryon-aeolian-sand","cryon-dune-sand","cryon-gravel-sand","cryon-cracked-desert","tar","slag"};
        float[] rates={12f,6f,1.8f,1.2f,0.96f,0.36f,0f,0f};
        for(int i=0;i<names.length;i++){
            Block floor=Vars.content.block(names[i]);SolidPump.SolidPumpBuild build=place(floor);
            check(pump.canPlaceOn(center,Team.sharded,0)==(rates[i]>0f),"Placement coefficient wrong: "+names[i]);
            float amount=produce(build,60);check(Math.abs(amount-rates[i])<0.0001f,"Wrong water rate on "+names[i]+": "+amount);
            if(rates[i]==0)check(!build.shouldConsume(),"Zero-water floor consumes power");
            System.out.println("PASS "+names[i]+": "+amount+" water/s");
        }
        var build=place(Vars.content.block("cryon-oasis-soil"));
        // 3 oasis, 3 vegetation, 3 dune tiles: (1 + .5 + .1) / 3 = 53.3333%, or 6.4 water/s.
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)Vars.world.tile(30+dx,30+dy).setFloor(Vars.content.block(dx==-1?"cryon-oasis-soil":dx==0?"cryon-vegetated-soil":"cryon-dune-sand").asFloor());
        build.onProximityUpdate();check(Math.abs(produce(build,60)-6.4f)<0.0001f,"Mixed-footprint averaging incorrect");
        build.liquids.clear();build.power.status=0;build.updateConsumption();build.updateTile();check(build.liquids.get(Liquids.water)==0,"Unpowered pump produced water");
        build.liquids.set(Liquids.water,pump.liquidCapacity);check(!build.shouldConsume(),"Full pump consumes power");
        build.liquids.clear();build.enabled=false;check(!build.shouldConsume(),"Disabled pump consumes power");produce(build,60);check(build.liquids.get(Liquids.water)==0,"Disabled pump produced water");
        System.out.println("ARAVIS_DEEP_PUMP_PASS: all eight exact rates, mixed tiles, water-weather isolation, uranium construction/research, no fuel, power/full/disabled guards");
    }
    static SolidPump.SolidPumpBuild place(Block floor){
        center.setAir();for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)Vars.world.tile(30+dx,30+dy).setFloor(floor.asFloor());
        center.setBlock(pump,Team.sharded);var build=(SolidPump.SolidPumpBuild)center.build;build.onProximityUpdate();return build;
    }
    static float produce(SolidPump.SolidPumpBuild build,int ticks){
        float initial=build.liquids.get(Liquids.water);
        for(int i=0;i<ticks;i++){build.power.status=1;build.updateConsumption();build.updateTile();Time.time+=1f;}
        return build.liquids.get(Liquids.water)-initial;
    }
}
