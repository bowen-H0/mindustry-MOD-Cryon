import arc.*;
import arc.files.Fi;
import arc.graphics.g2d.TextureRegion;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.campaign.Accelerator;
import mindustry.world.blocks.payloads.BuildPayload;

/** Verify direct vanilla registration, native resource intake/building type, and native saves. */
public class IntergalacticAcceleratorCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){try{test();System.exit(0);}catch(Throwable error){error.printStackTrace();System.exit(1);}}
    static void test()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/native-accelerator-check"));Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(mod!=null&&!mod.hasContentErrors(),"Packaged content errors");
        for(Block b:Vars.content.blocks())b.uiIcon=new TextureRegion();
        for(var unit:Vars.content.units())unit.uiIcon=new TextureRegion();
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        Accelerator block=(Accelerator)Vars.content.block("cryon-intergalactic-accelerator");
        Accelerator original=(Accelerator)Blocks.interplanetaryAccelerator;
        check(block.getClass()==Accelerator.class,"Registration still uses a custom block class");
        check(block.size==15&&block.health>original.health&&block.scaledHealth==original.scaledHealth&&block.itemCapacity==original.itemCapacity,"Enlarged native block stats differ");
        check(block.powerBufferRequirement==original.powerBufferRequirement&&block.consPower.usage==original.consPower.usage,"Native power requirements differ");
        check(block.launchBlock==original.launchBlock&&block.chargeDuration==original.chargeDuration&&block.launchDuration==original.launchDuration,"Native launch settings differ");
        check(block.requirements.length==original.requirements.length,"Native construction requirements differ");
        for(int i=0;i<block.requirements.length;i++)check(block.requirements[i].equals(original.requirements[i]),"Construction material differs");
        check(!block.acceptsPayload&&!block.acceptsUnitPayloads&&!block.configurations.containsKey(String.class),"Custom payload or preview features remain");
        check(block.techNode!=null&&block.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing Aravis research");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(70,70,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.delta=1f;
        Vars.world.tile(35,35).setBlock(block,Team.sharded);
        Building build=Vars.world.build(35,35);
        check(build.getClass()==Accelerator.AcceleratorBuild.class,"Building still uses custom logic");
        var nativeBuild=(Accelerator.AcceleratorBuild)build;
        check(!nativeBuild.canLaunch(),"Native campaign launch check bypassed");
        for(var cost:original.launchBlock.requirements){
            check(nativeBuild.acceptItem(build,cost.item),"Native core construction material rejected");
            build.items.add(cost.item,cost.amount);
            check(!nativeBuild.acceptItem(build,cost.item),"Native core material capacity ignored");
        }
        check(!build.acceptPayload(build,new BuildPayload(Blocks.vault,Team.sharded)),"Native block accepts custom payload storage");
        build.configured(null,"preview");check(!nativeBuild.launching,"Removed preview command still active");
        nativeBuild.progress=0.5f;int total=build.items.total();
        Fi save=new Fi("/tmp/native-accelerator-check.msav");SaveIO.write(save);SaveIO.load(save);
        nativeBuild=(Accelerator.AcceleratorBuild)Vars.world.build(35,35);
        check(nativeBuild.progress==0.5f&&nativeBuild.items.total()==total,"Native state did not survive save/load");
        System.out.println("NATIVE_ACCELERATOR_CHECK_OK: direct native class/building, 15x15 placement, native materials/power/launch, no custom commands/payload storage, research and native saves");
    }
}
