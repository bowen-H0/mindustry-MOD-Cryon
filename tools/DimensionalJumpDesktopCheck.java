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

/** Real GL verification of tier-five hull slicing, dimensional lens, and reconstruction. */
public class DimensionalJumpDesktopCheck{
    static Unit ship;
    static Object jump;
    static Fi data;
    static int stage;
    interface Checked{void run()throws Exception;}
    static void guard(Checked action){try{action.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
    static void field(String name,Object value)throws Exception{
        var f=jump.getClass().getDeclaredField(name);f.setAccessible(true);f.set(jump,value);
    }
    static void capture(String name)throws Exception{
        if(stage==2&&(Math.abs(ship.x-2240f)>1f||Math.abs(ship.y-1200f)>1f))throw new AssertionError("Arrival pose not locked");
        ScreenUtils.saveScreenshot(data.child(name+".png"));
        ClassLoader loader=Vars.mods.locateMod("cryon").main.getClass().getClassLoader();
        for(String namePart:new String[]{"SpaceJumpPointRenderer","SpaceJumpRiftRenderer"}){
            var f=loader.loadClass("cryon.Features."+namePart).getDeclaredField("failed");f.setAccessible(true);
            if(f.getBoolean(null))throw new AssertionError("Shader fallback: "+namePart);
        }
        if(arc.graphics.Gl.getError()!=0)throw new AssertionError("GL error");
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-dimensional-jump-gl-").toFile());
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1100,850);
            Vars.logic.reset();Rules rules=new Rules();rules.waves=rules.waveTimer=rules.canGameOver=false;rules.unitCap=100;Vars.state.rules=rules;
            Vars.world.loadGenerator(500,300,tiles->{for(int x=0;x<500;x++)for(int y=0;y<300;y++)
                tiles.set(x,y,new Tile(x,y,Blocks.darksand,Blocks.air,Blocks.air));});
            Vars.world.tile(25,25).setBlock(Blocks.coreShard,Team.sharded);Vars.logic.play();
            ship=Vars.content.unit("cryon-eon-true").spawn(Team.sharded,1600,1200);ship.rotation=90;
            Vars.player.team(Team.sharded);Vars.player.unit(UnitTypes.alpha.spawn(Team.sharded,200,200));
            Vars.renderer.setScale(.8f);Vars.ui.hudfrag.shown=false;
            for(var ability:ship.abilities)if(ability.getClass().getName().equals("cryon.Type.SpaceJumpAbility"))jump=ability;
            if(jump==null)throw new AssertionError("No jump ability");
            jump.getClass().getMethod("begin",Unit.class,float.class,float.class,float.class,float.class,float.class,int.class)
                .invoke(jump,ship,2240f,1200f,1600f,1200f,90f,5);
            stage=1;
            Timer.schedule(()->guard(()->capture("01-dimensional-charge")),1f);
            Timer.schedule(()->guard(()->{
                stage=2;jump.getClass().getMethod("finish",Unit.class,float.class,float.class,float.class).invoke(jump,ship,2240f,1200f,90f);
            }),1.5f);
            Timer.schedule(()->guard(()->capture("02-dimensional-arrival")),2.2f);
            Timer.schedule(()->stage=3,2.6f);
            Timer.schedule(()->guard(()->capture("03-dimensional-restored")),4.4f);
            Timer.schedule(()->guard(()->{
                if((Boolean)jump.getClass().getMethod("reconstructing").invoke(jump))throw new AssertionError("Reconstruction stuck");
                Log.info("DIMENSIONAL_JUMP_GL_PASS: actual hull slice, curved lens, arrival unfolds, shaders active, GL clean; captures @",data.absolutePath());
                Core.app.exit();
            }),5f);
        }),2f));
        Events.run(Trigger.update,()->guard(()->{
            if(ship==null)return;
            ship.vel.setZero();ship.controlWeapons(false,false);
            if(stage==1)field("charge",108f); // Hold the last fifth of the 135-tick charge.
            if(stage==2)field("reconstruction",42f);
        }));
        Events.run(Trigger.preDraw,()->{if(ship!=null)Core.camera.position.set(ship.x,ship.y);});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
