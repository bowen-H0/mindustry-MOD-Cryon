import arc.*;
import arc.files.Fi;
import arc.graphics.g2d.Draw;
import arc.math.Mat;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.units.AIController;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.UnitType;
import mindustry.world.Tile;
import mindustry.world.blocks.units.Reconstructor;

/** Real desktop atlas, mech/weapon/effect drawing and reconstructor preview. Uses isolated data. */
public class MolybdeniteRenderCheck{
    static Fi data;
    static boolean running;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
        Vars.state.rules.waves=false;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(110,90,tiles->{
            for(int x=0;x<110;x++)for(int y=0;y<90;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));
        });
        UnitType type=Vars.content.unit("cryon-aravis-molybdenite");
        check(type.region.found()&&type.baseRegion.found()&&type.legRegion.found()&&type.cellRegion.found()
                &&type.uiIcon.found()&&type.fullIcon.found(),"Missing mech atlas art");
        for(var weapon:type.weapons)check(weapon.region.found(),"Missing cannon atlas art");
        check(type.techNode!=null&&type.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing Aravis research");
        Unit unit=type.spawn(Team.sharded,300,360);unit.rotation=0f;
        unit.controller(new AIController(){@Override public void updateMovement(){}});
        Unit target=UnitTypes.reign.spawn(Team.crux,460,360);
        target.health=target.maxHealth=10000000f;target.apply(StatusEffects.unmoving,100000);target.apply(StatusEffects.disarmed,100000);
        Vars.content.unit("cryon-hematites").spawn(Team.sharded,270,250).apply(StatusEffects.unmoving,100000);
        String[] factories={"heavy","ultimate"};
        for(int i=0;i<2;i++){
            Reconstructor block=(Reconstructor)Vars.content.block("cryon-aravis-"+factories[i]+"-mech-reconstructor");
            check(block.region.found()&&block.topRegion.found()&&block.inRegion.found()&&block.outRegion.found()&&block.fullIcon.found(),"Missing factory atlas art: "+block.name);
            Vars.world.tile(39+i*14,58).setBlock(block,Team.sharded);
        }
        Vars.player.team(Team.sharded);Vars.player.unit(UnitTypes.alpha.spawn(Team.sharded,230,210));
        Vars.logic.play();Vars.ui.hudfrag.shown=false;running=true;
        Timer.schedule(()->guarded(()->{
            Mat projection=new Mat(Draw.proj());Draw.proj(Core.camera);
            try{
                type.draw(unit);
                for(var weapon:type.weapons){
                    Bullet bullet=weapon.bullet.create(unit,unit.team,unit.x+70f,unit.y,0f);
                    weapon.bullet.draw(bullet);
                    weapon.bullet.shootEffect.at(unit.x,unit.y,0f);
                }
            }finally{Draw.reset();Draw.flush();Draw.proj(projection);}
            ScreenUtils.saveScreenshot(data.child("molybdenite-render.png"));
            Log.info("MOLYBDENITE_RENDER_OK: full native atlas, mech, twin cannons, fire pellets, two reconstructors and research");
            Core.app.exit();
        }),4f);
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guarded(()->{
            for(Element element:Core.scene.root.getChildren().copy())if(element instanceof Dialog dialog){dialog.clearActions();dialog.hide(null);}
            Core.graphics.setWindowSize(1200,850);
            Timer.schedule(()->guarded(MolybdeniteRenderCheck::test),1f);
        }),3f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(390,375);Vars.player.set(390,375);Vars.renderer.setScale(3f);}});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
