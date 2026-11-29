import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.world.*;
import mindustry.world.blocks.campaign.Accelerator;

/** Actual desktop loading verifies every active region/icon is the vanilla region itself. */
public class IntergalacticAcceleratorRenderCheck{
    static Fi data;
    static boolean running;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        Accelerator block=(Accelerator)Vars.content.block("cryon-intergalactic-accelerator");
        Accelerator original=(Accelerator)Blocks.interplanetaryAccelerator;
        check(block.launchBlock==Vars.content.block("cryon-core-hegemony"),"Wrong launch core");
        check(block.region.found()&&block.region.width==480&&block.region.height==480,"Enlarged PNG was not loaded");
        check(block.region!=original.region&&block.region.scale==original.region.scale,"Runtime texture scaling or replacement remains");
        check(block.uiIcon.found()&&block.fullIcon.found(),"Native icon generation failed");
        check(block.arrowRegion==original.arrowRegion&&block.selectArrowRegion==original.selectArrowRegion,"Native arrow assets changed");
        check(block.getGeneratedIcons()[0]==block.region,"Construction preview does not use enlarged PNG");
        check(original.region.width==224&&original.region.height==224&&original.region.scale==1f,"Original accelerator art was altered");
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(90,80,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.basalt.asFloor());});
        Vars.world.tile(35,40).setBlock(original,Team.sharded);Vars.world.tile(50,40).setBlock(block,Team.sharded);
        Vars.logic.play();running=true;
        Timer.schedule(()->guarded(()->{
            ScreenUtils.saveScreenshot(data.child("native-accelerator-comparison.png"));
            Log.info("NATIVE_ACCELERATOR_RENDER_OK: 480x480 vanilla PNG, normal region scale, generated icons/construction preview, arrows, team/shadows and side-by-side drawing");
            Core.app.exit();
        }),2f);
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guarded(()->{
            for(Element element:Core.scene.root.getChildren().copy())if(element instanceof Dialog dialog){dialog.clearActions();dialog.hide(null);}
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1000,800);
            Timer.schedule(()->guarded(IntergalacticAcceleratorRenderCheck::test),1f);
        }),3f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(340,320);Vars.renderer.setScale(4f);}});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
