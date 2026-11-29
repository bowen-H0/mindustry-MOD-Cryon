import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.struct.Seq;
import arc.util.*;
import java.nio.file.Files;
import java.util.HashSet;
import mindustry.*;
import mindustry.content.*;
import mindustry.content.TechTree.TechNode;
import mindustry.core.GameState.State;
import mindustry.ctype.UnlockableContent;
import mindustry.entities.units.BuildPlan;
import mindustry.game.*;
import mindustry.game.Objectives.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.distribution.*;

/** Real single-tile chains, native router/sorter/bridge interfaces, backpressure and save/load. */
public class AravisLogisticsCheck{
    static Fi data;static Item iron;static Block belt,router,bridge;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Block block(String name){return Vars.content.block("cryon-"+name);}
    static void world(){Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.world.loadGenerator(85,85,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);Vars.player.team(Team.sharded);}
    static Building place(int x,int y,Block b,int rotation){Vars.world.tile(x,y).setBlock(b,Team.sharded,rotation);return Vars.world.build(x,y);}
    static void ticks(int count){for(int t=0;t<count;t++){Time.delta=1;Time.time++;Groups.build.each(b->{b.updateConsumption();b.updateTile();});}}
    static int total(Item item){int sum=0;for(Tile tile:Vars.world.tiles)if(tile.build!=null&&tile.build.tile==tile&&tile.build.items!=null)sum+=tile.build.items.get(item);return sum;}
    static void feed(Building source,Building sink,int amount){
        int fed=0;
        for(int t=0;t<2400&&sink.items.get(iron)<amount;t++){
            if(fed<amount&&source.acceptItem(source,iron)){source.handleItem(source,iron);fed++;}
            ticks(1);
        }
        check(fed==amount&&sink.items.get(iron)==amount,"Transport stalled: "+source.block.name+", received "+sink.items.get(iron)+" / "+amount);
        check(total(iron)==amount,"Items duplicated or lost: "+total(iron)+" vs "+amount);
    }
    static void early(TechNode n,HashSet<TechNode> seen){
        if(n==null||!seen.add(n)||n.content.alwaysUnlocked)return;
        check(n.content!=Items.silicon,"Early logistics depend on silicon");
        for(ItemStack cost:n.requirements)check(cost.item!=Items.silicon,"Early logistics cost silicon");
        for(var objective:n.objectives){check(!(objective instanceof SectorComplete),"Early logistics gated behind campaign: "+n.content.name);if(objective instanceof Research r)early(r.content.techNodes.find(node->node.planet==Vars.content.planet("cryon-aravis")),seen);}
        early(n.parent,seen);
    }
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        data=new Fi(Files.createTempDirectory("aravis-logistics-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");
        for(var seq:Vars.content.getContentMap())for(var content:seq)if(content instanceof UnlockableContent u)u.uiIcon=new arc.graphics.g2d.TextureRegion();
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        Vars.logic=new mindustry.core.Logic();Vars.player=Player.create();iron=Vars.content.item("cryon-ferrum");belt=block("anti-wind-conveyor");router=block("stack-router");bridge=block("manganese-bridge");
        check(belt.getClass().getSimpleName().equals("AravisStackConveyor"),"Custom stack belt not loaded");
        for(String name:new String[]{"stack-router","manganese-router","manganese-bridge","manganese-crosser"})early(block(name).techNode,new HashSet<>());
        check(Vars.content.item("cryon-manganese").hardness<=((mindustry.world.blocks.production.Drill)block("aeolian-drill")).tier,"Early bridge/router need unmineable material");
        // Single-tile and longer stack segments must work in every direction.
        for(int rotation=0;rotation<4;rotation++)for(int length=1;length<=4;length++){
            world();int dx=arc.math.geom.Geometry.d4x(rotation),dy=arc.math.geom.Geometry.d4y(rotation);
            Building source=place(40,40,router,0);
            for(int n=1;n<=length;n++)place(40+dx*n,40+dy*n,belt,rotation);
            place(40+dx*(length+1),40+dy*(length+1),router,0);
            Building sink=place(40+dx*(length+3),40+dy*(length+3),Blocks.vault,0);
            feed(source,sink,24);
        }
        System.out.println("PASS: router -> 1/2/3/4 stack belts -> router, all four directions");
        for(Block sourceType:new Block[]{block("manganese-router"),Blocks.conveyor}){
            world();Building source=place(20,20,sourceType,0);place(21,20,router,0);place(22,20,belt,0);Building sink=place(24,20,Blocks.vault,0);feed(source,sink,24);
        }
        // A stack router must use pass-through item APIs on sorting/crossing blocks.
        for(Block pass:new Block[]{block("manganese-sorter"),block("manganese-crosser")}){
            world();Building source=place(20,20,router,0);Building middle=place(21,20,pass,0);if(pass instanceof Sorter)middle.configured(null,iron);place(22,20,belt,0);Building sink=place(24,20,Blocks.vault,0);feed(source,sink,24);check(middle.items==null||middle.items.total()==0,"Pass-through block retained stranded items");
        }
        world();Building center=place(30,30,router,0);place(31,30,belt,0);place(30,31,belt,1);Building east=place(33,30,Blocks.vault,0),north=place(30,33,Blocks.vault,0);
        int fed=0;for(int t=0;t<2400&&east.items.get(iron)+north.items.get(iron)<40;t++){if(fed<40&&center.acceptItem(center,iron)){center.handleItem(center,iron);fed++;}ticks(1);}
        check(east.items.get(iron)>0&&north.items.get(iron)>0&&total(iron)==40&&east.items.get(iron)+north.items.get(iron)==40,"Router failed to split between single-tile outputs");
        System.out.println("PASS: native conveyor input, native router input, sorter/junction pass-through and two-way split");
        world();Building source=place(20,20,router,0);place(21,20,belt,0);Building sink=place(23,20,Blocks.vault,0);sink.items.set(iron,Blocks.vault.itemCapacity);source.items.add(iron,20);ticks(500);check(total(iron)==Blocks.vault.itemCapacity+20,"Backpressure loses or duplicates items");sink.items.clear();ticks(1000);check(sink.items.get(iron)==20&&total(iron)==20,"Blocked route failed to recover");
        world();source=place(20,20,router,0);place(21,20,belt,0);sink=place(23,20,Blocks.vault,0);source.handleStack(iron,20,source);ticks(12);SaveIO.write(data.child("single-segment.msav"));SaveIO.load(data.child("single-segment.msav"));Vars.state.set(State.playing);ticks(1200);check(Vars.world.build(23,20).items.get(iron)==20&&total(iron)==20,"In-flight stack transfer failed save/load");
        Building enemy=Vars.world.build(20,20);enemy.team=Team.crux;check(!Vars.world.build(21,20).acceptItem(enemy,iron),"Belt accepts hostile items");check(!Vars.world.build(20,20).acceptItem(Vars.world.build(21,20),iron),"Router accepts hostile items");
        System.out.println("PASS: blocked-route recovery, no item loss/duplication, hostile input rejection and in-flight save/load");
        for(boolean water:new boolean[]{true,false}){
            world();source=place(20,20,router,0);
            for(int x=23;x<=24;x++){if(water)Vars.world.tile(x,20).setFloor(Blocks.deepwater.asFloor());else Vars.world.tile(x,20).setBlock(Blocks.stoneWall);}
            Seq<BuildPlan> plans=new Seq<>();for(int x=21;x<=26;x++)plans.add(new BuildPlan(x,20,0,belt));bridge.unlock();belt.handlePlacementLine(plans);
            check(plans.count(p->p.block==bridge)==2,"Drag placement failed to bridge "+(water?"deep water":"walls")+": "+plans);
            for(BuildPlan plan:plans)place(plan.x,plan.y,plan.block,plan.rotation);
            place(27,20,router,0);sink=place(29,20,Blocks.vault,0);feed(source,sink,24);
        }
        System.out.println("ARAVIS_LOGISTICS_PASS: early splitting/crossing/bridges without silicon or sector gates; automatic drag bridges and actual native transport across water/walls");System.exit(0);
    }
}
