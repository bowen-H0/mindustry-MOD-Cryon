import arc.*;import arc.files.Fi;import arc.scene.Element;import arc.scene.ui.Dialog;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.game.EventType.*;import mindustry.world.*;import mindustry.world.blocks.payloads.PayloadBlock;

/** Native scene: factory artwork, top/out/input regions, icons and construction previews reuse the originals. */
public class AravisSiegeFactoriesRenderCheck{
 static Fi data;static boolean ready;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guard(Runnable action){try{action.run();}catch(Throwable t){Log.err(t);System.exit(1);}}
 static void test(){
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.fog=false;Vars.state.rules.lighting=false;
  Vars.world.loadGenerator(110,90,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.basalt.asFloor());});int[] xs={16,30,47,66,89};
  for(int i=0;i<5;i++){
   PayloadBlock factory=(PayloadBlock)Vars.content.block("cryon-aravis-siege-factory-"+(i+1)),source=(PayloadBlock)Vars.content.block("cryon-"+AravisSiegeFactoriesCheck.sprites[i]);
   check(factory.region==source.region&&factory.region.found(),"Base artwork is not reused T"+(i+1));check(factory.topRegion==source.topRegion&&factory.topRegion.found(),"Top artwork differs T"+(i+1));
   check(factory.outRegion==source.outRegion&&factory.inRegion==source.inRegion&&factory.outRegion.found(),"Payload connection artwork differs T"+(i+1));
   check(factory.uiIcon.found()&&factory.fullIcon.found(),"Missing factory icons T"+(i+1));check(factory.getGeneratedIcons()[0]==source.region,"Construction preview does not use existing artwork");
   Vars.world.tile(xs[i],58).setBlock(source,Team.sharded,1);Vars.world.tile(xs[i],34).setBlock(factory,Team.sharded,1);
  }
  check(Vars.content.planet("cryon-aravis").techTree.children.size>0,"Missing research tree");Vars.player.team(Team.sharded);Vars.player.set(420,360);Vars.state.set(State.playing);Vars.renderer.setScale(1.7f);Core.settings.put("backgroundpause",false);ready=true;
  Timer.schedule(()->guard(()->{ScreenUtils.saveScreenshot(data.child("siege-factory-artwork.png"));Log.info("ARAVIS_SIEGE_FACTORIES_RENDER_PASS: five direct factories reuse all corresponding mech base/top/connection textures and construction previews; icons found, actual native scene");Core.app.exit();}),2f);
 }
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.run(Trigger.update,()->{if(ready)Core.camera.position.set(420,360);});
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guard(()->{for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1200,850);Timer.schedule(()->guard(AravisSiegeFactoriesRenderCheck::test),1f);}),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
