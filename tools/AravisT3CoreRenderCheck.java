import arc.*;import arc.files.Fi;import arc.scene.Element;import arc.scene.ui.Dialog;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.GameState.State;import mindustry.entities.units.AIController;import mindustry.game.*;import mindustry.game.EventType.*;import mindustry.gen.*;import mindustry.world.blocks.storage.CoreBlock;

/** Native three-tier core/drone textures, team tinting and client research/database registration. */
public class AravisT3CoreRenderCheck{
 static Fi data;static boolean ready;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guarded(Runnable r){try{r.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
 static void test(){guarded(()->{
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");CoreBlock t3=(CoreBlock)Vars.content.block("cryon-core-hegemony");var drone=Vars.content.unit("cryon-aravis-praetor");
  check(t3.region.found()&&t3.region.width==160&&t3.thruster1.found()&&t3.thruster2.found()&&Core.atlas.find("cryon-core-hegemony-team").found(),"Missing T3 core/team/landing artwork");
  check(drone.region.found()&&drone.region.width==80&&drone.cellRegion.found(),"Missing new engineering unit/cell artwork");check(t3.localizedName.equals("霸权核心")&&drone.localizedName.equals("执政"),"Missing Chinese localization");check(t3.techNode!=null&&t3.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing client tech tree entry");
  Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.state.rules.waveTimer=false;Vars.state.rules.lighting=false;
  Vars.world.loadGenerator(150,110,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.sand.asFloor());});Vars.state.set(State.playing);Vars.player.team(Team.sharded);Vars.player.set(550,440);Vars.ui.hudfrag.shown=true;Core.settings.put("backgroundpause",false);Vars.renderer.setScale(4f);
  String[] cores={"core-conquest","core-dominion","core-hegemony"};
  for(int i=0;i<3;i++){
   CoreBlock block=(CoreBlock)Vars.content.block("cryon-"+cores[i]);int x=43+i*22;Vars.world.tile(x,48).setBlock(block,Team.sharded);
   Unit u=block.unitType.spawn(Team.sharded,x*8,48*8+85);u.rotation=90;u.controller(new AIController(){@Override public void updateUnit(){unit.vel.setZero();}});
  }
  Vars.world.tile(109,48).setBlock(t3,Team.crux);Unit hostile=drone.spawn(Team.crux,109*8,48*8+85);hostile.rotation=90;hostile.controller(new AIController(){@Override public void updateUnit(){unit.vel.setZero();}});
  ready=true;
  Timer.schedule(()->guarded(()->{ScreenUtils.saveScreenshot(data.child("aravis-three-core-tiers.png"));Log.info("ARAVIS_T3_CORE_RENDER_PASS: 160px core/team/thruster assets, 80px engineering unit/cell, three-tier progression and second-team tint, native client research/localization");Core.app.exit();}),1.5f);
 });}
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.run(Trigger.update,()->{if(ready)Core.camera.position.set(605,425);});
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);Timer.schedule(AravisT3CoreRenderCheck::test,1f);}),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
