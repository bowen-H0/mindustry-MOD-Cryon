import arc.math.geom.Point2;
import arc.util.Time;
import cryon.Type.PayloadNode;
import cryon.Type.PayloadNode.PayloadNodeBuild;
import cryon.Type.PayloadCargoPlatform;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.world.*;
import mindustry.world.blocks.payloads.*;

/** Actual native payload interfaces, moving ownership, relay chains and in-flight world saves. */
public class PayloadNodeCheck extends PayloadCargoCheck {
    static PayloadNode node;
    static PayloadNodeBuild at(int x, int y){
        Vars.world.tile(x, y).setBlock(node, Team.sharded);
        PayloadNodeBuild build = (PayloadNodeBuild)Vars.world.build(x, y);
        build.efficiency = 1f;
        return build;
    }
    static void ticks(int count, PayloadNodeBuild... builds){
        for(int i = 0; i < count; i++) for(PayloadNodeBuild build : builds) build.updateTile();
    }
    public static void main(String[] args){
        try{ runNodes(); System.exit(0); }catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void runNodes() throws Exception {
        // Includes regression checks for the cargo-platform interfaces connected by these nodes.
        PayloadCargoCheck.run();
        node = (PayloadNode)Vars.content.block("cryon-payload-node");
        check(node != null && node.techNode != null && node.shownPlanets.contains(Vars.content.planet("cryon-cryon")), "Missing Cryon node research");
        check(!node.hasItems && node.hasPower, "Wrong node modules");
        Vars.logic.reset(); Vars.state.rules = new Rules(); Vars.state.rules.canGameOver = false;
        Vars.world.loadGenerator(100, 90, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        Vars.state.set(mindustry.core.GameState.State.playing); Time.delta = 1f;
        Vars.world.tile(10,30).setBlock(Blocks.payloadConveyor, Team.sharded);
        Vars.world.tile(60,30).setBlock(Blocks.payloadConveyor, Team.sharded);
        Building source = Vars.world.build(10,30), sink = Vars.world.build(60,30);
        PayloadNodeBuild a = at(25,30), b = at(45,30);
        a.configureAny(new Point2[]{new Point2(-15,0), new Point2(20,0)});
        b.configureAny(new Point2[]{new Point2(15,0)});
        check(a.links.size == 2 && a.config()[0].x == -15, "Relative links failed");
        check(!a.acceptItem(source, Items.copper) && a.acceptStack(Items.copper, 10, null) == 0, "Node accepts loose items");
        Vars.world.tile(25,60).setBlock(Blocks.payloadConveyor, Team.crux);
        check(!a.validLink(Vars.world.build(25,60)), "Hostile link accepted");
        Vars.world.tile(90,30).setBlock(Blocks.payloadConveyor, Team.sharded);
        check(!a.validLink(Vars.world.build(90,30)), "Out-of-range link accepted");
        check(!a.validLink(a), "Self link accepted");
        check(Blocks.scathe.size == 4 && a.acceptPayload(source, cargo(Blocks.scathe))
            && !a.acceptPayload(source, cargo(Blocks.coreNucleus)), "4x4 capacity failed");
        BuildPayload cargo = cargo(Blocks.copperWallLarge); cargo.build.health = 123f;
        source.handlePayload(source, cargo);
        a.efficiency = 0f; ticks(30, a, b);
        check(source.getPayload() == cargo && a.payload == null, "Unpowered node pulled cargo");
        a.efficiency = 1f; ticks(1, a);
        check(source.getPayload() == null && a.payload == cargo && a.flightTo == a.pos(), "Pull did not acquire real payload");
        ticks((int)node.chargeTime + 8, a);
        check(cargo.x() > source.x && cargo.x() < a.x && a.getPayload() == null && b.payload == null, "Incoming cargo teleported or exposed early");
        ticks((int)node.chargeTime + 30, a);
        check(a.flightTo == b.pos() && a.payload == cargo, "Relay flight did not start");
        // Native save while the building is between nodes.
        var data = arc.Core.settings.getDataDirectory();
        SaveIO.write(data.child("payload-node-flight.msav")); SaveIO.load(data.child("payload-node-flight.msav"));
        a = (PayloadNodeBuild)Vars.world.build(25,30); b = (PayloadNodeBuild)Vars.world.build(45,30);
        source = Vars.world.build(10,30); sink = Vars.world.build(60,30);
        a.efficiency = b.efficiency = 1f;
        check(a.flightTo == b.pos() && a.flightProgress > 0f && a.links.size == 2, "In-flight save state lost");
        check(((BuildPayload)a.payload).build.health == 123f, "Carried building state lost");
        ticks(160, a, b);
        check(a.payload == null && b.payload == null && sink.getPayload() instanceof BuildPayload,
            "Native source-node-node-output chain failed: a=" + a.payload + ", aFlight=" + a.flightTo + "/" + a.flightProgress
            + ", b=" + b.payload + ", bFlight=" + b.flightTo + "/" + b.flightProgress + ", sink=" + sink.getPayload()
            + ", sinkEnabled=" + sink.enabled + ", delta=" + Time.delta + ", efficiencies=" + a.efficiency + "/" + b.efficiency
            + ", bLinks=" + b.links + ", bSource=" + b.lastSource + ", bArrived=" + b.hasArrived()
            + ", valid=" + b.validLink(sink) + ", accepts=" + (b.payload != null && sink.acceptPayload(b,b.payload))
            + ", nativeProgress=" + ((mindustry.world.blocks.payloads.PayloadConveyor.PayloadConveyorBuild)sink).progress);
        check(((BuildPayload)sink.getPayload()).build.health == 123f && source.getPayload() == null, "Chain duplicated/lost payload state");
        sink.takePayload();
        // A receiver can fill after launch. Its new cargo must never be overwritten.
        BuildPayload waiting = cargo(Blocks.copperWallLarge), obstruction = cargo(Blocks.copperWall);
        a.handlePayload(source, waiting); a.payVector.setZero(); ticks(1, a);
        check(a.flightTo == b.pos(), "Blocked-flight setup failed");
        b.handlePayload(b, obstruction); b.payVector.setZero(); ticks(100, a);
        check(a.payload == waiting && a.flightProgress == 1f && b.payload == obstruction, "Full endpoint lost/overwrote cargo");
        b.takePayload(); ticks(1, a);
        check(a.payload == null && b.payload == waiting, "Blocked endpoint did not recover");
        b.takePayload();
        // Pause a beam on power loss; removing its destination safely returns its payload.
        BuildPayload retained = cargo(Blocks.copperWallLarge);
        a.handlePayload(source, retained); a.payVector.setZero(); ticks(8, a);
        float progress = a.flightProgress, charge = a.chargeProgress; a.efficiency = 0f; ticks(50, a);
        check(a.flightProgress == progress && a.chargeProgress == charge && a.payload == retained, "Unpowered beam advanced");
        a.efficiency = 1f; b.tile.remove(); ticks(1, a);
        check(a.flightTo == -1 && a.payload == retained && retained.x() == a.x, "Removed target discarded cargo");
        b = at(45,30); b.configureAny(new Point2[]{new Point2(15,0)});
        ticks(160, a, b); check(sink.getPayload() == retained, "Restored target did not recover"); sink.takePayload();
        // Native units can be relayed as payloads too.
        UnitPayload unit = new UnitPayload(UnitTypes.dagger.create(Team.sharded));
        source.handlePayload(source, unit); ticks(320, a, b);
        check(sink.getPayload() == unit && a.payload == null && b.payload == null, "Unit payload relay failed"); sink.takePayload();
        // Connect directly to the new cargo loader/unloading point.
        PayloadCargoPlatform loader = (PayloadCargoPlatform)Vars.content.block("cryon-cargo-payload-loader");
        PayloadCargoPlatform receiver = (PayloadCargoPlatform)Vars.content.block("cryon-cargo-payload-unload-point");
        var platform = place(45,50, loader, Team.sharded);
        b.configureAny(new Point2[]{new Point2(0,20)});
        BuildPayload toLoader = cargo(Blocks.copperWallLarge);
        b.handlePayload(b, toLoader); b.payVector.setZero(); ticks(100, b);
        check(platform.payload == toLoader && b.payload == null, "Node-to-loader transfer failed");
        var unload = place(25,50, receiver, Team.sharded);
        unload.handlePayload(unload, cargo(Blocks.copperWallLarge));
        a.configureAny(new Point2[]{new Point2(0,20), new Point2(20,0)});
        platform.payload = null; ticks(250, a, b);
        check(unload.payload == null && platform.payload != null, "Unloading-point-to-node relay failed");
        // Breaking a configured bridge in flight retains the single owned payload.
        platform.payload = null;
        a.handlePayload(source, cargo(Blocks.copperWall)); a.payVector.setZero(); ticks((int)node.chargeTime + 2, a);
        a.configureAny(null); ticks(1, a);
        check(a.links.isEmpty() && a.flightTo == -1 && a.payload != null, "Unlink discarded in-flight cargo");
        System.out.println("PAYLOAD_NODE_PASS: links/range/team, 4x4 limit, native building/unit payload chains, visible travel coordinates, power pause, blocked/removed/unlinked endpoints, in-flight save/load and cargo-platform integration");
    }
}
