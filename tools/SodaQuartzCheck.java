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
import java.nio.file.Files;

public class SodaQuartzCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void tick(GenericCrafter.GenericCrafterBuild b,int count){for(int i=0;i<count;i++){Time.delta=1;b.power.status=1;b.updateConsumption();b.updateTile();}}
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-soda-quartz-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlanuch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"mod content errors");
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        var block=(GenericCrafter)Vars.content.block("cryon-soda-quartz-crystallizer");
        var quartz=Vars.content.item("cryon-quartz");var soda=Vars.content.item("cryon-sodium-carbonate");
        check(block.techNode.parent.content==Vars.content.block("cryon-quartz-reactor"),"wrong research parent");
        check(block.techNode.objectives.contains(o->o instanceof Objectives.SectorComplete&&((Objectives.SectorComplete)o).preset==Vars.content.sector("cryon-laboratory-088")),"late-sector unlock missing");
        Vars.world.loadGenerator(40,40,tiles->{for(int x=0;x<40;x++)for(int y=0;y<40;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        Vars.world.tile(20,20).setBlock(block,Team.sharded);var b=(GenericCrafter.GenericCrafterBuild)Vars.world.build(20,20);
        b.liquids.set(Liquids.ozone,80);tick(b,10);check(b.progress==0,"ran without silicon");
        b.items.set(Items.silicon,40);b.liquids.set(Liquids.ozone,0);tick(b,10);check(b.progress==0,"ran without ozone");
        b.liquids.set(Liquids.ozone,80);Time.delta=1;b.power.status=0;b.updateConsumption();b.updateTile();check(b.progress==0,"ran without power");
        tick(b,119);check(b.items.get(quartz)==0,"base cycle too fast");tick(b,2);
        check(b.items.get(quartz)==8&&b.items.get(Items.silicon)==36,"base recipe failed without optional soda");
        b.progress=0;b.items.set(soda,1);tick(b,59);check(b.items.get(quartz)==8,"boosted cycle too fast");tick(b,2);
        check(b.items.get(quartz)==16&&b.items.get(Items.silicon)==32&&b.items.get(soda)==0,"double-speed recipe or booster consumption");
        b.progress=0;tick(b,60);check(b.items.get(quartz)==16&&b.progress>.49f&&b.progress<.51f,"speed did not return to normal after soda ran out");
        b.items.set(quartz,80);b.items.set(soda,2);float progress=b.progress,ozone=b.liquids.get(Liquids.ozone);tick(b,100);
        check(b.progress==progress&&b.items.get(soda)==2&&b.liquids.get(Liquids.ozone)==ozone,"full output wasted booster or ozone");
        System.out.println("SODA_QUARTZ_PASS: packaged registration/research, missing input/power, optional booster, twice speed, batch consumption, boost exhaustion and full-output pause");
    }
}
