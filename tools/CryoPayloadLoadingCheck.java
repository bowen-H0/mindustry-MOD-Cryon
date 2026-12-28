import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.payloads.*;
import mindustry.world.blocks.payloads.PayloadLoader.PayloadLoaderBuild;
import java.nio.file.Files;

/** Packaged native loading/unloading, power gating and inventory backpressure. */
public class CryoPayloadLoadingCheck{
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    static void tick(PayloadLoaderBuild build, int count, float efficiency){
        for(int i = 0; i < count; i++){
            Time.delta = 1f; Time.time += 1f;
            build.efficiency = efficiency; build.power.status = efficiency;
            build.updateTile();
        }
    }
    static BuildPayload insert(PayloadLoaderBuild build, Block block){
        BuildPayload payload = new BuildPayload(block, Team.sharded);
        check(build.acceptPayload(build, payload), "Rejected " + block.name);
        build.handlePayload(build, payload); build.payVector.setZero();
        return payload;
    }
    public static void main(String[] args) throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings(); Core.bundle = I18NBundle.createEmptyBundle();
        Fi data = new Fi(Files.createTempDirectory("cryon-payload-loading-").toFile());
        Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        var mod = Vars.mods.locateMod("cryon");
        check(!mod.hasContentErrors(), "Packaged content errors");
        // Headless loading has no atlas; the planet UI registration requires icons.
        for(var block : Vars.content.blocks()) block.uiIcon = new arc.graphics.g2d.TextureRegion();
        for(var item : Vars.content.items()) item.uiIcon = new arc.graphics.g2d.TextureRegion();
        for(var liquid : Vars.content.liquids()) liquid.uiIcon = new arc.graphics.g2d.TextureRegion();
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);
        Timer.instance().clear();
        var loader = (PayloadLoader)Vars.content.block("cryon-cryo-payload-loader");
        var unloader = (PayloadUnloader)Vars.content.block("cryon-cryo-payload-unloader");
        check(loader.getClass() == PayloadLoader.class && unloader.getClass() == PayloadUnloader.class,
            "Machines must use native classes");
        check(loader.techNode.parent.content == Vars.content.block("cryon-cryo-constructor")
            && unloader.techNode.parent.content == loader, "Research chain missing");
        check(loader.shownPlanets.contains(Vars.content.planet("cryon-cryon"))
            && unloader.shownPlanets.contains(Vars.content.planet("cryon-cryon")), "Wrong planet");
        Vars.world.loadGenerator(40, 40, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        Vars.world.tile(10, 10).setBlock(loader, Team.sharded);
        Vars.world.tile(25, 10).setBlock(unloader, Team.sharded);
        var source = (PayloadLoaderBuild)Vars.world.build(10, 10);
        var sink = (PayloadLoaderBuild)Vars.world.build(25, 10);
        check(!source.acceptPayload(source, new BuildPayload(Blocks.coreNucleus, Team.sharded)), "Oversized payload accepted");
        var container = insert(source, Blocks.container);
        source.items.set(Items.copper, 40);
        tick(source, 10, 0f);
        check(container.build.items.empty(), "Loading without power");
        tick(source, 20, 1f);
        check(container.build.items.get(Items.copper) == 40 && source.items.empty(), "Item loading failed");
        source.payload = null;
        sink.handlePayload(sink, container); sink.payVector.setZero();
        tick(sink, 10, 0f);
        check(container.build.items.get(Items.copper) == 40, "Unloading without power");
        sink.items.set(Items.lead, unloader.itemCapacity);
        tick(sink, 10, 1f);
        check(container.build.items.get(Items.copper) == 40, "Full inventory lost cargo");
        sink.items.clear(); tick(sink, 20, 1f);
        check(container.build.items.empty() && sink.items.get(Items.copper) == 40, "Item unloading failed");
        check(!sink.acceptItem(source, Items.copper) && !sink.acceptLiquid(source, Liquids.water), "Unloader accepts loose input");
        var tank = insert(source, Blocks.liquidContainer);
        source.liquids.add(Liquids.water, 60f); tick(source, 3, 1f);
        check(Math.abs(tank.build.liquids.get(Liquids.water) - 60f) < 0.01f, "Liquid loading failed");
        source.payload = null; sink.payload = null;
        sink.handlePayload(sink, tank); sink.payVector.setZero(); tick(sink, 3, 1f);
        check(tank.build.liquids.get(Liquids.water) < 0.01f && sink.liquids.get(Liquids.water) > 59.99f,
            "Liquid unloading failed");
        var battery = insert(source, Blocks.battery);
        battery.build.power.status = 0f; tick(source, 3, 1f);
        check(battery.build.power.status > 0f, "Battery charging failed");
        float charge = battery.build.power.status;
        source.payload = null; sink.payload = null;
        sink.handlePayload(sink, battery); sink.payVector.setZero(); tick(sink, 1, 1f);
        check(battery.build.power.status < charge && sink.getPowerProduction() > 0f, "Battery unloading failed");
        System.out.println("CRYO_PAYLOAD_LOADING_PASS: native classes, research/planet, size limit, power gating, item/liquid/battery transfer and full-inventory pause");
        System.exit(0);
    }
}
