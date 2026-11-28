import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.Blocks;
import mindustry.game.Team;
import mindustry.game.Rules;
import mindustry.core.GameState.State;
import mindustry.game.EventType.*;
import mindustry.world.blocks.production.SolidPump;

/** Native atlas, terrain efficiency, editor drawing and content statistics. */
public class AravisDeepWaterPumpRenderCheck{
    static Fi data;static SolidPump pump;static boolean running;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable r){try{r.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        pump=(SolidPump)Vars.content.block("cryon-aravis-deep-water-pump");
        check(pump.region.found()&&pump.region.width==96&&pump.uiIcon.found(),"Pump texture/icon missing");
        check(pump.getGeneratedIcons().length==1,"Flat sprite includes missing overlay icons");
        check(pump.techNode!=null&&pump.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing client research or planet ownership");
        Vars.ui.editor.show();Vars.ui.editor.clearActions();Vars.editor.beginEdit(55,40);
        String[] floors={"oasis-soil","vegetated-soil","aeolian-sand","dune-sand","gravel-sand","cracked-desert"};
        float[] coefficients={1f,.5f,.15f,.1f,.08f,.03f};
        Vars.editor.load(()->{
            for(var t:Vars.world.tiles)t.setFloor(Blocks.stone.asFloor());
            for(int i=0;i<floors.length;i++){
                var floor=Vars.content.block("cryon-"+floors[i]);check(floor.uiIcon.found(),"Missing floor sprite: "+floors[i]);
                int x=12+i%3*14,y=12+i/3*16;
                for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++)Vars.editor.tile(x+dx,y+dy).setFloor(floor.asFloor());
                Vars.editor.tile(x,y).setBlock(pump,Team.sharded);
                var build=(SolidPump.SolidPumpBuild)Vars.editor.tile(x,y).build;build.onProximityUpdate();
                check(Math.abs(build.boost-coefficients[i])<.00001f,"Client efficiency mismatch: "+floors[i]);
            }
        });
        Vars.editor.showBuildings=Vars.editor.showFloor=Vars.editor.showTerrain=true;Vars.editor.updateRenderer();
        Timer.schedule(()->guarded(()->{
            Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child("deep-pump-terrain-editor.png"));
            Vars.ui.content.show(pump);
            Timer.schedule(()->guarded(()->{
                Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child("deep-pump-stats.png"));
                gameplay();
            }),1f);
        }),1.5f);
    }
    static void gameplay(){
        Vars.ui.content.hide();Vars.ui.editor.hide();Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(55,40,tiles->{tiles.fill();for(var t:tiles)t.setFloor(Blocks.stone.asFloor());});
        String[] names={"oasis-soil","vegetated-soil","aeolian-sand","dune-sand","gravel-sand","cracked-desert"};
        for(int i=0;i<names.length;i++){
            int x=12+i%3*14,y=12+i/3*16;var floor=Vars.content.block("cryon-"+names[i]);
            for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++)Vars.world.tile(x+dx,y+dy).setFloor(floor.asFloor());
            Vars.world.tile(x,y).setBlock(pump,Team.sharded);Vars.world.tile(x+2,y).setBlock(Blocks.powerSource,Team.sharded);
        }
        Vars.state.set(State.playing);running=true;
        Timer.schedule(()->guarded(()->{
            for(int i=0;i<names.length;i++)check(Vars.world.tile(12+i%3*14,12+i/3*16).build.liquids.get(mindustry.content.Liquids.water)>0,"Powered pump inactive in actual game: "+names[i]);
            Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child("deep-pump-gameplay.png"));
            Log.info("ARAVIS_DEEP_PUMP_RENDER_PASS: 96px pump, new soils, research, six coefficients, exact-rate stats and powered native gameplay rendering");Core.app.exit();
        }),2f);
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{
            for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}
            Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1150,900);
            Timer.schedule(()->guarded(AravisDeepWaterPumpRenderCheck::test),1f);
        }),3f));Events.run(Trigger.update,()->{if(running){Core.camera.position.set(216,160);Vars.renderer.setScale(2.8f);}});mindustry.desktop.DesktopLauncher.main(args);
    }
}
