import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.Fires;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.world.*;

/** Live atlas and fixed radial spray verification. */
public class FireSprinklerDesktopCheck{
    static Fi data;static Building sprinkler;static Block type;static boolean running,recorded;
    static mindustry.entities.bullet.LiquidBulletType waterShot;
    static int[][] spots={{55,50},{50,55},{45,50},{50,45},{60,50}};
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guard(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void screenshot(String name){ScreenUtils.saveScreenshot(data.child(name));}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");type=Vars.content.block("cryon-fire-sprinkler");
        try{waterShot=(mindustry.entities.bullet.LiquidBulletType)type.getClass().getField("waterShot").get(type);}catch(Exception error){throw new RuntimeException(error);}
        check(type.region.found()&&type.region.width==32&&type.size==1&&!type.rotate,"Missing fixed 1x1 sprite");
        check(type.techNodes.contains(n->n.planet==Vars.content.planet("cryon-arcadia"))&&type.techNodes.contains(n->n.rootNode!=null&&n.rootNode.planet==Vars.content.planet("cryon-aravis")),"Research missing");
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;Vars.state.rules.fire=true;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(100,100,tiles->{for(int x=0;x<100;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.world.tile(50,50).setBlock(type,Team.sharded);sprinkler=Vars.world.build(50,50);sprinkler.liquids.set(Liquids.water,30);
        Vars.player.team(Team.sharded);Vars.logic.play();Vars.ui.hudfrag.shown=false;running=true;
        Core.camera.position.set(400,400);Core.camera.update();
        for(var p:spots)Fires.create(Vars.world.tile(p[0],p[1]));
        Timer.schedule(()->guard(()->{
            for(int i=0;i<4;i++)check(!Fires.has(spots[i][0],spots[i][1]),"Live directional fire not extinguished");
            check(recorded&&sprinkler.liquids.get(Liquids.water)<30,"No actual spray/consumption observed: recorded="+recorded+", water="+sprinkler.liquids.get(Liquids.water));
            check(Groups.all.contains(e->e instanceof Puddle puddle&&puddle.liquid==Liquids.water),"No native water puddles in live world");
            screenshot("fire-sprinkler-cleared.png");Log.info("FIRE_SPRINKLER_GL_PASS: packed 1x1 fixed sprite, Aravis/Arcadia research, native water projectiles/puddles and contact-only four-direction suppression; screenshots @",data);Core.app.exit();
        }),3f);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-fire-sprinkler-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);for(Element child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);test();
        }),3f));
        Events.run(Trigger.update,()->{if(running)guard(()->{
            Core.camera.position.set(400,400);Core.camera.update();Vars.renderer.setScale(4f);
            if(!recorded&&Groups.bullet.contains(b->b.type==waterShot)){
                recorded=true;Timer.schedule(()->guard(()->screenshot("fire-sprinkler-spray.png")),.08f);
            }
        });});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
