import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import java.util.HashSet;
import mindustry.*;
import mindustry.content.TechTree.TechNode;
import mindustry.game.EventType.ClientLoadEvent;

/** Native layout and screenshot in isolated campaign settings. */
public class AravisTechTreeRenderCheck{
    static Fi data;
    static void guard(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void unlock(TechNode n){n.content.quietUnlock();for(TechNode child:n.children)unlock(child);}
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            for(Element e:Core.scene.root.getChildren().copy())if(e instanceof Dialog d){d.clearActions();d.hide(null);}
            Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1400,1000);
            var planet=Vars.content.planet("cryon-aravis");unlock(planet.techTree);Vars.ui.planet.state.planet=planet;
            Vars.ui.research.show();Vars.ui.research.rebuildTree(planet.techTree);
            Timer.schedule(()->guard(()->{
                HashSet<String> positions=new HashSet<>();int visible=0;
                for(var node:Vars.ui.research.nodes)if(node.visible){visible++;if(!positions.add(node.x+","+node.y))throw new AssertionError("Overlapping nodes: "+node.node.content.name);}
                if(visible!=117)throw new AssertionError("Incomplete layout: "+visible);
                Vars.ui.research.view.setScale(0.55f);Vars.ui.research.view.lastZoom=0.55f;
                Timer.schedule(()->guard(()->{ScreenUtils.saveScreenshot(data.child("aravis-tech-tree.png"));Log.info("ARAVIS_TECH_TREE_RENDER_PASS: @ distinct visible nodes",visibleCount());Core.app.exit();}),1f);
            }),1f);
        }),4f));
        mindustry.desktop.DesktopLauncher.main(args);
    }
    static int visibleCount(){int count=0;for(var n:Vars.ui.research.nodes)if(n.visible)count++;return count;}
}
