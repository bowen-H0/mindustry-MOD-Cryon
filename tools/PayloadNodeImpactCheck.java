import arc.math.geom.Point2;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import cryon.Type.PayloadNode.PayloadNodeBuild;
import java.io.*;
import java.util.Arrays;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.world.*;
import mindustry.world.blocks.payloads.*;

/** Real swept enemy collisions, cargo ownership, driver charge and old-save compatibility. */
public class PayloadNodeImpactCheck extends PayloadNodeCheck {
    static PayloadNodeBuild from, to;
    static void world(){
        Vars.logic.reset(); Vars.state.rules = new Rules(); Vars.state.rules.canGameOver = false;
        Vars.world.loadGenerator(80,70, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        Vars.state.set(mindustry.core.GameState.State.playing); Time.delta = 1f;
        from = at(15,30); to = at(45,30);
        from.configureAny(new Point2[]{new Point2(30,0)});
    }
    static Unit unit(int x, int y, Team team){
        Unit unit = UnitTypes.dagger.create(team); unit.set(x * 8f, y * 8f);
        unit.health = unit.maxHealth = 2000f; unit.add(); return unit;
    }
    static void indexUnits(){
        Groups.unit.tree().clear();
        for(Unit unit : Groups.unit) Groups.unit.tree().insert(unit);
    }
    static BuildPayload launch(){
        BuildPayload cargo = cargo(Blocks.copperWallLarge);
        from.handlePayload(from, cargo); from.payVector.setZero(); ticks(1, from);
        ticks(10, from);
        check(from.chargeProgress > 0f && from.chargeProgress < 1f && from.flightProgress == 0f
            && cargo.x() == from.x, "Cargo moved before driver charge completed: charge=" + from.chargeProgress
            + ", flight=" + from.flightProgress + ", destination=" + from.flightTo + ", cargoX=" + cargo.x() + ", origin=" + from.x);
        ticks((int)node.chargeTime, from);
        check(from.chargeProgress == 1f && from.flightProgress > 0f, "Charged cargo did not launch");
        return cargo;
    }
    public static void main(String[] args){
        try{ runImpact(); System.exit(0); }catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void runImpact() throws Exception {
        PayloadNodeCheck.runNodes();
        world();
        Unit friend = unit(22,30,Team.sharded), first = unit(30,30,Team.crux), second = unit(36,30,Team.crux);
        indexUnits(); BuildPayload cargo = launch(); ticks(180, from, to);
        check(friend.health == 2000f && first.health < 2000f && second.health == 2000f, "Wrong first enemy hit or friendly fire");
        check(cargo.build.dead && from.payload == null && to.payload == null && from.flightTo == -1, "Impact cargo was duplicated/delivered");
        float health = first.health; ticks(60, from, to); check(first.health == health, "Impact dealt repeated damage");

        // One long frame crosses the enemy completely; endpoint-only collision tests would miss it.
        world(); first = unit(30,30,Team.crux); indexUnits(); cargo = launch();
        Time.delta = 60f; ticks(1, from); Time.delta = 1f;
        check(first.health < 2000f && cargo.build.dead && to.payload == null, "High-delta sweep tunneled through enemy unit");

        world();
        Vars.world.tile(22,30).setBlock(Blocks.copperWall, Team.sharded);
        Vars.world.tile(30,30).setBlock(Blocks.copperWallLarge, Team.crux);
        Building friendlyWall = Vars.world.build(22,30), wall = Vars.world.build(30,30);
        wall.health = wall.maxHealth = 2000f; float friendlyHealth = friendlyWall.health;
        cargo = launch(); Time.delta = 60f; ticks(1, from); Time.delta = 1f;
        check(wall.health < 2000f && friendlyWall.health == friendlyHealth && cargo.build.dead, "Swept building collision/friendly filtering failed");

        world(); friend = unit(30,30,Team.sharded); Unit outside = unit(30,40,Team.crux); indexUnits();
        cargo = launch(); ticks(180, from, to);
        check(to.payload == cargo && !cargo.build.dead && friend.health == 2000f && outside.health == 2000f, "Clear/friendly corridor blocked");

        // Pulling from a remote output is also a physical flight and can be intercepted.
        world(); from.tile.setBlock(Blocks.payloadConveyor, Team.sharded);
        Building input = Vars.world.build(15,30);
        to.configureAny(new Point2[]{new Point2(-30,0)});
        first = unit(30,30,Team.crux); indexUnits(); cargo = cargo(Blocks.copperWallLarge);
        input.handlePayload(input,cargo); ticks(180, to);
        check(input.getPayload() == null && to.payload == null && cargo.build.dead && first.health < 2000f, "Incoming cargo ignored enemy collision");

        // Revision 0 stored the same fields without the new charge/recoil suffix.
        world(); cargo = launch();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        from.write(Writes.get(new DataOutputStream(bytes)));
        byte[] previous = Arrays.copyOf(bytes.toByteArray(), bytes.size() - 8);
        PayloadNodeBuild restored = at(15,50);
        restored.read(Reads.get(new DataInputStream(new ByteArrayInputStream(previous))), (byte)0);
        check(restored.payload != null && restored.flightProgress == from.flightProgress && restored.chargeProgress == 1f,
            "Existing revision-0 flight failed to load");
        System.out.println("PAYLOAD_NODE_IMPACT_PASS: driver charge, first unit/building contact, high-delta sweep, friendly/off-path filtering, single cargo destruction, incoming interception and revision-0 compatibility");
    }
}
