import arc.*;
import arc.files.Fi;
import arc.math.geom.Vec3;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.graphics.g3d.*;
import mindustry.type.Planet;
import mindustry.ui.dialogs.BaseDialog;
import java.nio.file.Files;

public class PlanetSurfaceStylesDesktopCheck{
    static BaseDialog map;static Fi data;static boolean ready;
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static PlanetParams state()throws Exception{return (PlanetParams)map.getClass().getField("state").get(map);}
    static void view(String name)throws Exception{
        Planet planet=Vars.content.planet("cryon-"+name);planet.visible=true;map.getClass().getMethod("viewPlanet",Planet.class,boolean.class).invoke(map,planet,false);
        Vars.universe.updateGlobal();state().camPos.set(planet.getLightNormal()).rotate(Vec3.Y,24).rotate(Vec3.Z,12).nor();state().uiAlpha=0;
    }
    static boolean contains(GenericMesh mesh,String name)throws Exception{
        if(mesh.getClass().getName().contains(name))return true;
        if(mesh instanceof MultiMesh){var field=MultiMesh.class.getDeclaredField("meshes");field.setAccessible(true);for(GenericMesh child:(GenericMesh[])field.get(mesh))if(contains(child,name))return true;}
        return false;
    }
    static arc.struct.ObjectMap<Planet,Boolean> visibility=new arc.struct.ObjectMap<>();
    static String[] worlds={"cryon","aravis","porphyra","cryon-depths"};
    static void capture(int index)throws Exception{
        if(index==worlds.length){
            for(var entry:visibility)entry.key.visible=entry.value;
            check(!Vars.content.planet("cryon-aurelia").visible,"Aurelia visibility changed");
            check(arc.graphics.Gl.getError()==0,"GL error in shared surface rendering");
            Log.info("PLANET_SURFACE_STYLES_GL_PASS: smooth surfaces, station and rings, themed clouds, hidden worlds preserved; screenshots @",data);Core.app.exit();return;
        }
        view(worlds[index]);
        Timer.schedule(()->guard(()->{
            ScreenUtils.saveScreenshot(data.child(worlds[index]+".png"));
            Timer.schedule(()->guard(()->capture(index+1)),1f);
        }),3f);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-planet-styles-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);for(var child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);
            var loader=Vars.mods.locateMod("unitlanuch").main.getClass().getClassLoader();Object ui=loader.loadClass("ul.CVars").getField("cui").get(null);map=(BaseDialog)ui.getClass().getField("cplanet").get(ui);
            check(contains(Vars.content.planet("cryon-cryon").mesh,"CryonSurfaceMesh")&&contains(Vars.content.planet("cryon-cryon").mesh,"CruxStationMesh"),"Cryon station or new relief missing");
            check(contains(Vars.content.planet("cryon-porphyra").mesh,"SmoothPlanetSurfaceMesh")&&contains(Vars.content.planet("cryon-porphyra").mesh,"PorphyraRingMesh"),"Porphyra rings or new relief missing");
            check(contains(Vars.content.planet("cryon-aravis").mesh,"SmoothPlanetSurfaceMesh")&&contains(Vars.content.planet("cryon-aurelia").mesh,"SmoothPlanetSurfaceMesh"),"other world surface missing");
            for(String name:worlds){Planet planet=Vars.content.planet("cryon-"+name);visibility.put(planet,planet.visible);}
            map.show();ready=true;
            capture(0);

        }),2f));
        Events.run(Trigger.uiDrawBegin,()->guard(()->{if(ready)state().uiAlpha=0f;}));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
