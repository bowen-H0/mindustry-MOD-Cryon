import arc.*;
import arc.files.Fi;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.world.Tile;
import java.nio.file.Files;

/** Real GL verification of simultaneous hull sectors and the four new wall atlas regions. */
public class EonMultiImpactDesktopCheck{
    static Unit boss;
    static Fi data;
    interface CheckedRunnable{void run()throws Exception;}
    static void guard(CheckedRunnable run){try{run.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    public static void main(String[] args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-multi-impact-gl-").toFile());
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1100,850);
            Vars.logic.reset();Rules rules=new Rules();rules.waves=rules.waveTimer=rules.canGameOver=false;rules.unitCap=100;Vars.state.rules=rules;
            Vars.world.loadGenerator(160,160,tiles->{for(int x=0;x<160;x++)for(int y=0;y<160;y++)tiles.set(x,y,new Tile(x,y,Blocks.darksand,Blocks.air,Blocks.air));});
            Vars.world.tile(80,80).setBlock(Blocks.coreShard,Team.sharded);
            Vars.logic.play();boss=Vars.content.unit("cryon-eon").spawn(Team.sharded,640,640);boss.rotation=90;
            Vars.player.team(Team.sharded);Vars.player.unit(UnitTypes.alpha.spawn(Team.sharded,640,640));Vars.renderer.setScale(0.7f);
            Vars.ui.hudfrag.shown=false;
            for(String name:new String[]{"gamma-crystal-wall","gamma-crystal-wall-large","perfect-lattice-wall","perfect-lattice-wall-large"})
                if(!Core.atlas.has("cryon-"+name))throw new AssertionError("Missing wall artwork: "+name);
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("eon-four-directions.png"))),2f);
            Timer.schedule(()->guard(()->{
                if(arc.graphics.Gl.getError()!=0)throw new AssertionError("GL error after multi-impact shield render");
                Log.info("EON_MULTI_IMPACT_GL_PASS: real shader array, four simultaneous directions, packed wall atlas; screenshot @",data.child("eon-four-directions.png"));
                Core.app.exit();
            }),5f);
        }),2f));
        Events.run(Trigger.preDraw,()->{if(boss!=null)Core.camera.position.set(boss.x,boss.y);});
        Events.run(Trigger.update,()->guard(()->{
            if(boss==null)return;
            boss.vel.setZero();boss.controlWeapons(false,false);boss.abilities[0].data=1;
            var record=boss.getClass().getMethod("recordBarrierHit",float.class);
            for(int i=0;i<4;i++)record.invoke(boss,i*90f);
        }));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
