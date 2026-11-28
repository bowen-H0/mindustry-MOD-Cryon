import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.GameState.State;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;

/** Isolated native render: radio, small friendly arrival, real controllable ships. */
public class EmergencyFleetRenderCheck{
 static Fi data;static Building processor;static Class<?> type;static Object script;static boolean ready,radio,arrival,done;
 static void guarded(Runnable r){try{r.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void test(){guarded(()->{
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
  Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.state.rules.lighting=false;
  Vars.state.rules.waveTimer=false;Vars.state.rules.fog=false;
  Vars.world.loadGenerator(160,140,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
  Vars.world.tile(80,70).setBlock(Blocks.coreShard,Team.sharded);
  Vars.world.tile(40,40).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(40,40);
  processor.configured(null,"emergency-fleet");
  try{script=processor.getClass().getField("script").get(processor);type=script.getClass();}catch(Exception e){throw new RuntimeException(e);}
  UnitTypes.flare.spawn(Team.crux,80*8+290,70*8);Vars.state.set(State.playing);
  Core.settings.put("backgroundpause",false);Vars.ui.hudfrag.shown=true;
  Vars.player.team(Team.sharded);Vars.player.set(80*8,70*8);Vars.renderer.setScale(1.5f);
  ready=true;
  Timer.schedule(()->guarded(()->{check(radio&&arrival&&done,"Incomplete simultaneous radio/fold/spawn screenshots");Log.info("EMERGENCY_FLEET_RENDER_PASS");Core.app.exit();}),18f);
 });}
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));
  repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.run(Trigger.update,()->{if(ready)Core.camera.position.set(80*8+40,70*8);});
  Events.run(Trigger.uiDrawEnd,()->guarded(()->{
   if(!ready)return;
   try{
    int phase=type.getField("phase").getInt(script);float elapsed=type.getField("elapsed").getFloat(script);
    if(!radio&&phase==1&&elapsed>160){ScreenUtils.saveScreenshot(data.child("radio.png"));radio=true;}
    if(!arrival&&phase==1&&elapsed>15){ScreenUtils.saveScreenshot(data.child("arrival.png"));arrival=true;}
    if(!done&&phase==4){check(Groups.unit.count(u->u.team==Team.sharded&&u.type.name.startsWith("cryon-"))==18,"Incorrect rendered roster");ScreenUtils.saveScreenshot(data.child("deployed.png"));done=true;}
   }catch(Exception e){throw new RuntimeException(e);}
  }));
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{
   for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}
   Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);Timer.schedule(EmergencyFleetRenderCheck::test,1f);
  }),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
