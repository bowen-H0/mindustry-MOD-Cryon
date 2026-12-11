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
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.world.*;

/** Integration checks against the real packaged mod and native world/save APIs. */
public final class NanoReactorCheck{
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    static Class<?> terrain;
    public static void main(String[] args){
        try{run();System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
    static void run() throws Exception{
        Core.app=new MockApplication(); Core.files=new MockFiles(); Core.graphics=new MockGraphics(); Core.audio=new MockAudio();
        Core.settings=new Settings(); Fi data=new Fi(Files.createTempDirectory("nano-reactor-check-").toFile());
        Core.settings.setDataDirectory(data); Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlanuch.jar"));
        Vars.headless=true; Vars.loadLocales=false; Vars.net=new Net(null); Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init(); Core.settings.setJson(mindustry.io.JsonIO.json);
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        var mod=Vars.mods.locateMod("cryon"); check(mod!=null&&!mod.hasContentErrors(),"mod content errors");
        terrain=mod.main.getClass().getClassLoader().loadClass("cryon.Content.NanoEnvironment");
        terrain.getMethod("install").invoke(null);
        Block reactor=Vars.content.block("cryon-nano-reactor"), floor=Vars.content.block("cryon-nano-floor");
        Block wall=Vars.content.block("cryon-nano-terrain-wall"), ore=Vars.content.block("cryon-nano-ore");
        var nano=Vars.content.item("cryon-nano-material");
        check(reactor!=null&&floor!=null&&wall!=null&&ore.itemDrop==nano,"content registration");
        Vars.logic=new Logic(); Vars.logic.reset();
        Vars.world.loadGenerator(160,160,tiles->{
            for(int x=0;x<160;x++)for(int y=0;y<160;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));
            tiles.get(5,5).setBlock(Blocks.coreShard,Team.sharded);
            tiles.get(40,40).setBlock(reactor,Team.sharded);
            tiles.get(45,40).setBlock(Blocks.stoneWall);
            tiles.get(44,44).setBlock(Blocks.titaniumWall,Team.sharded);
        });
        Vars.state.set(mindustry.core.GameState.State.playing);Time.delta=1f;
        Building b=Vars.world.build(40,40); b.power.status=1f;
        var hydroxide=Vars.content.item("cryon-sodium-hydroxide");
        check(b.acceptItem(b,nano)&&b.acceptItem(b,hydroxide)&&!b.acceptItem(b,Items.silicon)&&!b.acceptItem(b,Items.titanium),"input filter");
        tick(b,600);check(b.items.get(nano)==0,"replication without seed");
        b.handleStack(nano,30,b);check(getInt(b,"seeds")==30&&!b.acceptItem(b,nano)&&b.acceptStack(nano,20,b)==0,"seed limit");
        b.power.status=0;tick(b,600);check(b.items.get(nano)==0&&get(b,"capacity")==0,"unpowered reaction advanced");
        b.power.status=1;b.items.add(hydroxide,60);tick(b,300);
        check(b.items.get(nano)==60&&getInt(b,"seeds")==30,"batch output or seed retention");
        check(b.items.get(hydroxide)==56||b.items.get(hydroxide)==55,"continuous caustic consumption");
        float capacity=get(b,"capacity");tick(b,1800);
        check(b.isValid()&&b.items.get(nano)==60&&get(b,"capacity")<2,"blocked output caused explosion or stopped capacity burn");
        check(getInt(b,"seeds")==30,"output inventory fed back into seeds");
        b.enabled=false;float progress=get(b,"progress");capacity=get(b,"capacity");int reagent=b.items.get(hydroxide);
        tick(b,180);check(get(b,"progress")==progress&&get(b,"capacity")==capacity&&b.items.get(hydroxide)==reagent,"disabled reaction advanced");
        b.enabled=true;
        Fi save=data.child("nano.msav");SaveIO.write(save);SaveIO.load(save);b=Vars.world.build(40,40);b.power.status=1;
        check(getInt(b,"seeds")==30&&b.items.get(nano)==60&&Math.abs(get(b,"capacity")-capacity)<0.001f,"saved state lost");
        b.items.set(hydroxide,0);set(b,"capacity",99.99f);tick(b,1);
        check(Vars.world.build(40,40)==null,"capacity overflow did not explode");
        check(Vars.world.tile(40,40).floor()==floor&&Vars.world.tile(45,40).block()==wall,"explosion terrain/wall");
        check(Vars.world.tile(44,44).block()==Blocks.air,"blast did not damage friendly structure");
        int before=count(floor);terrain.getMethod("spreadStep").invoke(null);check(count(floor)>before,"contamination did not spread");
        SaveIO.write(save);SaveIO.load(save);before=count(floor);terrain.getMethod("spreadStep").invoke(null);
        check(count(floor)>before,"spread stopped after load");
        Vars.world.tile(120,120).setBlock(reactor,Team.sharded);Vars.world.build(120,120).kill();
        check(Vars.world.tile(120,120).floor()==floor,"destroyed reactor did not contaminate");
        Vars.world.tile(100,30).setBlock(reactor,Team.sharded);b=Vars.world.build(100,30);
        b.handleItem(b,nano);b.power.status=1;tick(b,599);check(b.items.get(nano)==0,"single-seed molding too fast");
        tick(b,1);check(b.items.get(nano)==2&&getInt(b,"seeds")==1,"single-seed batch");
        Vars.world.tile(100,100).setBlock(reactor,Team.sharded);b=Vars.world.build(100,100);
        Vars.world.tile(104,100).setBlock(Blocks.vault,Team.sharded);Building output=Vars.world.build(104,100);
        b.items.add(nano,60);b.handleStack(nano,30,b);b.enabled=false;tick(b,60);
        check(output.items.get(nano)==60&&b.items.get(nano)==0&&getInt(b,"seeds")==30,"output drained seeds or failed to export");
        // Read the old two-float payload, keeping a bounded seed input instead of unsafe legacy stock.
        Vars.world.tile(100,60).setBlock(reactor,Team.sharded);b=Vars.world.build(100,60);b.items.set(nano,768);
        java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
        b.writeAll(new arc.util.io.Writes(new java.io.DataOutputStream(bytes)));
        byte[] legacy=java.util.Arrays.copyOf(bytes.toByteArray(),bytes.size()-8);
        b.readAll(new arc.util.io.Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(legacy))),(byte)1);
        check(getInt(b,"seeds")==30&&b.items.get(nano)<=60,"old-save input migration");
        containment(floor);
        int infections=count(floor);Vars.state.set(mindustry.core.GameState.State.paused);
        Events.fire(mindustry.game.EventType.Trigger.update);check(count(floor)==infections,"paused spread");
        System.out.println("NANO_REACTOR_CHECK_PASS: 30-seed input, 1x/2x molding, doubled batch, power/disable, caustic burn, safe blocked output, independent capacity explosion, export, destruction, terrain/spread, save/load and legacy migration");
    }
    static void containment(Block floor) throws Exception{
        Block suppressor=Vars.content.block("cryon-nano-suppressor");
        check(suppressor!=null&&suppressor.consPower.usage==30f,"suppressor content/power");
        Vars.world.loadGenerator(100,80,tiles->{
            for(int x=0;x<100;x++)for(int y=0;y<80;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));
            tiles.get(5,5).setBlock(Blocks.coreShard,Team.sharded);
            tiles.get(30,35).setBlock(suppressor,Team.sharded);
        });
        Vars.state.set(mindustry.core.GameState.State.playing);
        Building b=Vars.world.build(30,35);b.power.status=1f;
        terrain.getMethod("infect",Tile.class).invoke(null,Vars.world.tile(30,30));
        terrain.getMethod("spreadStep").invoke(null);
        check(count(floor)==1,"powered suppressor failed to contain source");
        Fi save=Vars.dataDirectory.child("containment.msav");SaveIO.write(save);SaveIO.load(save);
        b=Vars.world.build(30,35);b.power.status=1f;
        terrain.getMethod("spreadStep").invoke(null);check(count(floor)==1,"containment failed after save/load");
        b.enabled=false;terrain.getMethod("spreadStep").invoke(null);check(count(floor)>1,"disabled suppression still active");
        b.enabled=true;int held=count(floor);terrain.getMethod("spreadStep").invoke(null);check(count(floor)==held,"restored power did not contain");
        b.power.status=0;terrain.getMethod("spreadStep").invoke(null);check(count(floor)>held,"blackout did not resume spread");
        b.power.status=1;
        // A source just outside the radius cannot infect a tile inside it.
        terrain.getMethod("infect",Tile.class).invoke(null,Vars.world.tile(51,35));
        terrain.getMethod("spreadStep").invoke(null);
        check(Vars.world.tile(50,35).floor()!=floor&&Vars.world.tile(52,35).floor()==floor,"field boundary or outside spread incorrect");
        // Overlapping fields remain effective when one device goes offline.
        Vars.world.tile(35,35).setBlock(suppressor,Team.sharded);Building second=Vars.world.build(35,35);second.power.status=1;
        b.enabled=false;held=countNear(floor,30,30,5);terrain.getMethod("spreadStep").invoke(null);
        check(countNear(floor,30,30,5)==held,"overlap failed");
        second.kill();terrain.getMethod("spreadStep").invoke(null);
        check(countNear(floor,30,30,5)>held,"destroyed suppressor still active");
        System.out.println("NANO_SUPPRESSOR_CHECK_PASS: power, source and destination coverage, save/load, disable, blackout, restore, outside growth, overlapping fields, destruction");
    }
    static int countNear(Block floor,int x,int y,int r){int n=0;for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++)if(Vars.world.tile(x+dx,y+dy).floor()==floor)n++;return n;}
    static void tick(Building b,int ticks){for(int i=0;i<ticks&&b.isValid();i++){b.updateTile();Time.update();}}
    static float get(Building b,String name)throws Exception{return b.getClass().getField(name).getFloat(b);}
    static int getInt(Building b,String name)throws Exception{return b.getClass().getField(name).getInt(b);}
    static void set(Building b,String name,float value)throws Exception{b.getClass().getField(name).setFloat(b,value);}
    static int count(Block floor){int n=0;for(Tile t:Vars.world.tiles)if(t.floor()==floor)n++;return n;}
}
