import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.Puddles;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.CellLiquid;
import mindustry.world.Tile;

/** Real desktop renderer check for cellular Ichor, water attachment and burst effects. */
public class IchorLiquidDesktopCheck{
    static Fi data;static boolean running,capturedBurst;static float start;static Building wall;static CellLiquid ichor;
    static mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild processor;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void guarded(Runnable action){try{action.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void screenshot(String name){Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child(name));}
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        ichor=(CellLiquid)Vars.content.liquid("cryon-ichor");check(ichor.uiIcon.found(),"Missing existing Ichor icon");
        try{ichor.getClass().getField("burstInterval").setFloat(ichor,60f);}catch(Exception error){throw new RuntimeException(error);}
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;Vars.state.rules.lighting=false;Vars.state.rules.unitCap=100;
        Vars.world.loadGenerator(120,100,tiles->{for(int x=0;x<120;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,x>64&&x<75&&y>41&&y<61?Vars.content.block("cryon-ichor-pool"):x>64&&x<84&&y>39&&y<62?Blocks.water:Blocks.stone,Blocks.air,Blocks.air));});
        Vars.world.tile(20,20).setBlock(Blocks.coreShard,Team.sharded);Vars.player.team(Team.sharded);Vars.player.unit(UnitTypes.alpha.spawn(Team.sharded,420,440));
        Vars.world.tile(58,50).setBlock(Blocks.titaniumWallLarge,Team.sharded);wall=Vars.world.build(58,50);wall.health=wall.maxHealth=1000000;
        var pool=Vars.content.block("cryon-ichor-pool").asFloor();
        check(pool.uiIcon.found()&&pool.variantRegions.length==3,"Missing pool icon/variants");for(var region:pool.variantRegions)check(region.found(),"Missing pool variant");
        var neutralizer=Vars.content.block("cryon-ichor-neutralizer");
        for(String suffix:new String[]{"","-bottom","-spinner"})check(Core.atlas.find(neutralizer.name+suffix).found(),"Missing neutralizer layer "+suffix);
        check(Liquids.arkycite.uiIcon.found(),"Missing vanilla arkycite icon");
        check(neutralizer.techNodes.contains(n->n.planet==Vars.content.planet("cryon-arcadia"))&&neutralizer.techNodes.contains(n->n.rootNode!=null&&n.rootNode.planet==Vars.content.planet("cryon-aravis")),"Neutralizer research missing");
        Vars.world.tile(48,50).setBlock(neutralizer,Team.sharded);processor=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)Vars.world.build(48,50);processor.items.set(Items.lead,20);
        Vars.world.tile(48,52).setBlock(Blocks.powerSource,Team.sharded);
        Vars.world.tile(46,50).setBlock(Vars.content.block("cryon-aeolian-conduit"),Team.sharded,0);
        Vars.world.tile(50,50).setBlock(Blocks.liquidVoid,Team.sharded);Vars.world.build(50,50).configured(null,Liquids.arkycite);
        for(int x=54;x<=76;x+=4){Puddles.deposit(Vars.world.tile(x,50),ichor,65f);Puddles.deposit(Vars.world.tile(x,53),ichor,50f);}
        Vars.logic.play();Vars.ui.hudfrag.shown=false;Core.camera.position.set(520,410);Core.camera.update();start=Time.time;running=true;
        Timer.schedule(()->guarded(()->screenshot("ichor-cellular-water.png")),.8f);
        Timer.schedule(()->guarded(()->{
            check(capturedBurst,"No native liquid splash bullets observed");check(wall.health<999990,"No rendered-world building corrosion");
            check(processor.isValid()&&processor.totalProgress>30,"Native powered neutralizer never processed Ichor");
            boolean poolFloor=false;for(var tile:Vars.world.tiles)if(tile.floor()==pool&&tile.floor().liquidDrop==ichor)poolFloor=true;
            check(poolFloor,"Native Ichor pool floor disappeared");screenshot("ichor-after-bursts.png");
            Log.info("ICHOR_DESKTOP_PASS: native cellular rendering, water attachment, actual burst droplets, building corrosion, existing icon");Core.app.exit();
        }),4.5f);
    }
    public static void main(String[]args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guarded(()->{
            for(Element element:Core.scene.root.getChildren().copy())if(element instanceof Dialog dialog){dialog.clearActions();dialog.hide(null);}
            Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1200,850);
            Timer.schedule(()->guarded(IchorLiquidDesktopCheck::test),1f);
        }),3f));
        Events.run(Trigger.update,()->{if(running)guarded(()->{
            Core.camera.position.set(520,410);Vars.player.set(520,410);Vars.renderer.setScale(3.5f);
            Vars.world.build(46,50).liquids.set(ichor,24);
            // Maintain one continuously fed source, as with the boss trail, until a burst is observed.
            if(!capturedBurst){Puddle source=Puddles.get(Vars.world.tile(70,50));if(source!=null&&source.liquid==ichor)source.amount=65f;}
            if(!capturedBurst&&Groups.bullet.contains(b->b.type.getClass().getName().contains("IchorLiquid"))){capturedBurst=true;Timer.schedule(()->guarded(()->screenshot("ichor-burst.png")),.03f);}
        });});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
