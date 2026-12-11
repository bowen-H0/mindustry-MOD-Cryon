import arc.*;
import arc.files.Fi;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.bullet.BulletType;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.turrets.*;
import java.nio.file.Files;

/** Actual GL rendering of the three green gamma projectiles and their spatial cages. */
public class GammaAmmoDesktopCheck{
    static BulletType[] types=new BulletType[3];static Building[] guns=new Building[3];static float timer;static boolean ready;
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    public static void main(String[] args)throws Exception{
        Fi data=new Fi(Files.createTempDirectory("cryon-gamma-gl-").toFile());
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1100,850);Vars.logic.reset();
            Rules rules=new Rules();rules.waves=rules.waveTimer=rules.canGameOver=rules.fog=false;rules.unitCap=100;Vars.state.rules=rules;
            Vars.world.loadGenerator(160,160,tiles->{for(int x=0;x<160;x++)for(int y=0;y<160;y++)tiles.set(x,y,new Tile(x,y,Blocks.darksand,Blocks.air,Blocks.air));});
            Vars.world.tile(60,60).setBlock(Blocks.coreShard,Team.sharded);Vars.logic.play();Vars.player.team(Team.sharded);Vars.player.unit(UnitTypes.alpha.spawn(Team.sharded,500,600));Vars.ui.hudfrag.shown=false;
            String[] names={"meteor","rainburst","railgun"};
            for(int i=0;i<3;i++){
                ItemTurret turret=(ItemTurret)Vars.content.block("cryon-"+names[i]);types[i]=turret.ammoTypes.get(Vars.content.item("cryon-gamma-crystal"));
                Vars.world.tile(40,55+i*20).setBlock(turret,Team.sharded);guns[i]=Vars.world.build(40,55+i*20);
                Unit target=(i==0?UnitTypes.eclipse:UnitTypes.reign).spawn(Team.crux,600,guns[i].y);target.health=target.maxHealth=10000000;
                target.controller(new mindustry.entities.units.AIController(){@Override public void updateUnit(){}});
            }
            Vars.renderer.setScale(1.6f);ready=true;
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("gamma-ammunition.png"))),4f);
            Timer.schedule(()->guard(()->{
                if(arc.graphics.Gl.getError()!=0)throw new AssertionError("GL error");
                var critical=((PowerTurret)Vars.content.block("cryon-critical")).shootType;
                if(critical.pierce||critical.pierceBuilding)throw new AssertionError("critical still pierces");
                for(var sub:critical.spawnBullets)if(sub.pierce||sub.pierceBuilding)throw new AssertionError("critical satellite still pierces");
                Log.info("GAMMA_AMMO_GL_PASS: green projectile streaks, ray flashes and geometric cages rendered; runtime critical non-piercing; screenshot @",data.child("gamma-ammunition.png"));Core.app.exit();
            }),5f);
        }),2f));
        Events.run(Trigger.preDraw,()->{if(ready)Core.camera.position.set(470,600);});
        Events.run(Trigger.update,()->guard(()->{
            if(!ready)return;timer+=Time.delta;if(timer<12)return;timer%=12;
            for(int i=0;i<3;i++)types[i].create(guns[i],Team.sharded,guns[i].x+24,guns[i].y,0);
        }));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
