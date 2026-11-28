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
import mindustry.world.*;

/** Test the packaged one-shot director, guards, native roster and save checkpoints. */
public class EmergencyFleetCheck{
 static Building processor; static Fi data; static Class<?> scriptType;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static Object script()throws Exception{return processor.getClass().getField("script").get(processor);}
 static int phase()throws Exception{return scriptType.getField("phase").getInt(script());}
 static int mask()throws Exception{return scriptType.getField("spawnedMask").getInt(script());}
 static void ticks(int n){for(int i=0;i<n;i++){Time.delta=1;Time.time++;Vars.state.teams.updateTeamStats();processor.updateTile();}}
 static void world(){
  Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
  Vars.world.loadGenerator(320,280,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());});
  Vars.world.tile(80,70).setBlock(Blocks.coreShard,Team.sharded);
  Vars.world.tile(40,40).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(40,40);
  processor.configured(null,"emergency-fleet");Vars.state.set(State.playing);Vars.state.teams.updateTeamStats();
 }
 static void reload(String name)throws Exception{Fi save=data.child(name+".msav");SaveIO.write(save);SaveIO.load(save);Vars.state.set(State.playing);processor=Vars.world.build(40,40);}
 static float radius(){return ((mindustry.world.blocks.defense.turrets.Turret)Blocks.afflict).range*2f;}
 static Unit enemy(){return UnitTypes.flare.spawn(Team.crux,80*8+radius()-1f,70*8);}
 static int support(){return Groups.unit.count(u->u.team==Team.sharded&&!u.dead);}
 public static void main(String[] args){try{run();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void run()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();data=new Fi("/tmp/emergency-fleet-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();

  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  scriptType=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Script.EmergencyFleetScript");
  // Mirror the native mod init attachment without starting unrelated game UI features.
  Class<?> jump=scriptType.getClassLoader().loadClass("cryon.Type.SpaceJumpAbility");
  for(String name:new String[]{"cryon-charonia","cryon-libration","cryon-exotic","cryon-natica"})
   Vars.content.unit(name).abilities.add((mindustry.entities.abilities.Ability)jump.getConstructor().newInstance());
  Vars.logic=new Logic();world();
  check((float)scriptType.getMethod("detectionRadius").invoke(null)==radius(),"Radius must match two Afflict ranges");
  System.out.println("DETECTION_RADIUS_TILES="+radius()/Vars.tilesize);
  UnitTypes.flare.spawn(Team.crux,80*8+radius()+16f,70*8);ticks(20);check(phase()==0,"Distant enemy triggered");
  UnitTypes.flare.spawn(Team.derelict,80*8+30,70*8);UnitTypes.flare.spawn(Team.sharded,80*8+30,70*8);ticks(20);check(phase()==0,"Friendly/neutral triggered");
  Groups.unit.copy().each(Unit::remove);
  Vars.state.rules.tags.put("cryon-allied-teams",Integer.toString(Team.green.id));UnitTypes.flare.spawn(Team.green,80*8+30,70*8);ticks(20);check(phase()==0,"Alliance triggered");
  Unit threat=enemy();Vars.state.rules.editor=true;ticks(20);check(phase()==0,"Editor triggered");Vars.state.rules.editor=false;
  processor.enabled=false;ticks(20);check(phase()==0,"Disabled triggered");processor.enabled=true;
  Vars.state.set(State.paused);ticks(20);check(phase()==0,"Paused triggered");Vars.state.set(State.playing);
  Net old=Vars.net;Vars.net=new Net(null){@Override public boolean client(){return true;}};ticks(20);check(phase()==0,"Client triggered");Vars.net=old;
  ticks(1);check(phase()==1&&support()==18&&mask()==262143,"Fleet must arrive on the same tick as the dialogue");
  for(Unit u:Groups.unit)if(u.team==Team.sharded&&u.type.name.equals("cryon-libration")){
   boolean reconstructing=false;
   for(var ability:u.abilities)if(ability.getClass().getSimpleName().equals("SpaceJumpAbility"))
    reconstructing=(boolean)ability.getClass().getMethod("reconstructing").invoke(ability);
   check(reconstructing,"Support did not use the native fold skill reconstruction");
  }
  reload("dialogue");ticks(15);check(phase()==1&&support()==18,"Dialogue save repeated or delayed fleet");
  ticks(1000);check(phase()==4&&mask()==262143&&support()==18,"Wrong support roster/completion");
  String[] names={"charonia","libration","exotic","natica"};int[] counts={4,2,4,8};
  for(int i=0;i<names.length;i++){
   String name="cryon-"+names[i];int count=counts[i];
   check(Groups.unit.count(u->u.team==Team.sharded&&u.type.name.equals(name))==count,"Wrong quota for "+name);
  }
  check(Groups.unit.count(u->u.team==Team.sharded&&u.type.name.equals("cryon-syrinx"))==0,"Unwanted Syrinx");
  Unit[] fleet=Groups.unit.copy().select(u->u.team==Team.sharded).toArray(Unit.class);
  for(int i=0;i<fleet.length;i++)for(int j=i+1;j<fleet.length;j++)
   check(fleet[i].dst(fleet[j])>=(fleet[i].hitSize+fleet[j].hitSize)*0.5f,"Overlapping arrival formation");
  for(Unit u:Groups.unit)if(u.team==Team.sharded)check(u.type.flying&&u.type.targetAir&&u.flag==0&&!u.spawnedByCore,"Support role or ownership invalid");
  reload("complete");ticks(500);check(support()==18,"Completed save duplicated support");
  Groups.unit.copy().each(u->{if(u.team==Team.sharded)u.remove();});ticks(500);check(support()==0,"Casualties replenished");
  processor.configured(null,"example");processor.configured(null,"emergency-fleet");ticks(1000);check(support()==0,"Switching script rearmed team quota");
  Vars.world.tile(45,40).setBlock(processor.block,Team.green);processor=Vars.world.build(45,40);processor.configured(null,"emergency-fleet");ticks(1000);check(support()==0,"Second processor duplicated team support");
  world();Vars.state.rules.unitCapVariable=false;Vars.state.rules.unitCap=1;enemy();ticks(1100);check(mask()==1105&&support()==4&&phase()==3,"Native per-type cap ignored");
  reload("capped");Groups.unit.copy().each(u->{if(u.team==Team.sharded&&u.type.name.equals("cryon-charonia"))u.remove();});Vars.state.rules.unitCap=8;ticks(20);
  check(mask()==262143&&phase()==4&&support()==17,"Pending capped slot not resumed exactly once");
  System.out.println("EMERGENCY_FLEET_PASS: proximity, allies/neutral, editor/pause/disabled/client guards, same-tick dialogue/fold arrival and native reconstruction, friendly advanced anti-air roster, real dialogue/completion/capped saves, no casualty or repeated-processor duplicates, native cap resume");
 }
}
