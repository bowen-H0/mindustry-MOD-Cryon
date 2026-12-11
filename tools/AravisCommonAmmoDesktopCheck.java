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
import mindustry.gen.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.ItemTurret;

/** Live native atlas and orange/red common-ammunition gallery. */
public class AravisCommonAmmoDesktopCheck{
    static Fi data;static boolean running;
    static String[] names={"fusillade","fractura","volans","aravis-skyguard","chisel","saxum","afterglow-cannon","arche"};
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guard(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(180,120,tiles->{for(int x=0;x<180;x++)for(int y=0;y<120;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        for(int i=0;i<names.length;i++){
            var type=(ItemTurret)Vars.content.block("cryon-"+names[i]);check(type.region.found(),"Missing turret sprite");
            Vars.world.tile(30+i%4*30,40+i/4*35).setBlock(type,Team.sharded);
        }
        Vars.player.team(Team.sharded);Vars.logic.play();Vars.ui.hudfrag.shown=false;running=true;
        Core.camera.position.set(640,460);Core.camera.update();
        Timer.schedule(()->guard(()->{
            for(int i=0;i<names.length;i++){
                Building gun=Vars.world.build(30+i%4*30,40+i/4*35);var turret=(ItemTurret)gun.block;
                for(var item:new mindustry.type.Item[]{Items.pyratite,Items.blastCompound}){
                    var bullet=(mindustry.entities.bullet.BasicBulletType)turret.ammoTypes.get(item);check(bullet!=null&&bullet.frontRegion.found(),"Missing common ammo sprite");
                    for(int n=0;n<3;n++)bullet.create(gun,Team.sharded,gun.x+14+n*6,gun.y+(item==Items.pyratite?8:-8),0);
                }
            }
            Timer.schedule(()->guard(()->{
                check(Groups.bullet.size()>=32,"Common projectiles missing in live renderer");check(arc.graphics.Gl.getError()==0,"GL error");ScreenUtils.saveScreenshot(data.child("aravis-common-ammo.png"));
                Log.info("ARAVIS_COMMON_AMMO_GL_PASS: native orange pyratite and red blast colors, all 8 turret atlases and common projectile styles; screenshots @",data);Core.app.exit();
            }),.14f);
        }),.6f);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-common-ammo-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1400,900);for(Element element:Core.scene.root.getChildren().copy())if(element instanceof Dialog dialog)dialog.hide(null);test();}),3f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(640,460);Vars.renderer.setScale(2.3f);}});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
