import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.struct.Seq;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.ctype.UnlockableContent;
import mindustry.game.Team;
import mindustry.game.Objectives.Research;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.production.Drill;
import mindustry.world.blocks.units.*;
import java.nio.file.Files;

/** Native mining, every furnace recipe, research burden and cumulative unit recovery time. */
public class AravisBalanceCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Block block(String name){return Vars.content.block("cryon-"+name);}
    static void tick(Building b,int count){for(int i=0;i<count;i++){Time.delta=1;Time.time++;if(b.power!=null)b.power.status=1;b.updateConsumption();b.updateTile();}}
    static Object field(Object instance,String name)throws Exception{return instance.getClass().getField(name).get(instance);}
    static int mine(Drill drill,float time){
        drill.drillTime=time;
        for(int x=20;x<22;x++)for(int y=20;y<22;y++)Vars.world.tile(x,y).setOverlay(block("ore-ferrum"));
        Vars.world.tile(20,20).setBlock(drill,Team.sharded);Building build=Vars.world.build(20,20);build.onProximityUpdate();
        int mined=0;for(int i=0;i<7200;i++){tick(build,1);mined+=build.items.total();build.items.clear();}
        Vars.world.tile(20,20).remove();return mined;
    }
    static void furnace(String name)throws Exception{
        Block block=block(name);Seq<?> recipes=(Seq<?>)field(block,"recipes");
        for(int index=0;index<recipes.size;index++){
            Object recipe=recipes.get(index);ItemStack[] input=(ItemStack[])field(recipe,"itemReq"),output=(ItemStack[])field(recipe,"outputItems");
            float time=(float)field(recipe,"craftTime");
            Vars.world.tile(50,50).setBlock(block,Team.sharded);Building b=Vars.world.build(50,50);b.configured(null,index);
            tick(b,30);check(b.items.total()==0,"Free furnace output without resources");
            for(ItemStack stack:input)b.items.add(stack.item,stack.amount);
            tick(b,(int)time+5);
            for(ItemStack stack:input)check(b.items.get(stack.item)==0,"Furnace recipe did not consume inputs");
            for(ItemStack stack:output){check(b.items.get(stack.item)==stack.amount,"Wrong furnace yield: "+name+" recipe "+index);System.out.printf("FURNACE %s -> %s: %.3f/s dry, %.3f/s cooled%n",name,stack.item.name,stack.amount*60f/time,stack.amount*90f/time);}
            Vars.world.tile(50,50).remove();
        }
    }
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("aravis-balance-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");
        for(var seq:Vars.content.getContentMap())for(var content:seq)if(content instanceof UnlockableContent u)u.uiIcon=new arc.graphics.g2d.TextureRegion();
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        // Campaign progress still matters; choosing a military production line does not.
        for(var sector:Vars.content.sectors())if(sector.planet==Vars.content.planet("cryon-aravis")&&!sector.name.equals("cryon-landing"))for(var objective:sector.techNode.objectives)check(!(objective instanceof Research),"Forced research for sector "+sector.name);
        for(var node:Vars.content.planet("cryon-aravis").techTree.children)if(node.content instanceof Block b){
            for(ItemStack cost:node.requirements){ItemStack base=java.util.Arrays.stream(b.requirements).filter(r->r.item==cost.item).findFirst().orElseThrow();check(cost.amount<=Math.round(base.amount*1.75f),"Early research cost remains too high: "+b.name);}
        }
        Block t5=block("aravis-ultimate-mech-reconstructor");for(int i=0;i<t5.requirements.length;i++)check(t5.techNode.requirements[i].amount<=t5.requirements[i].amount*6,"Unbounded late research cost");
        float seconds=((UnitFactory)block("mech-unit-factory")).plans.first().time/60;
        for(String name:new String[]{"mech-unit-reconstructor","advanced-mech-reconstructor","aravis-heavy-mech-reconstructor","aravis-ultimate-mech-reconstructor"})seconds+=((Reconstructor)block(name)).constructTime/60;
        check(seconds<=480&&seconds>=400,"T1-to-T5 recovery time outside target");System.out.println("MECH_CHAIN: "+seconds+" seconds dry / "+seconds/1.5f+" seconds with full cooling, supplied sequential production");
        Vars.logic=new mindustry.core.Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.world.loadGenerator(100,100,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());});Vars.state.set(mindustry.core.GameState.State.playing);
        Drill drill=(Drill)block("aeolian-drill");float current=drill.drillTime;int old=mine(drill,900),updated=mine(drill,current);drill.drillTime=current;
        check(old>0&&updated>=old*1.5,"Starter mining failed to improve materially");System.out.println("STARTER_MINING: "+old+" -> "+updated+" ferrum per 120 seconds on four ore tiles");
        furnace("metallurgical-furnace");furnace("advanced-alloy-furnace");
        check(((RepairTower)block("aravis-unit-repairer")).healAmount<((RepairTower)block("aravis-advanced-unit-repairer")).healAmount,"Repair tiers collapsed");
        // The node must participate in native battery charging/discharging and save its charge.
        Block node=block("aeolian-node");check(node.consPower.buffered&&node.consPower.capacity==Blocks.beamNode.consPower.capacity,"Node does not match Erekir battery capacity");
        Vars.world.tile(70,70).setBlock(node,Team.sharded);Building battery=Vars.world.build(70,70);var graph=battery.power.graph;graph.add(battery);
        check(graph.batteries.contains(battery)&&graph.getBatteryStored()==0,"Node is not an initially empty battery");
        graph.chargeBatteries(800);check(Math.abs(graph.getBatteryStored()-800)<0.01f,"Node cannot charge");
        graph.useBatteries(300);check(Math.abs(graph.getBatteryStored()-500)<0.01f,"Node cannot supply a power deficit");
        mindustry.io.SaveIO.write(data.child("node-charge.msav"));mindustry.io.SaveIO.load(data.child("node-charge.msav"));
        check(Math.abs(Vars.world.build(70,70).power.status-0.5f)<0.001f,"Node charge lost on save/load");
        System.out.println("NODE_BUFFER_PASS: 1000 native capacity, initially empty, charge/discharge, persisted half charge");
        System.out.println("ARAVIS_BALANCE_PASS: actual mining and all eight furnace recipes, no free production, resource consumption, bounded research, free army choice, sequential mech recovery");System.exit(0);
    }
}
