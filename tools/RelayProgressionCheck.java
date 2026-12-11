import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.net.Net;
import mindustry.world.meta.BuildVisibility;
import java.nio.file.Files;

/** Capture event, existing-save recovery and retired-terminal progression checks. */
public class RelayProgressionCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-relay-check-").toFile());
        Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlanuch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"mod content errors");
        var loader=mod.main.getClass().getClassLoader();
        for(String name:new String[]{"cryon.Features.CryonCampaignLayers","cryon.TechTree.CryonTechTree","cryon.TechTree.AravisTechTree","cryon.TechTree.PorphyraTechTree"})
            loader.loadClass(name).getMethod(name.endsWith("Layers")?"configure":"load").invoke(null);
        Timer.instance().clear();
        var layers=loader.loadClass("cryon.Features.CryonCampaignLayers");layers.getMethod("shareResearch").invoke(null);
        var progress=loader.loadClass("cryon.Story.StoryProgress");progress.getMethod("install").invoke(null);
        var relay=Vars.content.sector("cryon-relay-32a");var outpost=Vars.content.sector("cryon-depths-outpost");
        var terminal=Vars.content.block("cryon-quantum-communication-computer");
        check(terminal.buildVisibility==BuildVisibility.hidden&&!terminal.placeablePlayer&&!terminal.configurable&&terminal.techNode==null,"terminal remains available");
        check(!terminal.canPlaceOn(null,Team.sharded,0),"retired terminal allows placement");
        var legacy=terminal.newBuilding();check(!(boolean)legacy.getClass().getMethod("ready").invoke(legacy),"legacy terminal remains active");
        check(outpost.locked(),"outpost unlocked before relay capture");
        var capture=outpost.techNode.objectives.find(o->o instanceof Objectives.SectorComplete);
        check(capture!=null&&((Objectives.SectorComplete)capture).preset==relay&&!capture.complete(),"outpost missing relay capture objective");
        Core.settings.put("cryon-story-underground",true);layers.getMethod("unlockRoute").invoke(null);
        check(outpost.locked(),"obsolete agreement bypassed capture");
        check(!(boolean)progress.getMethod("undergroundUnlocked").invoke(null),"uncaptured relay counted as captured");
        Core.assets=new arc.assets.AssetManager();Saves saves=new Saves();
        relay.sector.save=saves.new SaveSlot(data.child("relay-fixture.msav"));
        relay.sector.info.hasCore=true;relay.sector.info.waves=false;relay.sector.info.attack=true;
        progress.getMethod("publish").invoke(null);check(outpost.locked(),"active enemy base unlocked outpost");
        relay.sector.info.attack=false;progress.getMethod("publish").invoke(null);
        check(outpost.unlocked()&&capture.complete(),"existing captured relay save did not unlock outpost");
        outpost.clearUnlock();Core.settings.remove("cryon-story-captured-relay-32a");Core.settings.remove("cryon-story-underground");
        Events.fire(new SectorCaptureEvent(relay.sector, false));
        check(outpost.unlocked()&&Core.settings.getBool("cryon-story-underground"),"capture event failed to unlock alliance route");
        for(var node:mindustry.content.TechTree.all)for(var objective:node.objectives)
            if(objective.getClass().getSimpleName().equals("UndergroundObjective"))check(objective.complete(),"underwater technology still requires terminal");
        Core.settings.load();check(Core.settings.getBool("cryon-story-captured-relay-32a"),"capture progress not saved");
        System.out.println("RELAY_PROGRESSION_PASS: terminal retired, capture-only outpost, old agreement cannot bypass, existing captured save recovery, capture event, underwater technology and persistence");
    }
}
