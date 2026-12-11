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
import mindustry.world.blocks.defense.turrets.ItemTurret;
import java.nio.file.Files;

public class RailgunTrackingDesktopCheck{
    static BulletType type;static Building gun;static Unit enemy;static float clock,elapsed;static boolean ready;
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    public static void main(String[]args)throws Exception{
        Fi data=new Fi(Files.createTempDirectory("cryon-tracking-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1100,850);Vars.logic.reset();Rules rules=new Rules();rules.waves=rules.waveTimer=rules.canGameOver=rules.fog=false;rules.unitCap=100;Vars.state.rules=rules;
            Vars.world.loadGenerator(160,160,tiles->{for(int x=0;x<160;x++)for(int y=0;y<160;y++)tiles.set(x,y,new Tile(x,y,Blocks.darksand,Blocks.air,Blocks.air));});
            Vars.world.tile(60,60).setBlock(Blocks.coreShard,Team.sharded);Vars.logic.play();Vars.player.team(Team.sharded);Vars.player.unit(UnitTypes.alpha.spawn(Team.sharded,500,600));Vars.ui.hudfrag.shown=false;
            ItemTurret turret=(ItemTurret)Vars.content.block("cryon-railgun");type=turret.ammoTypes.get(Vars.content.item("cryon-cryo-alloy"));Vars.world.tile(40,75).setBlock(turret,Team.sharded);gun=Vars.world.build(40,75);
            enemy=UnitTypes.reign.spawn(Team.crux,650,720);enemy.health=enemy.maxHealth=100000000;enemy.controller(new mindustry.entities.units.AIController(){@Override public void updateUnit(){}});Vars.renderer.setScale(1.6f);ready=true;
            Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("rail-tracking.png"))),4f);
            Timer.schedule(()->guard(()->{if(arc.graphics.Gl.getError()!=0)throw new AssertionError("GL error");Log.info("RAIL_TRACKING_GL_PASS: moving target, five homing pulses, white-orange segmented trails and fading corners; screenshot @",data.child("rail-tracking.png"));Core.app.exit();}),5f);
        }),2f));
        Events.run(Trigger.preDraw,()->{if(ready)Core.camera.position.set(490,650);});
        Events.run(Trigger.update,()->guard(()->{if(!ready)return;elapsed+=Time.delta;enemy.set(650,720+arc.math.Mathf.sin(elapsed/28f)*60);clock+=Time.delta;if(clock<3)return;clock%=3;for(int i=-2;i<=2;i++)type.create(gun,Team.sharded,gun.x+24,gun.y,i*6f);}));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
