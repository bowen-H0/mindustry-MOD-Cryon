import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.world.*;
import mindustry.world.blocks.production.GenericCrafter;

/** Native atlas, research and powered production check. */
public class BlastCompoundSynthesizerDesktopCheck{
    static Fi data;static boolean running;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void guard(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        var type=(GenericCrafter)Vars.content.block("cryon-blast-compound-synthesizer");
        check(type.region.found()&&type.region.width==64&&type.outputItem.item==Items.blastCompound,"Missing native output or 2x2 sprite");
        check(type.techNodes.contains(n->n.planet==Vars.content.planet("cryon-arcadia"))&&type.techNodes.contains(n->n.rootNode!=null&&n.rootNode.planet==Vars.content.planet("cryon-aravis")),"Aravis/Arcadia research missing");
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(70,70,tiles->{for(int x=0;x<70;x++)for(int y=0;y<70;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.world.tile(30,30).setBlock(type,Team.sharded);var machine=(GenericCrafter.GenericCrafterBuild)Vars.world.build(30,30);
        machine.items.set(Items.pyratite,10);machine.items.set(Items.coal,10);machine.items.set(Vars.content.item("cryon-av-red-sand"),10);
        Vars.world.tile(30,32).setBlock(Blocks.powerSource,Team.sharded);
        Vars.player.team(Team.sharded);Vars.logic.play();Vars.ui.hudfrag.shown=false;running=true;Core.camera.position.set(244,244);Core.camera.update();
        Timer.schedule(()->guard(()->{
            check(machine.items.get(Items.blastCompound)>=1,"Live machine did not produce vanilla blast compound");check(arc.graphics.Gl.getError()==0,"GL error");
            ScreenUtils.saveScreenshot(data.child("blast-compound-synthesizer-running.png"));Vars.ui.content.show(type);
            Timer.schedule(()->guard(()->{ScreenUtils.saveScreenshot(data.child("blast-compound-synthesizer-stats.png"));Log.info("BLAST_COMPOUND_GL_PASS: 2x2 local sprite, native blast compound output, Aravis/Arcadia research, real powered production; screenshots @",data);Core.app.exit();}),.7f);
        }),2.5f);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-blast-compound-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);for(Element element:Core.scene.root.getChildren().copy())if(element instanceof Dialog dialog)dialog.hide(null);test();}),3f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(244,244);Vars.renderer.setScale(5f);}});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
