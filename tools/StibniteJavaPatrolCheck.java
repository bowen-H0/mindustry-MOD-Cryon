import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.math.geom.Vec2;
import arc.math.Mathf;
import arc.util.*;
import mindustry.*;
import mindustry.ai.types.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.logic.LUnitControl;
import mindustry.net.Net;
import mindustry.type.UnitType;
import mindustry.world.*;

/** Verify the selectable Java script through the packaged mod and native processor lifecycle. */
public class StibniteJavaPatrolCheck{
    static final class RouteProbe extends mindustry.ai.ControlPathfinder{
        final Vec2 next = new Vec2();
        @Override public boolean getPathPosition(Unit unit,Vec2 destination,Vec2 goal,Vec2 out,boolean[] blocked){
            out.set(next);return true;
        }
    }
    static Building processor;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void select(Building b,String id){b.configured(null,id);}
    static Object script(Building b)throws Exception{return b.getClass().getField("script").get(b);}
    static boolean owns(Unit unit,Building b){return unit.controller() instanceof LogicAI ai && ai.controller==b;}
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team:new Team[]{Team.sharded,Team.crux,Team.green}){
            team.data().tree().clear();
            for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);
        }
    }
    static void run(int ticks){
        for(int i=0;i<ticks;i++){Time.delta=1f;Time.time+=1f;processor.updateTile();}
    }
    public static void main(String[] args){
        try{test();System.exit(0);}catch(Throwable error){error.printStackTrace();System.exit(1);}
    }
    static void test()throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/stibnite-java-patrol-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        Core.settings.setJson(mindustry.io.JsonIO.json);
        Vars.logic=new Logic();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;
        Vars.state.rules.logicUnitControl=true;Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(200,200,tiles->{
            for(int x=0;x<200;x++)for(int y=0;y<200;y++)tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));
        });
        Vars.state.set(mindustry.core.GameState.State.playing);
        var block=Vars.content.block("cryon-java-processor");
        Vars.world.tile(50,50).setBlock(block,Team.sharded);processor=Vars.world.build(50,50);
        Vars.world.tile(40,40).setBlock(block,Team.sharded);Building other=Vars.world.build(40,40);
        Vars.world.tile(55,50).setBlock(Blocks.vault,Team.sharded);
        Vars.world.tile(50,55).setBlock(Blocks.coreShard,Team.sharded);
        Vars.world.tile(5,90).setBlock(Blocks.vault,Team.sharded);
        Vars.world.tile(150,150).setBlock(Blocks.vault,Team.sharded);
        Vars.world.tile(150,30).setBlock(Blocks.vault,Team.sharded);
        Vars.world.tile(30,150).setBlock(Blocks.vault,Team.sharded);
        Vars.world.tile(2,2).setBlock(Blocks.coreShard,Team.crux);
        UnitType type=Vars.content.unit("cryon-aravis-flak-car");
        Unit a=type.spawn(Team.sharded,400f,400f),b=type.spawn(Team.sharded,410f,400f);
        Unit defaultGround=type.spawn(Team.sharded,400f,410f);
        defaultGround.controller(new GroundAI());
        Unit flagged=type.spawn(Team.sharded,420f,400f);flagged.flag=77;
        Unit commanded=type.spawn(Team.sharded,430f,400f);
        CommandAI command=new CommandAI();commanded.controller(command);command.commandPosition(new Vec2(600f,600f));
        Unit occupied=type.spawn(Team.sharded,440f,400f);
        LogicAI busy=new LogicAI();busy.controller=other;occupied.controller(busy);
        Unit allied=type.spawn(Team.green,450f,400f);
        Unit playerUnit=type.spawn(Team.sharded,460f,400f);
        Player player=Player.create();player.team(Team.sharded);player.unit(playerUnit);
        index();select(processor,"stibnite-patrol");
        check(script(processor)!=null && script(processor).getClass().getSimpleName().equals("StibnitePatrolScript"),"Java processor registry/selection failed");
        run(2);
        check(owns(a,processor) && owns(b,processor),"Idle vehicles were not recruited");
        check(owns(defaultGround,processor),"Default ground AI was left marching toward the enemy core");
        check(a.flag==0 && b.flag==0,"Script unexpectedly changed unit flags");
        check(flagged.flag==77 && !owns(flagged,processor),"Stole a flagged unit");
        check(commanded.controller()==command && command.hasCommand(),"Stole a commanded unit");
        check(occupied.controller()==busy && busy.controller==other,"Stole another processor's unit");
        check(!owns(allied,processor) && playerUnit.controller()==player,"Stole allied-team or player unit");
        LogicAI patrol=(LogicAI)a.controller();
        check(patrol.control==LUnitControl.pathfind && !patrol.shoot,"Unit is not patrolling");
        LogicAI secondPatrol=(LogicAI)b.controller(),thirdPatrol=(LogicAI)defaultGround.controller();
        check(Mathf.dst(patrol.moveX,patrol.moveY,secondPatrol.moveX,secondPatrol.moveY)>200f
            && Mathf.dst(patrol.moveX,patrol.moveY,thirdPatrol.moveX,thirdPatrol.moveY)>200f
            && Mathf.dst(secondPatrol.moveX,secondPatrol.moveY,thirdPatrol.moveX,thirdPatrol.moveY)>200f,
            "Vehicles were not dispersed across distinct building areas");
        int distant=0;
        for(LogicAI ai:new LogicAI[]{patrol,secondPatrol,thirdPatrol})
            if(!processor.within(ai.moveX,ai.moveY,40f*Vars.tilesize))distant++;
        check(distant>=2,"Remote friendly outposts were excluded from patrol coverage");
        // Exercise the controller's movement guard, including unsafe intermediate pathfinder steps.
        var originalPathfinder=Vars.controlPath;
        RouteProbe pathfinder=new RouteProbe();Vars.controlPath=pathfinder;
        a.rotation=0f;a.vel.setZero();pathfinder.next.set(480f,400f);patrol.updateMovement();
        check(a.vel.x>0f,"Safe patrol waypoint produced no movement");
        a.vel.setZero();pathfinder.next.set(760f,400f);patrol.updateMovement();
        check(a.vel.x>0f,"Old processor-radius leash blocked travel to remote friendly buildings");
        Vars.world.tile(65,50).setBlock(Blocks.copperWall,Team.crux);
        a.vel.setZero();pathfinder.next.set(500f,400f);patrol.updateMovement();
        check(a.vel.isZero(),"Controller moved toward an enemy building");
        Vars.world.tile(65,50).setAir();Vars.controlPath=originalPathfinder;
        float oldX=patrol.moveX,oldY=patrol.moveY;
        a.set(oldX,oldY);index();run(3);
        check(patrol.moveX!=oldX || patrol.moveY!=oldY,"Patrol did not advance after reaching its waypoint");
        boolean coveredFarCorner=false;
        java.util.HashSet<String> visited=new java.util.HashSet<>();
        for(int i=0;i<24;i++){
            visited.add(Math.round(patrol.moveX/128f)+":"+Math.round(patrol.moveY/128f));
            if(patrol.moveX>1000f&&patrol.moveY>1000f)coveredFarCorner=true;
            a.set(patrol.moveX,patrol.moveY);index();run(3);
        }
        check(visited.size()>=3 && coveredFarCorner,"Patrol movement did not extend coverage to underserved areas");
        a.set(1160f,1200f);b.set(950f,1200f);defaultGround.set(400f,400f);index();
        Unit ground=UnitTypes.dagger.spawn(Team.crux,a.x+10f,a.y);index();run(2);
        check(!patrol.shoot,"Patrol attacks ground units");
        Unit enemy=UnitTypes.flare.spawn(Team.crux,a.x+20f,a.y);index();run(2);
        check(patrol.mainTarget==enemy && patrol.shoot && patrol.control==LUnitControl.stop,"Did not stop and engage aircraft");
        check(secondPatrol.mainTarget==enemy && !secondPatrol.shoot && secondPatrol.control==LUnitControl.pathfind
            && secondPatrol.moveX>b.x,"Aircraft alert did not notify a nearby vehicle outside its own radar range");
        check(thirdPatrol.mainTarget==null,"Distant vehicle abandoned coverage for a local alert");
        enemy.remove();index();run(2);
        check(!patrol.shoot && patrol.control==LUnitControl.pathfind,"Did not resume patrol after combat");
        check(secondPatrol.mainTarget==null && !secondPatrol.shoot,"Expired alert left a reinforcement chasing its target");
        select(other,"stibnite-patrol");other.updateTile();
        check(owns(a,processor) && owns(b,processor),"Second Java processor stole owned vehicles");
        select(other,"");
        processor.enabled=false;run(1);
        check(!owns(a,processor) && !owns(b,processor),"Disabled processor did not release units");
        processor.enabled=true;index();run(2);check(owns(a,processor),"Re-enabled processor did not resume");
        select(processor,"");check(!owns(a,processor),"Switching script did not release unit");
        select(processor,"stibnite-patrol");index();run(2);
        // A player-issued command after recruitment must survive script cleanup.
        CommandAI takeover=new CommandAI();b.controller(takeover);takeover.commandPosition(new Vec2(650f,650f));
        run(2);select(processor,"");
        check(b.controller()==takeover && takeover.hasCommand(),"Cleanup overrode a later player command");
        select(processor,"stibnite-patrol");index();run(2);
        Fi save=new Fi("/tmp/stibnite-java-patrol-check/patrol.msav");
        SaveIO.write(save);SaveIO.load(save);
        processor=Vars.world.build(50,50);
        check(script(processor)!=null && script(processor).getClass().getSimpleName().equals("StibnitePatrolScript"),"Java script selection lost on save/load");
        index();run(2);
        check(Groups.unit.contains(unit->owns(unit,processor)),"Patrol did not recover units after save/load");
        Building removed=processor;processor.tile.setAir();
        check(!Groups.unit.contains(unit->owns(unit,removed)),"Removing processor did not release units");
        System.out.println("STIBNITE_JAVA_PATROL_PASS: dispersed global coverage, coverage-driven movement, nearby alerts, remote retention, safe movement, ownership, cleanup and save/load");
    }
}
