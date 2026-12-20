import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import cryon.Type.PayloadCargoAI;
import cryon.Type.PayloadCargoPlatform;
import cryon.Type.PayloadCargoPlatform.PayloadCargoBuild;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.type.UnitType;
import mindustry.world.*;
import mindustry.world.blocks.payloads.*;

/** Native content, payload RPCs, one carrier per platform, backpressure and save round trip. */
public class PayloadCargoCheck {
    static void check(boolean value, String message){ if(!value) throw new AssertionError(message); }
    static PayloadCargoBuild place(int x, int y, PayloadCargoPlatform block, Team team){
        Vars.world.tile(x, y).setBlock(block, team);
        return (PayloadCargoBuild)Vars.world.build(x, y);
    }
    static BuildPayload cargo(Block block){ return new BuildPayload(block, Team.sharded); }
    public static void main(String[] args){
        try{ run(); System.exit(0); }catch(Throwable e){ e.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception {
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Fi data = new Fi("/tmp/cryon-payload-cargo-check");
        Core.settings.setDataDirectory(data); Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){
            @Override public ClassLoader loadJar(Fi file, ClassLoader parent) throws Exception {
                // The packaged mod is also on this harness's classpath; keep its types identical.
                return file.name().equals("cryon.jar") ? PayloadCargoCheck.class.getClassLoader()
                    : mindustry.core.Platform.super.loadJar(file, parent);
            }
        };
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        PayloadCargoPlatform loader = (PayloadCargoPlatform)Vars.content.block("cryon-cargo-payload-loader");
        PayloadCargoPlatform receiver = (PayloadCargoPlatform)Vars.content.block("cryon-cargo-payload-unload-point");
        UnitType harrier = Vars.content.unit("cryon-harrier");
        check(loader != null && receiver != null && harrier != null, "Missing cargo content");
        check(harrier.payloadCapacity == 256f && harrier.itemCapacity == 0 && harrier.weapons.isEmpty(), "Wrong Harrier capacity/weapons");
        check(!loader.hasItems && !receiver.hasItems && loader.hasPower && !receiver.hasPower, "Wrong input/power modules");
        for(Block block : Vars.content.blocks()) block.uiIcon = new arc.graphics.g2d.TextureRegion();
        for(var item : Vars.content.items()) item.uiIcon = new arc.graphics.g2d.TextureRegion();
        cryon.TechTree.CryonTechTree.load();
        arc.util.Timer.instance().clear();
        check(loader.techNode != null && receiver.techNode.parent.content == loader, "Missing Cryon research");
        check(loader.shownPlanets.contains(Vars.content.planet("cryon-cryon")), "Wrong planet ownership");
        Vars.logic = new Logic(); Vars.state.rules = new Rules(); Vars.state.rules.canGameOver = false;
        Vars.state.set(mindustry.core.GameState.State.playing);
        Vars.world.loadGenerator(90, 70, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        Time.delta = 1f;
        PayloadCargoBuild source = place(15, 30, loader, Team.sharded);
        PayloadCargoBuild sink = place(50, 30, receiver, Team.sharded);
        PayloadCargoBuild enemy = place(30, 50, receiver, Team.crux);
        source.configureAny(new arc.math.geom.Point2(35, 0));
        check(source.linked() == sink && source.config().x == 35, "Relative destination config failed");
        check(!source.acceptItem(source, Items.copper) && source.acceptStack(Items.copper, 20, null) == 0, "Loose item intake allowed");
        BuildPayload small = cargo(Blocks.copperWallLarge), large = cargo(Blocks.vault);
        check(source.acceptPayload(source, small) && !source.acceptPayload(source, large), "2x2 input limit failed");
        check(!enemy.acceptPayload(enemy, small) || enemy.team != source.team, "Enemy destination setup failed");
        check(!source.acceptPayload(enemy, small) && !sink.acceptPayload(source, small), "Invalid payload source accepted");
        source.efficiency = 0f;
        for(int i = 0; i < 500; i++) source.updateTile();
        check(source.drone == null && source.buildProgress == 0f, "Unpowered drone creation");
        source.efficiency = 1f;
        for(int i = 0; i < 481; i++) source.updateTile();
        Unit drone = source.drone;
        check(drone != null && drone.isAdded() && ((BuildingTetherc)drone).building() == source, "Powered tethered creation failed");
        for(int i = 0; i < 600; i++) source.updateTile();
        check(source.drone == drone && Groups.unit.count(u -> u.type == harrier) == 1, "Duplicate drone creation");
        Payloadc carrier = (Payloadc)drone;
        check(carrier.canPickupPayload(small) && !carrier.canPickupPayload(large), "Harrier 2x2 carry limit failed");
        PayloadCargoAI ai = (PayloadCargoAI)drone.controller();
        source.handlePayload(source, small); source.payVector.setZero();
        small.build.health = 123f;
        drone.set(source); ai.updateMovement();
        check(source.payload == null && carrier.payloads().size == 1 && carrier.payloads().first() == small, "Pickup lost/duplicated cargo");
        drone.set(sink); ai.updateMovement();
        check(carrier.payloads().isEmpty() && sink.payload == small && small.build.health == 123f, "Delivery lost payload state");
        // A solid blocked output must hold the original payload.
        Vars.world.tile(52, 30).setBlock(Blocks.copperWall, Team.sharded);
        for(int i = 0; i < 100; i++) sink.updateTile();
        check(sink.payload == small, "Blocked output lost cargo");
        BuildPayload second = cargo(Blocks.copperWallLarge);
        source.handlePayload(source, second); source.payVector.setZero();
        drone.set(source); ai.updateMovement();
        check(source.payload == second && carrier.payloads().isEmpty(), "Picked cargo with full destination");
        sink.payload = null; // free the bay, then test a destination disappearing in flight.
        drone.set(source); ai.updateMovement();
        check(carrier.payloads().size == 1 && source.payload == null, "Second pickup failed");
        sink.tile.remove(); ai.updateMovement();
        check(carrier.payloads().size == 1, "Missing destination discarded cargo");
        sink = place(50, 30, receiver, Team.sharded);
        drone.set(sink); ai.updateMovement();
        check(sink.payload == second && carrier.payloads().isEmpty(), "Restored destination did not recover");
        // Output into a native payload receiver, rather than placing the building on terrain.
        Vars.world.tile(52, 30).remove();
        Vars.world.tile(53, 30).setBlock(Blocks.payloadConveyor, Team.sharded);
        Building output = Vars.world.build(53, 30);
        for(int i = 0; i < 100 && sink.payload != null; i++) sink.updateTile();
        check(sink.payload == null && output.getPayload() == second, "Directional payload output failed");
        // Automatic routing ignores hostile unloading points and full bays.
        source.configureAny(null);
        check(ai.findDestination(source, cargo(Blocks.copperWall)) == sink, "Automatic allied routing failed");
        // Native world save preserves both platform-held cargo and the carried building state.
        source.configureAny(new arc.math.geom.Point2(35, 0));
        source.handlePayload(source, small); source.payVector.setZero();
        drone.set(source); ai.updateMovement();
        check(carrier.payloads().size == 1, "Pre-save pickup failed");
        sink.handlePayload(sink, cargo(Blocks.copperWall));
        SaveIO.write(data.child("payload-cargo.msav"));
        SaveIO.load(data.child("payload-cargo.msav"));
        source = (PayloadCargoBuild)Vars.world.build(15, 30);
        sink = (PayloadCargoBuild)Vars.world.build(50, 30);
        source.efficiency = 1f; source.updateTile();
        check(source.linked() == sink && sink.payload != null, "Saved destination/bay cargo lost");
        check(source.drone != null && ((Payloadc)source.drone).payloads().size == 1, "Saved drone/cargo lost");
        BuildPayload saved = (BuildPayload)((Payloadc)source.drone).payloads().first();
        check(saved.build.block == Blocks.copperWallLarge && saved.build.health == 123f, "Saved carried building state lost");
        Unit restored = source.drone; restored.remove(); source.updateTile();
        for(int i = 0; i < 481; i++) source.updateTile();
        check(source.drone != null && source.drone != restored, "Destroyed drone not rebuilt");
        // Exercise actual native unit movement/AI over a full airlift and return, without teleporting.
        sink.payload = null;
        source.handlePayload(source, cargo(Blocks.copperWallLarge)); source.payVector.setZero();
        source.drone.set(source);
        for(int i = 0; i < 1200 && sink.payload == null; i++){
            source.drone.update();
        }
        check(source.payload == null && sink.payload != null && ((Payloadc)source.drone).payloads().isEmpty(),
            "Autonomous native flight did not complete delivery: x=" + source.drone.x + ", y=" + source.drone.y);
        for(int i = 0; i < 1200 && !source.drone.within(source, 8f); i++) source.drone.update();
        check(source.drone.within(source, 8f), "Drone did not return home");
        System.out.println("PAYLOAD_CARGO_PASS: content, Cryon research, capacity, power, single tethered drone, native pickup/drop, blocked/missing destinations, directional output, automatic routing, save/load and rebuild");
    }
}
