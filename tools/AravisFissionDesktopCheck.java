import arc.*;
import arc.files.Fi;
import arc.scene.*;
import arc.scene.ui.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.world.*;
import mindustry.world.blocks.power.NuclearReactor;
import mindustry.world.blocks.power.NuclearReactor.NuclearReactorBuild;

public class AravisFissionDesktopCheck{
    static Fi data;static NuclearReactor reactor;static NuclearReactorBuild core;static boolean running,cooled;static float cameraScale=3f;
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static int fires(){int count=0;for(var tile:Vars.world.tiles){var fire=mindustry.entities.Fires.get(tile);if(fire!=null&&fire.isAdded())count++;}return count;}
    static void gameplay(){
        Vars.ui.content.hide();Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.planet=Vars.content.planet("cryon-aravis");
        Vars.state.rules.env=mindustry.world.meta.Env.terrestrial|mindustry.world.meta.Env.oxygen;Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;Vars.state.rules.fire=true;
        Vars.world.loadGenerator(140,120,tiles->{
            var floor=Vars.content.block("cryon-aeolian-sand").asFloor();
            for(int x=0;x<140;x++)for(int y=0;y<120;y++)tiles.set(x,y,new Tile(x,y,floor,Blocks.air,Blocks.air));
            tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);tiles.get(65,60).setBlock(reactor,Team.sharded);
            for(int x=42;x<89;x+=8){tiles.get(x,66).setBlock(Blocks.titaniumWall,Team.sharded);tiles.get(x,66).build.health=tiles.get(x,66).build.maxHealth=1000000;}
        });
        core=(NuclearReactorBuild)Vars.world.build(65,60);core.items.set(reactor.fuelItem,30);core.liquids.set(Liquids.water,120);cooled=true;running=true;
        Vars.state.set(mindustry.core.GameState.State.playing);
        Timer.schedule(()->guard(()->{
            check(core.isValid()&&core.getPowerProduction()>89&&core.heat<.1f,"Cooled reactor failed in live world");
            ScreenUtils.saveScreenshot(data.child("aravis-fission-running.png"));cooled=false;cameraScale=1.25f;core.liquids.clear();core.heat=.99f;
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("aravis-fission-flash.png"))),.16f);
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("aravis-fission-shockwave.png"))),.6f);
            Timer.schedule(()->guard(()->{
                check(!core.isValid()&&fires()>0&&fires()<=6,"Only damaged buildings should burn");
                for(var tile:Vars.world.tiles)if(mindustry.entities.Fires.get(tile)!=null)check(tile.build!=null,"Empty ground fire");
                var zones=(arc.struct.Seq<?>)Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Type.RBMKReactor").getField("zones").get(null);
                check(zones.size==7,"RBMK fallout missing in live world");
                check(arc.graphics.Gl.getError()==0,"Reactor rendering GL error");
                ScreenUtils.saveScreenshot(data.child("aravis-fission-catastrophe.png"));
                Timer.schedule(()->guard(()->{
                    ScreenUtils.saveScreenshot(data.child("aravis-fission-lingering-cloud.png"));
                    Log.info("ARAVIS_FISSION_GL_PASS: native layers/research, cooled generation, green multi-phase explosion, damaged-building-only fire and seven RBMK fallout patches; screenshots @",data);Core.app.exit();
                }),3f);
            }),1.2f);
        }),2.5f);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-aravis-fission-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);
            for(Element child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);
            check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");reactor=(NuclearReactor)Vars.content.block("cryon-aravis-fission-reactor");
            check(reactor.region.found()&&reactor.region.width==128&&reactor.topRegion.found()&&reactor.lightsRegion.found(),"Missing 4x4 reactor layers");
            check(reactor.techNodes.contains(n->n.planet==Vars.content.planet("cryon-aravis")||(n.rootNode!=null&&n.rootNode.planet==Vars.content.planet("cryon-aravis")))&&reactor.techNodes.contains(n->n.planet==Vars.content.planet("cryon-arcadia")),"Aravis/fused research missing");
            Vars.ui.content.show(reactor);
            Timer.schedule(()->guard(()->{ScreenUtils.saveScreenshot(data.child("aravis-fission-stats.png"));gameplay();}),2f);
        }),2f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(520,480);Vars.renderer.setScale(cameraScale);if(cooled&&core!=null&&core.isValid()){core.items.set(reactor.fuelItem,30);core.liquids.set(Liquids.water,120);}}});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
