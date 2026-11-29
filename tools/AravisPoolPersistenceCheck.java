import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.game.EventType.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.world.*;

/** Filling generated pools must survive both Aravis load hooks and a real save reload. */
public class AravisPoolPersistenceCheck{
 static Fi data;static ClassLoader loader;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static long terrain(){long hash=1;for(Tile t:Vars.world.tiles)hash=hash*31+t.floorID();return hash;}
 static int pools(){int n=0;for(Tile t:Vars.world.tiles)if(t.floor().liquidDrop==Liquids.oil||t.floor().liquidDrop==Liquids.slag)n++;return n;}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();data=new Fi("/tmp/aravis-pool-persistence-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
  var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");loader=mod.main.getClass().getClassLoader();loader.loadClass("cryon.Content.AravisEnvironment").getMethod("init").invoke(null);
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.planet=Vars.content.planet("cryon-aravis");
  Vars.world.loadGenerator(140,120,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.sand.asFloor());});Vars.world.tile(70,60).setBlock(Blocks.coreShard,Team.sharded);Vars.state.set(State.playing);
  loader.loadClass("cryon.Content.AravisLiquidResources").getMethod("ensure",Tiles.class,Tile.class).invoke(null,Vars.world.tiles,Vars.world.tile(70,60));check(pools()>0,"Initial generation no longer creates resource pools");
  for(Tile t:Vars.world.tiles)if(t.floor().liquidDrop==Liquids.oil||t.floor().liquidDrop==Liquids.slag)t.setFloor(Blocks.sand.asFloor());check(pools()==0,"Pool fill fixture failed");long edited=terrain();
  Events.fire(new WorldLoadEvent());Events.fire(new SaveLoadEvent(false));check(terrain()==edited&&pools()==0,"World/save load hooks recreated filled pools");
  SaveIO.write(data.child("filled-pools.msav"));SaveIO.load(data.child("filled-pools.msav"));Vars.state.set(State.playing);check(terrain()==edited&&pools()==0,"Real save/load recreated filled pools");
  Vars.state.rules.editor=true;Events.fire(new WorldLoadEvent());check(terrain()==edited,"Opening editor rewrote terrain");
  System.out.println("ARAVIS_POOL_PERSISTENCE_PASS: initial deposits preserved, filled oil/slag pools remain filled through world hooks, save hooks, real save reload and editor load");
 }
}
