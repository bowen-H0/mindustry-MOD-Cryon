import arc.*;
import arc.files.Fi;
import arc.math.geom.Vec3;
import arc.scene.ui.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.graphics.g3d.PlanetParams;
import mindustry.type.Planet;
import mindustry.ui.dialogs.BaseDialog;
import java.nio.file.Files;

/** Normal star-map list integration, persistent selection, visible Serpulo-style clouds/atmosphere. */
public class ArcadiaDesktopCheck{
    static Fi data;static BaseDialog library;static Planet arcadia,star;
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static PlanetParams state(BaseDialog dialog)throws Exception{return (PlanetParams)dialog.getClass().getField("state").get(dialog);}
    static void select(BaseDialog dialog)throws Exception{
        Events.fire(Trigger.uiDrawBegin);Core.scene.act();TextButton entry=dialog.find("cryon-arcadia-map-entry");
        check(entry!=null,"Arcadia missing from star map selector");
        check(dialog.find(e->e instanceof Label label&&label.getText().toString().equals(star.localizedName))!=null,"Caerion star-system heading missing");
        check(dialog.find("cryon-arcadia-observation")==null&&dialog.find("cryon-view-arcadia")==null,"separate preview controls remain");
        TextButton ordinary=dialog.find(e->e instanceof TextButton b&&b.getText().toString().equals(Vars.content.planet("serpulo").localizedName));
        check(ordinary!=null&&ordinary.parent.parent==entry.parent.parent,"Arcadia is not inside the existing planet selector");
        entry.fireClick();check(state(dialog).planet==arcadia,"normal list selection failed");
        check(Core.settings.getString("lastplanet","").equals(arcadia.name),"normal selection was not saved");
        Vars.universe.updateGlobal();state(dialog).camPos.set(arcadia.getLightNormal()).rotate(Vec3.Y,28).rotate(Vec3.Z,12).nor();
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-arcadia-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);
            for(var child:Core.scene.root.getChildren().copy())if(child instanceof Dialog d)d.hide(null);
            arcadia=Vars.content.planet("cryon-arcadia");star=Vars.content.planet("cryon-caerion");
            check(arcadia.mesh!=null&&arcadia.cloudMesh!=null&&star.mesh!=null,"meshes failed to load");
            var loader=Vars.mods.locateMod("unitlanuch").main.getClass().getClassLoader();var vars=loader.loadClass("ul.CVars");Object ui=vars.getField("cui").get(null);library=(BaseDialog)ui.getClass().getField("cplanet").get(ui);library.show();
            Timer.schedule(()->guard(()->select(library)),.6f);
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("arcadia-library.png"))),2f);
            var clouds=arcadia.cloudMesh;
            Timer.schedule(()->arcadia.cloudMesh=null,2.05f);
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("arcadia-terrain.png"))),2.2f);
            Timer.schedule(()->arcadia.cloudMesh=clouds,2.3f);
            Timer.schedule(()->guard(()->{library.hide(null);library.show();}),2.4f);
            Timer.schedule(()->guard(()->{
                check(state(library).planet==arcadia,"reopening star map lost selected Arcadia");
                library.hide(null);library.getClass().getField("lockPlanetReplace").setBoolean(null,true);Vars.ui.planet.show();
            }),3f);
            Timer.schedule(()->guard(()->select(Vars.ui.planet)),3.6f);
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("arcadia-native.png"))),5f);
            Timer.schedule(()->guard(()->{
                check(arcadia.hasGrid()&&arcadia.isLandable()&&arcadia.getStartSector().preset==Vars.content.sector("cryon-arcadia-verdant-riverside"),"first campaign site missing");
                check(arcadia.hasAtmosphere&&arcadia.atmosphereRadOut>=.2f,"visible atmosphere missing");
                check(arc.graphics.Gl.getError()==0,"GL error");
                Log.info("ARCADIA_GL_PASS: normal native/library star-system list, no preview buttons, persistent Arcadia selection, animated teal-white cloud layers and cyan atmosphere, named riverbank starting site; screenshots @",data);Core.app.exit();
            }),5.5f);
        }),2f));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
