import arc.*;
import arc.files.Fi;
import arc.graphics.g2d.TextureRegion;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.heat.HeatBlock;
import java.nio.file.Files;

/** Disabled modules remain loadable without placement, power use, simulation or heat output. */
public class TokamakDisabledCheck{
    static final String[] names = {"vacuum-segment", "tf-vacuum-segment", "pf-field-coil",
        "central-solenoid", "vacuum-fuel-injector", "radiofrequency-heater", "divertor-segment"};
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    public static void main(String[] args){
        try{ run(); System.exit(0); }
        catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings(); Core.bundle = I18NBundle.createEmptyBundle();
        Fi data = new Fi(Files.createTempDirectory("cryon-tokamak-disabled-").toFile());
        Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init(); Core.settings.setJson(mindustry.io.JsonIO.json);
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        for(var b : Vars.content.blocks()) b.uiIcon = new TextureRegion();
        for(var i : Vars.content.items()) i.uiIcon = new TextureRegion();
        for(var l : Vars.content.liquids()) l.uiIcon = new TextureRegion();
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader()
            .loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);
        Timer.instance().clear();
        Vars.logic = new mindustry.core.Logic();
        Vars.world.loadGenerator(60, 40, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        for(int i = 0; i < names.length; i++){
            Block block = Vars.content.block("cryon-" + names[i]);
            check(block != null && !block.buildVisibility.visible() && !block.placeablePlayer
                && !block.inEditor && block.hideDatabase && block.hasBuilding() && block.techNode == null,
                "Module remains enabled: " + names[i]);
            check(!block.canPlaceOn(null, Team.sharded, 0), "New placement allowed");
            Vars.world.tile(8 + i * 6, 20).setBlock(block, Team.sharded);
            var build = Vars.world.build(8 + i * 6, 20);
            check(build != null && !build.shouldConsume(), "Disabled module requests power/resources: "
                + names[i] + " build=" + (build == null ? "missing" : build.getClass().getName()));
            build.efficiency = 1f;
            Object plasma = null;
            try{ plasma = build.getClass().getField("plasma").get(build); }
            catch(NoSuchFieldException ignored){}
            if(plasma != null){
                plasma.getClass().getField("deuterium").setFloat(plasma, 8f);
                plasma.getClass().getField("tritium").setFloat(plasma, 8f);
                plasma.getClass().getField("temperature").setFloat(plasma, 15f);
                plasma.getClass().getField("wallHeat").setFloat(plasma, 500f);
            }
            for(int tick = 0; tick < 60; tick++){ Time.delta = 1f; Time.time++; build.updateTile(); }
            if(plasma != null){
                check(plasma.getClass().getField("deuterium").getFloat(plasma) == 8f
                    && plasma.getClass().getField("temperature").getFloat(plasma) == 15f,
                    "Disabled module still simulates plasma");
            }
            if(build instanceof HeatBlock heat) check(heat.heat() == 0f, "Disabled module supplies heat");
        }
        SaveIO.write(data.child("modules.msav")); SaveIO.load(data.child("modules.msav"));
        for(int i = 0; i < names.length; i++){
            var build = Vars.world.build(8 + i * 6, 20);
            check(build != null && build.block.name.equals("cryon-" + names[i]) && !build.shouldConsume(),
                "Saved disabled module failed to load: " + names[i]);
            if(build instanceof HeatBlock heat) check(heat.heat() == 0f, "Saved heat output resumed");
        }
        check(Vars.content.block("cryon-deuterium-reactor").placeablePlayer, "Deuterium reactor was disabled");
        System.out.println("TOKAMAK_DISABLED_PASS: seven modules hidden/unplaceable/unresearched, no consumption/simulation/heat, native save/load retained, deuterium reactor unchanged");
    }
}
