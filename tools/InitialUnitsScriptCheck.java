import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.core.GameState.State;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.type.UnitType;
import mindustry.world.*;
import mindustry.world.meta.Env;

/** Packaged processor config, native spawning, caps/terrain, editor/client guards and real save/load. */
public class InitialUnitsScriptCheck{
    static final String prefix="initial-units:";
    static Building processor;static Class<?> scriptType;static Fi data;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Object script()throws Exception{return processor.getClass().getField("script").get(processor);}
    static int generated()throws Exception{return (int)scriptType.getMethod("generated").invoke(script());}
    static boolean complete()throws Exception{return (boolean)scriptType.getMethod("complete").invoke(script());}
    static void configure(String roster){processor.configured(null,prefix+roster);}
    static int count(UnitType type,Team team){return Groups.unit.count(u->u.type==type&&u.team==team&&!u.dead);}
    static void ticks(int number){for(int i=0;i<number;i++){Time.delta=1f;Time.time+=1f;Vars.state.teams.updateTeamStats();processor.updateTile();}}
    static void world(boolean blocked){
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(90,80,tiles->{tiles.fill();for(Tile tile:tiles){tile.setFloor(Blocks.stone.asFloor());if(blocked)tile.setBlock(Blocks.stoneWall);}});
        Vars.state.set(State.playing);Vars.world.tile(40,40).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(40,40);
    }
    static void reload(String name)throws Exception{
        Fi file=data.child(name+".msav");SaveIO.write(file);SaveIO.load(file);Vars.state.set(State.playing);processor=Vars.world.build(40,40);Vars.state.teams.updateTeamStats();
    }
    public static void main(String[] args){try{run();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
    static void run()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();data=new Fi("/tmp/initial-units-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        scriptType=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Script.InitialUnitsScript");
        Vars.logic=new Logic();world(false);
        // Bad network/config strings must not replace another running script.
        processor.configured(null,"center-camera-lock");String previous=(String)processor.config();
        for(String invalid:new String[]{"", "[]", "null", "{\"dagger\":0}", "{\"dagger\":-2}", "{\"dagger\":1.5}", "{\"dagger\":\"2\"}", "{\"unknown-unit\":1}", "{\"dagger\":1001}","{\"dagger\":501,\"flare\":500}","{\"dagger\":1,\"dagger\":2}"}){
            configure(invalid);check(processor.config().equals(previous),"Invalid configuration replaced active script: "+invalid);
        }
        processor.configured(null,"initial-units");ticks(20);check(Groups.unit.isEmpty(),"Empty default spawned units");
        Vars.state.rules.editor=true;configure("{\"dagger\":3,\"flare\":2}");String roster=(String)processor.config();
        check(scriptType.isInstance(script()),"Script registry/config dispatch failed");ticks(20);check(Groups.unit.isEmpty()&&generated()==0,"Editor spawned units");
        reload("editor-roster");Vars.state.rules.editor=false;ticks(100);
        check(count(UnitTypes.dagger,Team.sharded)==3&&count(UnitTypes.flare,Team.sharded)==2&&generated()==5&&complete(),"Initial multi-type roster not spawned exactly");
        for(Unit unit:Groups.unit){
            check(unit.flag==0&&!unit.spawnedByCore&&!unit.isPlayer(),"Spawner claimed a flag/player/core slot");
            check(unit.within(processor,32f*Vars.tilesize+1f),"Unit spawned too far from processor");
            if(!unit.isFlying())check(unit.canPassOn()&&!unit.tileOn().solid(),"Ground unit spawned in blocked terrain");
        }
        Unit casualty=Groups.unit.find(u->u.type==UnitTypes.dagger);casualty.remove();ticks(120);
        check(count(UnitTypes.dagger,Team.sharded)==2&&generated()==5,"Casualty triggered replacement");
        configure("{\"dagger\":20}");check(processor.config().equals(roster),"Mid-game reconfiguration reset completed quota");
        processor.configured(null,roster);ticks(20);check(generated()==5&&Groups.unit.size()==4,"Duplicate config rearmed script");
        reload("completed-army");ticks(100);check(count(UnitTypes.dagger,Team.sharded)==2&&count(UnitTypes.flare,Team.sharded)==2&&generated()==5,"Save/load duplicated or replenished troops");
        // Blueprint/config copy preserves the roster but starts a new, independent processor quota.
        Building original=processor;Vars.world.tile(65,40).setBlock(original.block,Team.green);processor=Vars.world.build(65,40);processor.configured(null,roster);
        ticks(100);check(count(UnitTypes.dagger,Team.green)==3&&count(UnitTypes.flare,Team.green)==2,"Copied roster did not use new processor team");
        world(false);configure("{\"dagger\":1}");processor.enabled=false;ticks(10);check(generated()==0,"Disabled processor spawned");processor.enabled=true;
        Vars.state.set(State.paused);ticks(10);check(generated()==0,"Paused world spawned");Vars.state.set(State.playing);
        Net old=Vars.net;Vars.net=new Net(null){@Override public boolean client(){return true;}};ticks(10);check(generated()==0,"Client spawned local duplicates");Vars.net=old;
        ticks(100);check(generated()==1,"Server did not resume spawn after guards");
        world(true);configure("{\"dagger\":1,\"flare\":1}");ticks(100);
        check(count(UnitTypes.flare,Team.sharded)==1&&count(UnitTypes.dagger,Team.sharded)==0&&!complete(),"Blocked ground or flying placement failed");
        for(int x=37;x<=43;x++)for(int y=46;y<=52;y++)Vars.world.tile(x,y).setAir();ticks(100);
        check(count(UnitTypes.dagger,Team.sharded)==1&&generated()==2,"Opening ground did not release pending quota");
        world(false);configure("{\"risso\":2}");ticks(100);check(generated()==0,"Naval units spawned on dry land");
        for(int x=47;x<=58;x++)for(int y=36;y<=49;y++)Vars.world.tile(x,y).setFloor(Blocks.water.asFloor());ticks(160);
        check(count(UnitTypes.risso,Team.sharded)==2&&complete(),"Naval units did not find water");
        for(Unit unit:Groups.unit)check(unit.floorOn().isLiquid,"Naval unit placed on land");
        // Partial progress must survive reload; capacity is checked per native unit type.
        world(false);Vars.state.rules.unitCap=2;configure("{\"dagger\":5}");ticks(100);
        check(count(UnitTypes.dagger,Team.sharded)==2&&generated()==2&&!complete(),"Unit cap not respected");reload("partial-army");ticks(10);check(generated()==2,"Partial save reissued quota");
        Groups.unit.first().remove();ticks(100);check(generated()==3&&count(UnitTypes.dagger,Team.sharded)==2,"Pending capped quota failed to resume");
        Groups.unit.copy().each(Unit::remove);ticks(100);check(generated()==5&&complete()&&count(UnitTypes.dagger,Team.sharded)==2,"Cumulative quota accounting failed");
        Groups.unit.copy().each(Unit::remove);ticks(100);check(Groups.unit.isEmpty(),"Completed quota respawned losses");
        // Editor authoring can deliberately change a used configuration without altering live units.
        Vars.state.rules.editor=true;configure("{\"flare\":1}");ticks(10);check(generated()==0&&Groups.unit.isEmpty(),"Editor reset produced live units");
        Vars.state.rules.editor=false;ticks(100);check(count(UnitTypes.flare,Team.sharded)==1,"New authored roster failed");
        System.out.println("INITIAL_UNITS_PASS: valid multi-type config, editor-only authoring, exact native quotas, land/air/naval placement, team/config copy, cap/pause/disable/client guards, casualty/no-respawn, partial/completed real saves and runtime config lock");
    }
}
