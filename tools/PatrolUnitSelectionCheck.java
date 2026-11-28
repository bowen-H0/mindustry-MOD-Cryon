import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;
import mindustry.*;import mindustry.content.*;import mindustry.game.*;import mindustry.gen.*;import mindustry.net.Net;import mindustry.world.*;
import mindustry.ai.types.*;import mindustry.io.SaveIO;
public class PatrolUnitSelectionCheck{
 static Building processor;static Class<?> scriptType;
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static Object script(Building b)throws Exception{return b.getClass().getField("script").get(b);}
 static boolean owns(Unit u,Building b){return u.controller() instanceof LogicAI a&&a.controller==b;}
 static void configure(String names){processor.configured(null,"patrol-units:"+names);}
 static void index(){Vars.state.teams.updateTeamStats();for(Team t:new Team[]{Team.sharded,Team.crux}){t.data().tree().clear();for(Unit u:Groups.unit)if(u.team==t)t.data().tree().insert(u);}}
 static void ticks(int n){for(int i=0;i<n;i++){Time.delta=1;Time.time++;processor.updateTile();}}
 public static void main(String[]args){try{run();System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void run()throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/patrol-unit-selection-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");

Core.settings.setJson(mindustry.io.JsonIO.json);
Vars.logic=new mindustry.core.Logic();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
Vars.world.loadGenerator(160,100,tiles->{for(int x=0;x<160;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));});
Vars.state.set(mindustry.core.GameState.State.playing);
Vars.world.tile(20,25).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(20,25);
Vars.world.tile(20,20).setBlock(Blocks.vault,Team.sharded);Vars.world.tile(130,20).setBlock(Blocks.vault,Team.sharded);
for(int y=0;y<100;y++)Vars.world.tile(70,y).setBlock(Blocks.copperWall,Team.sharded);
var flakType=Vars.content.unit("cryon-aravis-flak-car");
var planeType=Vars.content.unit("cryon-aravis-ash-kite");
Unit aa=flakType.spawn(Team.sharded,200,180),plane=planeType.spawn(Team.sharded,220,180);
Unit tank=Vars.content.unit("cryon-aravis-light-tank").spawn(Team.sharded,240,180);
plane.controller(new FlyingAI());
index();processor.configured(null,"stibnite-patrol");ticks(2);
check(owns(aa,processor)&&!owns(plane,processor),"Legacy default did not restrict recruitment to Stibnite");
configure("cryon-aravis-ash-kite,cryon-aravis-light-tank");index();ticks(2);
check(!owns(aa,processor)&&owns(plane,processor)&&owns(tank,processor),"Unit selection did not release excluded types or recruit flying/ground types");
String selected=(String)processor.config();Object before=script(processor);
configure("not-a-real-unit");check(processor.config().equals(selected)&&script(processor)==before,"Invalid unit selection changed configuration");
Vars.world.tile(25,25).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);Building copy=Vars.world.build(25,25);
copy.configured(null,selected);check(selected.equals(copy.config()),"Blueprint-style configuration lost selected unit types");copy.configured(null,"");
configure("cryon-aravis-ash-kite,cryon-aravis-light-tank,cryon-aravis-flak-car");index();ticks(2);
plane.set(200,180);aa.set(210,180);tank.set(220,180);
Unit enemyGround=UnitTypes.dagger.spawn(Team.crux,240,180),enemyAir=UnitTypes.flare.spawn(Team.crux,250,180);
index();ticks(2);
check(((LogicAI)aa.controller()).mainTarget==enemyAir,"AA unit selected a ground enemy");
check(((LogicAI)plane.controller()).mainTarget==enemyGround,"Ground-attack aircraft did not select a ground enemy");
check(((LogicAI)tank.controller()).mainTarget==enemyGround,"Ground unit did not select a supported ground target");
enemyGround.remove();index();ticks(2);
check(((LogicAI)plane.controller()).mainTarget==null&&((LogicAI)tank.controller()).mainTarget==null,"Incompatible ground-only units responded to an aircraft alert");
enemyAir.remove();configure("cryon-aravis-ash-kite");index();ticks(2);
check(owns(plane,processor)&&!owns(aa,processor)&&!owns(tank,processor),"Deselecting ground types did not release them");
Time.setDeltaProvider(()->1f);boolean crossed=false;
for(int tick=0;tick<1800;tick++){
 Time.update();Vars.state.teams.updateTeamStats();processor.updateTile();Vars.unitPhysics.begin();Groups.unit.updatePhysics();Groups.bullet.updatePhysics();Groups.unit.update();Groups.bullet.update();Groups.bullet.collide();
 if(plane.x>70*Vars.tilesize+30f)crossed=true;
 Thread.sleep(1);
}
check(crossed,"Selected aircraft could not fly over a continuous friendly wall to cover distant buildings");
String saved=(String)processor.config();Fi save=new Fi("/tmp/patrol-unit-selection-check/selection.msav");SaveIO.write(save);SaveIO.load(save);
processor=Vars.world.build(20,25);check(saved.equals(processor.config()),"Save/load lost unit selection");
index();ticks(2);check(Groups.unit.contains(u->u.type==planeType&&owns(u,processor)),"Selected aircraft not reclaimed after load");
configure("");ticks(2);check(!Groups.unit.contains(u->owns(u,processor)),"Empty selection did not release all patrol units");
System.out.println("PATROL_UNIT_SELECTION_PASS: legacy default, multi-select, default flying AI, role-aware targeting/alerts, physical flight across walls, blueprint config, save/load and deselection");
}}
