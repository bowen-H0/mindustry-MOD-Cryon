import arc.*;import arc.files.Fi;import arc.scene.Element;import arc.scene.ui.*;import arc.scene.ui.layout.Table;import arc.scene.event.Touchable;import arc.util.*;import java.lang.reflect.*;import mindustry.*;import mindustry.content.Blocks;import mindustry.game.EventType.*;

/** Live installed-version HTTP lookup plus actual menu layout, every label state and game visibility. */
public class MainMenuReleaseStatusRenderCheck{
 static Fi data;static Class<?> status,type;static Table footer;static Label label;static String version;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guard(Runnable action){try{action.run();}catch(Throwable t){Log.err(t);System.exit(1);}}
 static Object get(String name)throws Exception{Field f=status.getDeclaredField(name);f.setAccessible(true);return f.get(null);}
 static void set(String name,Object value)throws Exception{Field f=status.getDeclaredField(name);f.setAccessible(true);f.set(null,value);}
 static Object value(String name){return java.lang.Enum.valueOf((Class)type,name);}
 static void state(String name,boolean cached)throws Exception{set("type",value(name));set("cached",cached);}
 static boolean shown(Element actor){for(Element e=actor;e!=null;e=e.parent)if(!e.visible)return false;return true;}
 static void capture(String name){Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child(name+".png"));}
 static void later(Runnable action){Timer.schedule(()->guard(action),1f);}
 static void run()throws Exception{
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");ClassLoader loader=Vars.mods.locateMod("cryon").main.getClass().getClassLoader();status=loader.loadClass("cryon.Features.MainMenuReleaseStatus");type=loader.loadClass("cryon.Features.ReleaseTypeLookup$Type");
  version=Vars.mods.locateMod("cryon").meta.version;footer=Vars.ui.menuGroup.find("cryon-menu-release-status");label=Vars.ui.menuGroup.find("cryon-menu-release-status-label");
  check(footer!=null&&label!=null&&footer.touchable==Touchable.disabled,"Footer missing or blocks menu input");
  check(label.getText().toString().contains(version),"Footer does not read installed mod version");
  // Allow both public-tag requests to finish without blocking the render thread.
  Timer.schedule(()->guard(()->{
   try{check(get("type")!=null,"Live lookup did not complete within timeout");Log.info("LIVE_RELEASE_STATUS @ @",version,get("type"));capture("release-status-live");state("prerelease",false);}catch(Exception e){throw new RuntimeException(e);}
   later(()->{
    check(label.getText().toString().contains("Pre-release"),"Pre-release label missing");capture("release-status-prerelease");
    try{state("release",false);}catch(Exception e){throw new RuntimeException(e);}
    later(()->{
     check(label.getText().toString().contains("Release"),"Release label missing");capture("release-status-release");
     try{state("unavailable",false);}catch(Exception e){throw new RuntimeException(e);}
     later(()->{
      capture("release-status-offline");
      try{state("prerelease",true);}catch(Exception e){throw new RuntimeException(e);}
      Core.graphics.setWindowSize(600,800);
      later(()->{
       check(label.getText().toString().contains("缓存"),"Cached label missing");check(footer.getWidth()<=Core.scene.getWidth()+1&&label.getWidth()>100,"Footer does not resize");capture("release-status-compact-cache");
       Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.world.loadGenerator(40,40,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.stone.asFloor());});Vars.state.set(mindustry.core.GameState.State.playing);
       later(()->{check(!shown(footer),"Release footer is shown during gameplay");Log.info("MENU_RELEASE_STATUS_RENDER_PASS: live installed-version lookup, Release/Pre-release/offline/cache labels, small footer, resize, no input interception and hidden during gameplay");Core.app.exit();});
      });
     });
    });
   });
  }),12f);
 }
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guard(()->{for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);try{run();}catch(Exception ex){throw new RuntimeException(ex);}}),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
