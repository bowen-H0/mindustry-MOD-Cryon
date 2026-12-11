import arc.*;
import arc.files.Fi;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.TechTree;
import mindustry.game.EventType.ClientLoadEvent;
import java.nio.file.Files;

/** Real ClientLoad tree registration and native research dialog layout. */
public class ArcadiaResearchDesktopCheck{
    static Fi data;
    interface Checked{void run()throws Exception;}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-arcadia-research-gl-").toFile());
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);
            for(var child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);
            var planet=Vars.content.planet("cryon-arcadia");
            check(planet.techTree!=null&&TechTree.roots.contains(planet.techTree,true),"ClientLoad did not register Arcadia tree");
            check(planet.techTree.localizedName().equals("Arcadia")||planet.techTree.localizedName().equals("阿卡迪亚"),"Unlocalized tree root: "+planet.techTree.localizedName());
            Vars.ui.research.switchTree(planet.techTree);Vars.ui.research.show();
            Timer.schedule(()->guard(()->{
                check(Vars.ui.research.isShown()&&Vars.ui.research.lastNode==planet.techTree,"Native dialog selected wrong root");
                check(Vars.ui.research.nodes.size>=668,"Native research layout lost nodes: "+Vars.ui.research.nodes.size);
                check(arc.graphics.Gl.getError()==0,"Research rendering GL error");
                ScreenUtils.saveScreenshot(data.child("arcadia-research.png"));
                Log.info("ARCADIA_RESEARCH_GL_PASS: native Arcadia root selectable, localized, @ rendered nodes, screenshots @",Vars.ui.research.nodes.size,data);Core.app.exit();
            }),3f);
        }),2f));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
