import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.meta.Env;
import java.nio.file.Files;

public class NuclearExplosiveRecipeCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void tick(GenericCrafter.GenericCrafterBuild b,int count){for(int i=0;i<count;i++){Time.delta=1;Time.time++;b.power.status=1;b.updateConsumption();b.updateTile();}}
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-explosive-recipe-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"content errors");var loader=mod.main.getClass().getClassLoader();
        loader.loadClass("cryon.Features.CryonCampaignLayers").getMethod("configure").invoke(null);
        for(String tree:new String[]{"Cryon","Aravis","Porphyra"})loader.loadClass("cryon.TechTree."+tree+"TechTree").getMethod("load").invoke(null);
        Timer.instance().clear();loader.loadClass("cryon.Features.CryonCampaignLayers").getMethod("shareResearch").invoke(null);
        var block=(GenericCrafter)Vars.content.block("cryon-nuclear-explosive-assembler");
        var neutron=Vars.content.item("cryon-neutronite");var output=Vars.content.item("cryon-nuclear-explosive");
        check(block.techNode!=null&&block.techNode.parent.content==Vars.content.block("cryon-nuclear-byproduct-collector"),"research parent incorrect");
        var root=block.techNode;while(root.parent!=null)root=root.parent;
        check(root==Vars.content.planet("cryon-cryon").techTree,"factory belongs to another planet");
        check(block.outputItem.item==output&&block.outputItem.amount==4&&block.craftTime==240&&block.consPower.usage==20,"batch/power mismatch");
        Vars.world.loadGenerator(70,70,tiles->{for(int x=0;x<70;x++)for(int y=0;y<70;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        Vars.state.rules.sector=Vars.content.sector("cryon-cryon-sector-1").sector;
        Vars.world.tile(20,20).setBlock(block,Team.sharded);var b=(GenericCrafter.GenericCrafterBuild)Vars.world.build(20,20);
        check(block.canPlaceOn(Vars.world.tile(40,40),Team.sharded,0),"Cryon placement denied");
        tick(b,250);check(b.items.get(output)==0,"produced without resources");
        b.items.set(Items.fissileMatter,2);tick(b,250);check(b.progress==0&&b.items.get(Items.fissileMatter)==2,"produced without neutronite");
        b.items.set(neutron,1);b.items.set(Items.fissileMatter,0);tick(b,250);check(b.progress==0,"produced without fission products");
        b.items.set(Items.fissileMatter,2);Time.delta=1;b.power.status=0;b.updateConsumption();b.updateTile();check(b.progress==0,"produced without power");
        tick(b,241);check(b.items.get(output)==4&&b.items.get(neutron)==0&&b.items.get(Items.fissileMatter)==0,"actual recipe accounting failed");
        b.items.set(output,40);b.items.set(neutron,1);b.items.set(Items.fissileMatter,2);float progress=b.progress;tick(b,250);
        check(b.progress==progress&&b.items.get(neutron)==1&&b.items.get(Items.fissileMatter)==2,"full output consumed input");
        b.items.set(output,0);b.progress=.5f;
        for(String sector:new String[]{"landing","porphyra-landing"}){
            Vars.state.rules.sector=Vars.content.sector("cryon-"+sector).sector;
            check(!block.canPlaceOn(Vars.world.tile(40,40),Team.sharded,0),"off-planet placement allowed");
            tick(b,250);check(b.progress==.5f&&b.items.get(output)==0&&b.items.get(neutron)==1&&b.items.get(Items.fissileMatter)==2,"off-planet production allowed");
            b.efficiency=1;b.updateTile();check(b.progress==.5f,"stale efficiency bypassed planet restriction");
        }
        Vars.state.rules.sector=Vars.content.sector("cryon-depths-outpost").sector;Vars.state.rules.env=Env.terrestrial|Env.underwater;
        check(block.supportsEnv(Vars.state.rules.env)&&block.canPlaceOn(Vars.world.tile(40,40),Team.sharded,0),"underice factory unsupported");
        tick(b,121);check(b.items.get(output)==4,"underice production failed");
        Vars.state.rules.sector=null;check(block.canPlaceOn(Vars.world.tile(40,40),Team.sharded,0),"custom-map support lost");
        System.out.println("NUCLEAR_EXPLOSIVE_RECIPE_PASS: packaged factory/research, actual 2 fission products + 1 neutronite -> 4 output per 4s, power/input/full-buffer checks, Cryon and underice supported, Aravis/Porphyra placement and production blocked, custom maps supported");
    }
}
