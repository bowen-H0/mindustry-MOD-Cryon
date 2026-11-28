import arc.*;import arc.files.Fi;import arc.scene.Element;import arc.scene.ui.Dialog;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.GameState.State;import mindustry.entities.abilities.*;import mindustry.entities.bullet.BasicBulletType;import mindustry.entities.units.AIController;import mindustry.game.*;import mindustry.game.EventType.*;import mindustry.gen.*;import mindustry.world.blocks.defense.ForceProjector;import mindustry.world.blocks.units.RepairTower;

/** Native sprite aliases, moving unit shields, repair station, hex projector and lightning impacts. */
public class AravisDefenseUpgradeRenderCheck{
 static Fi data;static boolean ready;static ForceProjector.ForceBuild projector;static RepairTower.RepairTowerBuild repair;static Unit nitrum,hematites,moly;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guarded(Runnable r){try{r.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
 static Unit unit(String name,float x,float y){Unit u=Vars.content.unit("cryon-"+name).spawn(Team.sharded,x,y);u.rotation=90;u.controller(new AIController(){@Override public void updateUnit(){unit.vel.setZero();}});for(var a:u.abilities)if(a instanceof ForceFieldAbility f)u.shield=f.max;else if(a instanceof ShieldArcAbility f)u.shield=f.max;return u;}
 static void test(){guarded(()->{
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.state.rules.waveTimer=false;Vars.state.rules.lighting=false;
  Vars.world.loadGenerator(120,110,tiles->{tiles.fill();for(var t:tiles)t.setFloor(Blocks.sand.asFloor());});
  var tower=(RepairTower)Vars.content.block("cryon-aravis-advanced-unit-repairer");var field=(ForceProjector)Vars.content.block("cryon-aravis-force-projector");
  check(tower.region.found()&&tower.glow.found()&&tower.uiIcon.found(),"Repair station artwork missing");check(field.region.found()&&field.topRegion.found()&&field.uiIcon.found(),"Projector artwork missing");
  Vars.world.tile(40,65).setBlock(tower,Team.sharded);repair=(RepairTower.RepairTowerBuild)Vars.world.build(40,65);
  Vars.world.tile(70,65).setBlock(field,Team.sharded);projector=(ForceProjector.ForceBuild)Vars.world.build(70,65);
  Vars.state.set(State.playing);Vars.player.team(Team.sharded);Vars.player.set(480,420);Vars.ui.hudfrag.shown=true;Core.settings.put("backgroundpause",false);Vars.renderer.setScale(2.5f);
  nitrum=unit("nitrum",300,350);hematites=unit("hematites",470,350);moly=unit("aravis-molybdenite",670,350);nitrum.health=1000;
  Unit overbear=unit("aravis-overbear",800,520);var missileType=overbear.type.weapons.first().bullet.spawnUnit;Unit missile=missileType.create(Team.sharded);missile.set(790,420);missile.rotation=90;missile.add();missile.shield=180;if(missile instanceof TimedKillc timed)timed.lifetime(999999f);
  missile.controller(new AIController(){@Override public void updateUnit(){unit.vel.setZero();}});
  ready=true;
  Timer.schedule(()->guarded(()->{
   var incoming=new BasicBulletType(0,80);incoming.init();incoming.load();
   for(Unit u:new Unit[]{nitrum,hematites,moly})incoming.create(null,Team.crux,u.x,u.y+35,270);
   var heavy=Vars.content.unit("cryon-aravis-deter").weapons.first().bullet;Bullet shot=heavy.create(null,Team.sharded,600,710,0);heavy.hit(shot,600,710);shot.remove();
   Timer.schedule(()->guarded(()->ScreenUtils.saveScreenshot(data.child("aravis-defense.png"))),0.12f);
   Timer.schedule(()->guarded(()->{ScreenUtils.saveScreenshot(data.child("aravis-defense-fields.png"));Log.info("ARAVIS_DEFENSE_UPGRADE_RENDER_PASS: original artwork preserved, native unit shields/repair/force projector and lightning impact");Core.app.exit();}),0.7f);
  }),2f);
 });}
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.run(Trigger.afterGameUpdate,()->{if(ready){projector.power.status=1;projector.efficiency=1;projector.broken=false;projector.warmup=1;projector.radscl=1;repair.power.status=1;repair.efficiency=1;repair.updateTile();}});
  Events.run(Trigger.update,()->{if(ready)Core.camera.position.set(530,490);});
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);Timer.schedule(AravisDefenseUpgradeRenderCheck::test,1f);}),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
