import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.entities.*;import mindustry.game.*;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.world.*;import mindustry.world.meta.Env;

/** Native oil floor/puddle ignition, authoring/authority guards and one-shot persistence. */
public class InitialOilIgnitionCheck{
 static Building processor;static Fi data;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void tick(){Time.delta=1;Time.time++;processor.updateTile();}
 static int fires(){return Groups.all.count(e->e instanceof Fire);}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();data=new Fi("/tmp/initial-oil-ignition-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.env=Env.terrestrial|Env.oxygen;Vars.state.rules.fire=true;
  Vars.world.loadGenerator(90,80,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);
  Vars.world.tile(30,30).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(30,30);processor.configured(null,"initial-oil-ignite");
  for(int x:new int[]{8,70})Vars.world.tile(x,20).setFloor(Blocks.tar.asFloor());Puddles.deposit(Vars.world.tile(20,45),Liquids.oil,40);Puddles.deposit(Vars.world.tile(50,45),Liquids.water,40);
  check(Puddles.get(Vars.world.tile(20,45))!=null,"Native oil puddle was not deposited");
  Vars.state.rules.editor=true;tick();check(fires()==0,"Editor ignited oil");Vars.state.rules.editor=false;Vars.state.set(State.paused);tick();check(fires()==0,"Pause ignited oil");Vars.state.set(State.playing);processor.enabled=false;tick();check(fires()==0,"Disabled script ignited oil");processor.enabled=true;
  Net net=Vars.net;Vars.net=new Net(null){@Override public boolean client(){return true;}};tick();check(fires()==0,"Client ignited oil");Vars.net=net;
  Vars.state.rules.fire=false;tick();check(fires()==0,"Disabled fire rule ignored");Vars.state.rules.fire=true;Vars.state.rules.env=Env.terrestrial;tick();check(fires()==0,"Oxygen-free world ignited oil");Vars.state.rules.env=Env.terrestrial|Env.oxygen;
  tick();check(fires()==3&&Fires.get(Vars.world.tile(8,20))!=null&&Fires.get(Vars.world.tile(70,20))!=null&&Fires.get(Vars.world.tile(20,45))!=null,"Did not ignite all oil floors and puddles across the map");check(Fires.get(Vars.world.tile(50,45))==null&&Fires.get(Vars.world.tile(40,40))==null,"Ignited water or bare ground");
  Puddles.deposit(Vars.world.tile(55,55),Liquids.oil,40);for(int i=0;i<120;i++)tick();check(Fires.get(Vars.world.tile(55,55))==null,"Repeated ignition after initial pass");
  SaveIO.write(data.child("oil.msav"));SaveIO.load(data.child("oil.msav"));Vars.state.set(State.playing);processor=Vars.world.build(30,30);
  for(var e:Groups.all.copy())if(e instanceof Fire)e.remove();tick();check(fires()==0,"Save/load rearmed ignition");
  System.out.println("INITIAL_OIL_IGNITION_PASS: distant oil floors and real oil puddles, no water/bare ignition, editor/pause/disabled/client/fire/oxygen guards, one opening pass and real save/load persistence");
 }
}
