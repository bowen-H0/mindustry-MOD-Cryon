import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.math.geom.Vec2;
import arc.util.*;
import mindustry.*;
import mindustry.ai.types.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.logic.*;
import mindustry.net.Net;
import mindustry.type.UnitType;
import mindustry.world.*;
import mindustry.world.blocks.logic.LogicBlock.*;

/** Execute the distributable mlog in a real, non-privileged processor. */
public class StibnitePatrolLogicCheck{
    static LogicBuild processor;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team:new Team[]{Team.sharded,Team.crux,Team.green}){
            team.data().tree().clear();
            for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);
        }
    }
    static void run(int ticks){
        for(int t=0;t<ticks;t++){
            Time.delta=1f;Time.time+=1f;
            // Refresh radar caches like the normal AI tick, while keeping fixture units stationary.
            for(Unit unit:Groups.unit)if(unit.controller() instanceof LogicAI ai){
                var movement=ai.control;ai.control=LUnitControl.stop;
                ai.updateMovement();ai.control=movement;
            }
            for(int i=0;i<6;i++)processor.executor.runOnce();
        }
    }
    public static void main(String[] args)throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/stibnite-patrol-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        Vars.logic=new Logic();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;
        Vars.state.rules.logicUnitControl=true;
        Vars.world.loadGenerator(100,100,tiles->{
            for(int x=0;x<100;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));
        });
        Vars.logicVars.init();Vars.logicVars.update();
        UnitType type=Vars.content.unit("cryon-aravis-flak-car");
        check(type!=null && type.logicControllable,"Wrong unit constant");
        String code=new Fi("logic/aravis-stibnite-patrol.mlog").readString();
        var statements=LAssembler.read(code,false);
        check(statements.size>50 && !statements.contains(s->s.getClass().getSimpleName().equals("InvalidStatement")),"Invalid mlog statement");
        Vars.world.tile(50,50).setBlock(Blocks.hyperProcessor,Team.sharded);
        processor=(LogicBuild)Vars.world.build(50,50);
        Vars.world.tile(55,50).setBlock(Blocks.vault,Team.sharded);
        processor.links.add(new LogicLink(55,50,"vault1",true));
        Vars.world.tile(50,55).setBlock(Blocks.vault,Team.sharded);
        processor.links.add(new LogicLink(50,55,"vault2",true));
        Vars.world.tile(40,40).setBlock(Blocks.hyperProcessor,Team.sharded);
        LogicBuild other=(LogicBuild)Vars.world.build(40,40);
        Unit a=type.spawn(Team.sharded,400f,400f),b=type.spawn(Team.sharded,410f,400f);
        Unit flagged=type.spawn(Team.sharded,420f,400f);flagged.flag=77;
        Unit commanded=type.spawn(Team.sharded,430f,400f);
        CommandAI command=new CommandAI();commanded.controller(command);command.commandPosition(new Vec2(600f,600f));
        Unit occupied=type.spawn(Team.sharded,440f,400f);
        LogicAI busy=new LogicAI();busy.controller=other;occupied.controller(busy);
        Unit allied=type.spawn(Team.green,450f,400f);
        Unit playerUnit=type.spawn(Team.sharded,460f,400f);
        Player player=Player.create();player.team(Team.sharded);player.unit(playerUnit);
        index();processor.updateCode(code,false,null);processor.executor.team=Team.sharded;
        check(processor.executor.instructions.length>50 && !processor.executor.privileged,"Code failed to load in ordinary processor");
        run(300);
        check(a.controller() instanceof LogicAI && ((LogicAI)a.controller()).controller==processor,"First idle vehicle not recruited");
        check(b.controller() instanceof LogicAI && ((LogicAI)b.controller()).controller==processor,"Second idle vehicle not recruited");
        check(a.flag<0 && b.flag<0 && a.flag!=b.flag,"Vehicles not assigned separate patrol points");
        check(flagged.flag==77 && !(flagged.controller() instanceof LogicAI),"Stole flagged vehicle");
        check(commanded.controller()==command && command.hasCommand(),"Stole commanded vehicle");
        check(occupied.controller()==busy && busy.controller==other,"Stole another processor's vehicle");
        check(!(allied.controller() instanceof LogicAI),"Controlled a different team's vehicle");
        check(playerUnit.controller()==player,"Stole player-controlled vehicle");
        LogicAI patrol=(LogicAI)a.controller();
        check(patrol.control==LUnitControl.pathfind && !patrol.shoot,"Idle vehicle is not patrolling");
        double oldFlag=a.flag;a.set(patrol.moveX,patrol.moveY);index();run(180);
        check(a.flag!=oldFlag,"Patrol did not advance after arrival");
        Unit ground=UnitTypes.dagger.spawn(Team.crux,a.x+10f,a.y);index();run(180);
        check(!((LogicAI)a.controller()).shoot,"AA patrol fired at ground target");
        Unit enemy=UnitTypes.flare.spawn(Team.crux,a.x+20f,a.y);index();run(180);
        check(((LogicAI)a.controller()).mainTarget==enemy && ((LogicAI)a.controller()).shoot,"Did not engage aircraft");
        check(((LogicAI)a.controller()).control==LUnitControl.stop,"Vehicle chased aircraft instead of defending buildings");
        enemy.remove();index();run(180);
        check(!((LogicAI)a.controller()).shoot && ((LogicAI)a.controller()).control==LUnitControl.pathfind,"Patrol did not resume after aircraft left");
        processor.updateCode(code.replace("set enabled 1","set enabled 0"),false,null);run(300);
        check(a.flag==0 && b.flag==0 && !(a.controller() instanceof LogicAI) && !(b.controller() instanceof LogicAI),"Disable did not release owned vehicles");
        processor.links.clear();
        Vars.world.tile(60,60).setBlock(Blocks.coreShard,Team.sharded);
        processor.updateCode(code,false,null);run(300);
        check(processor.executor.optionalVar("guard").obj()==Vars.world.build(60,60),"No-link fallback did not guard own core");
        System.out.println("STIBNITE_PATROL_PASS: real mlog parsing, recruitment, ownership exclusions, route advance, air defense, resume, release and core fallback");
    }
}
