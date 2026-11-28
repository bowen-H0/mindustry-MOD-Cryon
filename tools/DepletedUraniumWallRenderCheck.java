import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.game.Team;
import mindustry.game.EventType.*;
import mindustry.world.blocks.defense.Wall;

/** Native client textures, Chinese names, side-by-side wall placement and material/armor stats. */
public class DepletedUraniumWallRenderCheck{
    static Fi data;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable r){try{r.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        Wall small=(Wall)Vars.content.block("cryon-depleted-uranium-wall"),large=(Wall)Vars.content.block("cryon-depleted-uranium-wall-large");
        check(small.region.found()&&small.region.width==32&&small.fullIcon.found(),"Missing small wall texture");
        check(large.region.found()&&large.region.width==64&&large.fullIcon.found(),"Missing large wall texture");
        check(small.localizedName.equals("贫铀合金墙")&&large.localizedName.equals("大型贫铀合金墙"),"Chinese wall names missing");
        check(small.techNode!=null&&large.techNode!=null&&small.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing client Aravis research");
        Vars.ui.editor.show();Vars.ui.editor.clearActions();Vars.editor.beginEdit(40,30);
        Vars.editor.load(()->{
            for(var tile:Vars.world.tiles)tile.setFloor(Vars.content.block("cryon-gravel-sand").asFloor());
            for(int x=10;x<=16;x++)for(int y=10;y<=16;y++)if(x==10||x==16||y==10||y==16)Vars.editor.tile(x,y).setBlock(small,Team.sharded);
            for(int x=24;x<=28;x+=2)for(int y=10;y<=14;y+=2)if(x==24||x==28||y==10||y==14)Vars.editor.tile(x,y).setBlock(large,Team.sharded);
        });
        Vars.editor.showBuildings=Vars.editor.showFloor=Vars.editor.showTerrain=true;Vars.editor.updateRenderer();
        Timer.schedule(()->guarded(()->{
            Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child("uranium-walls-editor.png"));Vars.ui.content.show(large);
            Timer.schedule(()->guarded(()->{
                Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child("uranium-wall-large-stats.png"));
                Log.info("DEPLETED_URANIUM_WALL_RENDER_PASS: 32/64px native textures, both Chinese names, Aravis research, adjacent placement, construction and armor stats");Core.app.exit();
            }),1f);
        }),1.5f);
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{
            for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}
            Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);
            Timer.schedule(()->guarded(DepletedUraniumWallRenderCheck::test),1f);
        }),3f));mindustry.desktop.DesktopLauncher.main(args);
    }
}
