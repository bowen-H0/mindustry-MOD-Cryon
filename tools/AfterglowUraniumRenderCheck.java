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
import mindustry.world.blocks.defense.turrets.ItemTurret;

/** Native atlas and compact mushroom-cloud/radiation presentation from the packaged ammo. */
public class AfterglowUraniumRenderCheck{
 static Fi data;static boolean ready;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guarded(Runnable task){try{task.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
 static void capture(String name){ScreenUtils.saveScreenshot(data.child(name));}
 static void test(){guarded(()->{
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.state.rules.waveTimer=false;Vars.state.rules.lighting=false;Vars.state.rules.fire=true;Vars.state.rules.env=mindustry.world.meta.Env.terrestrial|mindustry.world.meta.Env.oxygen;
  Vars.world.loadGenerator(100,90,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.sand.asFloor());});
  ItemTurret turret=(ItemTurret)Vars.content.block("cryon-afterglow-cannon");
  Vars.world.tile(35,45).setBlock(turret,Team.sharded);Building gun=Vars.world.build(35,45);
  var shell=turret.ammoTypes.get(Vars.content.item("cryon-uranium"));
  Vars.state.set(State.playing);Vars.player.team(Team.sharded);Vars.player.set(400,360);Vars.ui.hudfrag.shown=true;
  Vars.renderer.setScale(2.5f);Core.settings.put("backgroundpause",false);ready=true;
  var purge=(ItemTurret)Vars.content.block("cryon-purge");
  var red=purge.ammoTypes.get(Items.tungsten);
  Bullet main=red.create(gun,Team.sharded,340,450,0);main.vel.setZero();
  Timer.schedule(()->guarded(()->capture("purge-red.png")),0.3f);
  for(int i=0;i<3;i++)UnitTypes.reign.spawn(Team.crux,470+i*15,360+i*15);
  Timer.schedule(()->guarded(()->{
   Vars.state.teams.updateTeamStats();Team.crux.data().tree().clear();Groups.unit.each(u->{if(u.team==Team.crux)Team.crux.data().tree().insert(u);});
   Bullet b=shell.create(gun,Team.sharded,490,380,0);shell.despawned(b);b.remove();
   Timer.schedule(()->guarded(()->capture("uranium-shockwave.png")),0.2f);
   Timer.schedule(()->guarded(()->capture("uranium-mushroom.png")),0.75f);
   Timer.schedule(()->guarded(()->{Log.info("AFTERGLOW_URANIUM_RENDER_PASS");Core.app.exit();}),1.5f);
  }),1f);
 });}
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));
  repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.run(Trigger.update,()->{if(ready)Core.camera.position.set(410,370);});
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{
   for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}
   Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);Timer.schedule(AfterglowUraniumRenderCheck::test,1f);
  }),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
