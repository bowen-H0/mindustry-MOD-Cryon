import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.scene.Element;
import arc.scene.ui.Dialog;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.entities.Puddles;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.Tile;
import mindustry.world.blocks.power.ConsumeGenerator;
import mindustry.world.blocks.power.ConsumeGenerator.ConsumeGeneratorBuild;

/** Packaged mod recipe, native overflow and real-renderer check. */
public class InfestationReactorCheck{
    static Fi data;static ConsumeGenerator reactor;static ConsumeGeneratorBuild build;static Liquid ichor;static Item manganese,alloy;static boolean running,feed;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guard(Runnable code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void identify(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        reactor=(ConsumeGenerator)Vars.content.block("cryon-infestation-reactor");ichor=Vars.content.liquid("cryon-ichor");manganese=Vars.content.item("cryon-manganese");alloy=Vars.content.item("cryon-ashes-alloy");
        check(reactor.size==5&&reactor.explodeOnFull&&reactor.outputLiquid.liquid==ichor,"Native size/overflow/output configuration");
        check(reactor.explosionPuddleRange<=32&&reactor.explosionPuddles<=24&&reactor.explosionPuddleAmount<=40,"Overflow splashes too far or creates oversized pools");
        check(reactor.powerProduction==140&&Math.abs(reactor.outputLiquid.amount*60-20)<.01,"Rated output mismatch");
    }
    static void world(){
        Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;Vars.state.rules.lighting=false;
        Vars.world.loadGenerator(120,100,tiles->{for(int x=0;x<120;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);place();
    }
    static void place(){Vars.world.tile(65,50).setBlock(reactor,Team.sharded);build=(ConsumeGeneratorBuild)Vars.world.build(65,50);}
    static void fill(){build.items.set(manganese,20);build.items.set(alloy,20);build.liquids.set(Liquids.oil,80);}
    static void tick(){build.updateConsumption();build.updateTile();Time.update();}
    static int pools(){int count=0;for(var entity:Groups.all)if(entity instanceof Puddle puddle&&puddle.liquid==ichor)count++;return count;}
    static void headless(){
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();Core.settings.setDataDirectory(data);
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();Vars.logic=new Logic();identify();world();Time.setDeltaProvider(()->1f);
        check(build.acceptItem(null,manganese)&&build.acceptItem(null,alloy)&&!build.acceptItem(null,Items.coal),"Item input filter");
        check(build.acceptLiquid(null,Liquids.oil)&&!build.acceptLiquid(null,Liquids.water)&&!build.acceptLiquid(null,ichor),"Liquid input filter");
        tick();check(build.getPowerProduction()==0&&build.liquids.get(ichor)==0,"Empty reactor runs");
        build.items.set(manganese,20);build.items.set(alloy,20);tick();check(build.getPowerProduction()==0,"Missing oil still produces");
        fill();build.items.set(alloy,0);tick();check(build.getPowerProduction()==0,"Missing alloy still produces");
        fill();build.items.set(manganese,0);tick();check(build.getPowerProduction()==0,"Missing manganese still produces");
        fill();tick();check(build.items.get(manganese)==18&&build.items.get(alloy)==19,"Recipe does not consume both solids");
        check(Math.abs(build.liquids.get(Liquids.oil)-(80-80f/60))<.01&&Math.abs(build.liquids.get(ichor)-20f/60)<.01&&build.getPowerProduction()==140,"Oil/output rates wrong");
        for(int i=0;i<400;i++){build.liquids.set(Liquids.oil,80);build.liquids.set(ichor,0);tick();}
        check(build.items.get(manganese)==14&&build.items.get(alloy)==17&&!(build instanceof mindustry.world.blocks.heat.HeatBlock),"Three-second fuel cycle wrong or unwanted heat output");
        build.enabled=false;float oil=build.liquids.get(Liquids.oil),output=build.liquids.get(ichor);tick();check(build.getPowerProduction()==0&&build.liquids.get(Liquids.oil)==oil&&build.liquids.get(ichor)==output,"Disabled reactor wastes fuel/produces");
        build.enabled=true;fill();build.liquids.set(ichor,79.9f);tick();check(!build.isValid()&&pools()>0,"Full output did not explode and scatter Ichor");
        Vars.world.tile(68,50).setBlock(Blocks.titaniumWall,Team.sharded);Building unprotected=Vars.world.build(68,50);float health=unprotected.health;
        Puddles.deposit(unprotected.tile,ichor,60);ichor.update(Puddles.get(unprotected.tile));check(unprotected.health<health,"Destroyed reactor still suppresses Ichor");
        Log.info("INFESTATION_REACTOR_PASS: 5x5, exact three-input recipe and rates, all missing-input guards, native fuel cycle, power without heat, disabled state, blocked-output explosion and Ichor fallout");System.exit(0);
    }
    static void desktop(){
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);
            for(Element child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);
            identify();for(String suffix:new String[]{"","-bottom","-center","-middle","-glow","-heat","-top1","-top2"})check(Core.atlas.find(reactor.name+suffix).found(),"Missing sprite "+suffix);
            check(reactor.techNodes.contains(n->n.planet==Vars.content.planet("cryon-aravis")||(n.rootNode!=null&&n.rootNode.planet==Vars.content.planet("cryon-aravis")))&&reactor.techNodes.contains(n->n.planet==Vars.content.planet("cryon-arcadia")),"Aravis/Arcadia research missing");
            world();fill();running=feed=true;Vars.ui.hudfrag.shown=false;
            Vars.world.tile(68,50).setBlock(Blocks.titaniumWall,Team.sharded);Building protectedWall=Vars.world.build(68,50);protectedWall.health=protectedWall.maxHealth=1000000;
            Vars.world.tile(62,50).setBlock(Blocks.liquidVoid,Team.sharded);Vars.world.build(62,50).configured(null,ichor);
            Timer.schedule(()->guard(()->{
                check(build.isValid()&&build.getPowerProduction()>139,"Native live generation failed");ScreenUtils.saveScreenshot(data.child("infestation-running.png"));feed=false;Vars.world.tile(62,50).setAir();build.liquids.set(ichor,79.9f);
                Timer.schedule(()->guard(()->ScreenUtils.saveScreenshot(data.child("infestation-overflow.png"))),.25f);
                Timer.schedule(()->guard(()->{check(!build.isValid()&&pools()>0,"Native live overflow failed");check(arc.graphics.Gl.getError()==0,"GL error");ScreenUtils.saveScreenshot(data.child("infestation-fallout.png"));Log.info("INFESTATION_GL_PASS: all eight sprite layers, Aravis/fused research, live generation, native overflow with golden Ichor; screenshots @",data);Core.app.exit();}),1.4f);
            }),3f);
        }),3f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(520,400);Vars.renderer.setScale(3f);if(feed&&build.isValid()){fill();}}});
        mindustry.desktop.DesktopLauncher.main(new String[0]);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-infestation-check-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        if(args.length>0&&args[0].equals("--desktop"))desktop();else headless();
    }
}
