import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.Blocks;
import mindustry.game.EventType.*;
import mindustry.world.blocks.environment.OreBlock;

/** Native texture atlas, item icon and editor ore rendering from the packaged mod. */
public class AravisUraniumRenderCheck{
    static Fi data;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable task){try{task.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        var item=Vars.content.item("cryon-uranium");var ore=(OreBlock)Vars.content.block("cryon-ore-uranium");
        check(item.uiIcon.found()&&item.fullIcon.found()&&item.fullIcon.width==32,"Missing uranium item sprite");
        check(ore.variantRegions.length==1&&ore.variantRegions[0].found()&&ore.variantRegions[0].width==32,"Missing ore variant sprite");
        check(item.localizedName.equals("铀")&&ore.localizedName.equals(item.localizedName),"Chinese localization missing");
        check(item.techNode!=null&&item.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Client research or database entry missing");
        Vars.ui.editor.show();Vars.ui.editor.clearActions();Vars.editor.beginEdit(40,35);
        Vars.editor.load(()->{
            for(var tile:Vars.world.tiles)tile.setFloor(Vars.content.block("cryon-dune-sand").asFloor());
            for(int x=12;x<=20;x++)for(int y=12;y<=20;y++)if((x-16)*(x-16)+(y-16)*(y-16)<=20)Vars.editor.tile(x,y).setOverlay(ore);
        });
        // The editor's native palette demonstrates both the resource overlay and item-derived icon.
        Vars.editor.drawBlock=ore;
        Timer.schedule(()->guarded(()->{
            Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child("uranium-ore-editor.png"));
            Log.info("ARAVIS_URANIUM_RENDER_PASS: 32x32 native item/ore atlas regions, Chinese names, client research/database and editor rendering");Core.app.exit();
        }),1.5f);
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guarded(()->{
            for(Element e:Core.scene.root.getChildren().copy())if(e instanceof Dialog d){d.clearActions();d.hide(null);}
            Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);
            Timer.schedule(()->guarded(AravisUraniumRenderCheck::test),1f);
        }),3f));mindustry.desktop.DesktopLauncher.main(args);
    }
}
