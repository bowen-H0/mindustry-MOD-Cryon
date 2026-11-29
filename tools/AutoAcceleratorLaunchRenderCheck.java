import arc.*;import arc.files.Fi;import arc.scene.Element;import arc.scene.ui.Dialog;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.game.EventType.*;import mindustry.gen.*;import mindustry.world.blocks.campaign.Accelerator;import mindustry.world.blocks.campaign.Accelerator.AcceleratorBuild;

/** Full native launch camera and animation, returning to the same map; actual runtime fog defaults. */
public class AutoAcceleratorLaunchRenderCheck{
 static Fi data;static AcceleratorBuild target;static Object rules;static boolean charging,flight;static int launchedFrames;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guard(Runnable action){try{action.run();}catch(Throwable t){Log.err(t);System.exit(1);}}
 static void test(){
  var planet=Vars.content.planet("cryon-aravis");check(!planet.campaignRuleDefaults.fog&&!planet.campaignRules.fog,"Aravis campaign fog defaults remain enabled");Rules applied=new Rules();applied.fog=true;planet.ruleSetter.get(applied);check(!applied.fog,"Aravis rule setter still forces fog");
  check(!planet.allowLaunchToNumbered,"Numbered sectors re-enabled");check(!Vars.content.planet("cryon-porphyra").visible&&!Vars.content.planet("cryon-porphyra").accessible,"Porphyra was exposed again");
  Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.teams.get(Team.malis).cheat=false;Vars.state.rules.fog=false;rules=Vars.state.rules;
  Vars.world.loadGenerator(110,95,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.basalt.asFloor());});
  Accelerator block=(Accelerator)Vars.content.block("cryon-intergalactic-accelerator");AutoAcceleratorLaunchCheck.accelerator=block;
  Vars.world.tile(35,35).setBlock(block,Team.malis);target=(AcceleratorBuild)Vars.world.build(35,35);AutoAcceleratorLaunchCheck.fill(target);AutoAcceleratorLaunchCheck.storage(target,44,35);
  Vars.world.tile(20,20).setBlock(Vars.content.block("cryon-java-processor"),Team.malis);Vars.world.build(20,20).configured(null,"auto-accelerator-launch");
  Vars.player.team(Team.sharded);Vars.player.set(80,80);Core.camera.position.set(80,80);Vars.state.set(State.playing);Core.settings.put("backgroundpause",false);
  Timer.schedule(()->guard(()->{
   check(target.launching&&Vars.renderer.isLaunching(),"Ready enemy accelerator did not start native cutscene");
   check(Core.camera.position.dst(target.x,target.y)<25,"Camera did not focus accelerator: "+Core.camera.position);
   ScreenUtils.saveScreenshot(data.child("auto-accelerator-charge.png"));charging=true;
  }),1f);
  Timer.schedule(()->guard(()->{ScreenUtils.saveScreenshot(data.child("auto-accelerator-flight.png"));flight=true;}),(block.chargeDuration+block.launchDuration*.45f)/60f);
  Timer.schedule(()->guard(()->{
   check(charging&&flight&&launchedFrames>20,"Launch animation did not render");check(!target.launching&&Vars.renderer.getLandTime()<=0,"Native cutscene never ended: target="+target.launching+", timer="+Vars.renderer.getLandTime());
   check(Vars.state.rules==rules&&Vars.state.rules.sector==null&&Vars.world.build(35,35)==target,"Departure changed map or sector");check(target.items.empty(),"Native departure did not consume materials");
   ScreenUtils.saveScreenshot(data.child("auto-accelerator-finished.png"));
   AutoAcceleratorLaunchCheck.fill(target);AutoAcceleratorLaunchCheck.storage(target,44,35);
   Timer.schedule(()->guard(()->{check(target.launching&&Vars.renderer.getLandTime()>0,"Second ready accelerator launch was blocked after the native camera ended");Log.info("AUTO_ACCELERATOR_RENDER_PASS: actual ready-immediate enemy departure, native camera/rings/Hegemony core/thrusters, same-map return and repeat departure, runtime Aravis fog off/numbered sectors off/Porphyra hidden");Core.app.exit();}),0.5f);
  }),target.launchDuration()/60f+3f);
 }
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.run(Trigger.update,()->{if(target!=null&&target.launching)launchedFrames++;});
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guard(()->{for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);Timer.schedule(()->guard(AutoAcceleratorLaunchRenderCheck::test),1f);}),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
