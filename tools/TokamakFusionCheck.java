import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import arc.util.io.*;
import java.io.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.Tile;
import cryon.Content.*;
import cryon.Type.*;
import cryon.Type.VacuumSegment.VacuumSegmentBuild;

/** Run with the compiled mod classes and Mindustry v157 dependency on the classpath. */
public class TokamakFusionCheck {
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    static void near(float actual, float expected, float epsilon, String message){
        check(Math.abs(actual - expected) < epsilon, message + ": " + actual + " != " + expected);
    }
    static Building place(mindustry.world.Block block, int x, int y, int rotation){
        Vars.world.tile(x * 2, y * 2).setBlock(block, Team.sharded, rotation);
        Building b = Vars.world.build(x * 2, y * 2); b.efficiency = 1f; return b;
    }
    static Building at(int x, int y){ return Vars.world.build(x * 2, y * 2); }
    static void remove(int x, int y){ Vars.world.tile(x * 2, y * 2).remove(); }
    static VacuumSegmentBuild segment(int x, int y){ return (VacuumSegmentBuild)place(TokamakFusion.tfVacuumSegment, x, y, 0); }
    static VacuumSegmentBuild ring(int x, int y){
        for(int dx = 0; dx < 3; dx++) for(int dy = 0; dy < 3; dy++)
            if(dx != 1 || dy != 1) segment(x + dx, y + dy);
        return (VacuumSegmentBuild)at(x, y);
    }
    static void tick(Building... buildings){
        Time.time++; Time.delta = 1;
        for(Building b : buildings) if(b != null && b.isValid()) b.updateTile();
    }
    static float total(VacuumNetwork net){ float sum = 0; for(var b : net.members) sum += b.plasma.amount(); return sum; }
    static float energy(VacuumNetwork net){ float sum = 0; for(var b : net.members) sum += b.plasma.energy(); return sum; }
    static byte[] save(Building build){
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        build.writeAll(new Writes(new DataOutputStream(bytes))); return bytes.toByteArray();
    }
    static void restore(Building build, byte[] data){
        build.readAll(new Reads(new DataInputStream(new ByteArrayInputStream(data))), build.version());
    }

    public static void main(String[] args) throws Exception {
        Core.app = new MockApplication(); Core.files = new MockFiles(); Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings(); Core.settings.setDataDirectory(new Fi("/tmp/cryon-tokamak-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        var defaults = mindustry.maps.Maps.class.getDeclaredField("defaultMapNames");
        defaults.setAccessible(true); defaults.set(null, new String[0]);
        Vars.init();
        mindustry.ai.UnitCommand.loadAll(); TeamEntries.load(); Items.load(); mindustry.ai.UnitStance.loadAll();
        StatusEffects.load(); Liquids.load(); Bullets.load(); UnitTypes.load(); Blocks.load(); Loadouts.load(); Weathers.load(); Planets.load();
        CryonItems.load();
        var deuterium = new mindustry.type.Liquid("cryon-deuterium");
        var tritium = new mindustry.type.Liquid("cryon-tritium");
        TokamakFusion.load(); Vars.content.init();
        // This isolated legacy-physics harness opts in; packaged gameplay stays disabled.
        // TokamakDisabledCheck verifies the production defaults and save compatibility.
        for(var block : Vars.content.blocks()) if(block instanceof FusionBlock fusion) fusion.disabled = false;
        Vars.logic = new mindustry.core.Logic();
        Vars.world.loadGenerator(200, 200, tiles -> {
            for(int x = 0; x < 200; x++) for(int y = 0; y < 200; y++) tiles.set(x, y, new Tile(x, y, Blocks.sand, Blocks.air, Blocks.air));
        });
        Time.delta = 1;

        for(var block : new mindustry.world.Block[]{TokamakFusion.vacuumSegment, TokamakFusion.tfVacuumSegment,
                TokamakFusion.divertorSegment, TokamakFusion.pfCoil, TokamakFusion.centralSolenoid,
                TokamakFusion.fuelInjector, TokamakFusion.radiofrequencyHeater})
            check(block.size == 2, "fusion component is not 2x2: " + block.name);

        var first = ring(10, 10);
        check(first.closed() && first.network().members.size == 8, "3x3 perimeter must be closed");
        check(Vars.world.build(21, 21) == first, "2x2 segment did not occupy all four tiles");
        check(first.proximity.count(first::connects) == 2, "shared two-tile edges counted duplicate neighbors");
        check(first.connectionMask() == 3, "aligned corner segment has incorrect connection arms");
        check(VacuumSegment.connectionDirection(20, 20, 2, 22, 20, 2) == 0, "preview missed right shared edge");
        check(VacuumSegment.connectionDirection(20, 20, 2, 20, 22, 2) == 1, "preview missed top shared edge");
        check(VacuumSegment.connectionDirection(20, 20, 2, 22, 22, 2) == -1, "preview connected diagonal corners");
        var old = first.network();
        remove(11, 10);
        check(old.invalid && !first.closed(), "removal did not immediately invalidate closed topology");
        segment(11, 10); check(first.closed(), "repaired ring did not close");
        segment(9, 10); check(!first.closed(), "branch accepted as a ring");
        remove(9, 10); check(first.closed(), "branch removal did not restore ring");
        Building captured = at(11, 10); captured.changeTeam(Team.crux);
        check(!first.closed(), "enemy segment completed allied ring");
        captured.changeTeam(Team.sharded); captured.efficiency = 1; check(first.closed(), "recaptured segment did not reconnect");
        var tiny = segment(20, 20); segment(21, 20); segment(20, 21); segment(21, 21);
        check(!tiny.closed(), "solid 2x2 accepted as a torus");

        // A one-tile stagger still shares an edge, while diagonal-only contact must not connect.
        var staggered = segment(80, 20);
        Vars.world.tile(162, 41).setBlock(TokamakFusion.tfVacuumSegment, Team.sharded);
        check(staggered.network().members.size == 2 && staggered.connectionMask() == 1,
                "staggered edge connection was missed");
        var diagonal = segment(85, 20); segment(86, 21);
        check(diagonal.network().members.size == 1 && diagonal.connectionMask() == 0,
                "diagonal 2x2 footprints were connected");

        var left = segment(25, 20); var right = segment(26, 20);
        left.rotation = 2; right.rotation = 0;
        left.liquids.add(Liquids.water, 20); right.liquids.add(Liquids.cryofluid, 12);
        left.network().diffuseLiquids(0.1f);
        near(left.liquids.get(Liquids.water) + right.liquids.get(Liquids.water), 20, .001f, "water diffusion lost mass");
        near(left.liquids.get(Liquids.cryofluid) + right.liquids.get(Liquids.cryofluid), 12, .001f, "coolant diffusion lost mass");
        check(right.liquids.get(Liquids.water) > 0 && left.liquids.get(Liquids.cryofluid) > 0, "liquid transport followed facing");
        left.plasma.deuterium = 3; left.plasma.temperature = 30; right.plasma.tritium = 7; right.plasma.temperature = 10;
        float count = total(left.network()), thermal = energy(left.network()); left.network().transport(.1f);
        near(total(left.network()), count, .001f, "plasma transport lost mass"); near(energy(left.network()), thermal, .001f, "plasma transport lost energy");
        check(left.plasma.temperature > right.plasma.temperature, "local temperatures were instantly averaged");
        check(left.liquids.get(Liquids.water) > 0 && left.plasma.amount() > 0, "liquid and plasma cannot coexist");

        var local = segment(75, 50); var neighbor = segment(76, 50);
        var distant = segment(77, 50); var last = segment(78, 50);
        local.plasma.deuterium = local.plasma.tritium = 8; local.plasma.temperature = 15;
        var line = local.network();
        for(int p = 0; p <= 24; p++) near(neighbor.channel.intensity(p / 24f), 0f, .001f,
                "empty neighbor displayed plasma before any particles arrived");
        float localMass = total(line), localEnergy = energy(line);
        line.transport(.1f);
        check(neighbor.plasma.amount() > 0 && distant.plasma.amount() == 0 && last.plasma.amount() == 0,
                "plasma skipped an empty neighbor or filled the whole network instantly");
        near(total(line), localMass, .001f, "local transport particle conservation");
        near(energy(line), localEnergy, .001f, "local transport thermal conservation");
        line.transport(.1f);
        check(distant.plasma.amount() > 0 && last.plasma.amount() == 0, "propagation did not advance by physical edges");
        float distantEnergy = distant.plasma.energy(); local.plasma.addEnergy(50);
        near(distant.plasma.energy(), distantEnergy, .001f, "local heating instantly changed a distant segment");

        var spatial = ring(80, 65); var spatialNet = spatial.network();
        spatial.plasma.deuterium = spatial.plasma.tritium = 8; spatial.plasma.temperature = 15;
        for(var b : spatialNet.members) b.plasma.current = 1;
        for(int i = 0; i < spatialNet.loop.size; i++){
            var a = spatialNet.loop.get(i); var b = spatialNet.loop.get((i + 1) % spatialNet.loop.size);
            check(a.channel.exit == b && b.channel.entry == a, "loop path order does not follow real neighbors");
            near(a.channel.end.x, b.channel.start.x, .001f, "plasma path x seam");
            near(a.channel.end.y, b.channel.start.y, .001f, "plasma path y seam");
            near(a.channel.intensity(1), b.channel.intensity(0), .001f, "plasma brightness seam");
            near(a.channel.temperature(1), b.channel.temperature(0), .001f, "plasma temperature seam");
            var midpoint = a.channel.sample(.5f, new arc.math.geom.Vec2());
            check(a.within(midpoint, a.block.size * Vars.tilesize * .72f), "plasma path left chamber footprint");
        }
        for(int i = 0; i < 500; i++) spatialNet.transport(.1f);
        near(total(spatialNet), 16, .02f, "circulation lost particle mass");
        near(energy(spatialNet), 240, .03f, "circulation lost thermal energy");
        check(spatialNet.circulationPhase > 100, "flow animation phase does not track simulated circulation");
        for(var b : spatialNet.members) check(b.plasma.amount() <= PlasmaCore.capacity + .001f,
                "circulation exceeded local chamber capacity");
        new Fi("build/previews/plasma-path-state.json").writeString(spatialSnapshot(spatialNet));

        var target = segment(35, 30);
        var injector = (VacuumFuelInjector.VacuumFuelInjectorBuild)place(TokamakFusion.fuelInjector, 34, 30, 0);
        injector.liquids.add(deuterium, 10); injector.liquids.add(tritium, 10);
        injector.rotation = 1; tick(injector); near(injector.liquids.get(deuterium), 10, .001f, "wrong-facing injector consumed fuel");
        injector.rotation = 0; injector.efficiency = 0; tick(injector); near(target.plasma.amount(), 0, .001f, "unpowered injector injected");
        injector.efficiency = .5f; tick(injector);
        near(target.plasma.amount(), .1f, .001f, "partial power did not scale injection");
        near(injector.liquids.get(deuterium), 9.95f, .001f, "injection did not remove exact liquid amount");
        target.plasma.deuterium = target.plasma.tritium = 10; tick(injector);
        near(injector.liquids.get(deuterium), 9.95f, .001f, "full plasma buffer consumed fuel");
        check(!injector.acceptLiquid(null, Liquids.water), "injector accepts non-fuel liquid");
        target.changeTeam(Team.crux); tick(injector); near(injector.liquids.get(deuterium), 9.95f, .001f, "injector crossed team boundary");
        target.changeTeam(Team.sharded);
        var rf = (RadiofrequencyHeater.RadiofrequencyHeaterBuild)place(TokamakFusion.radiofrequencyHeater, 36, 30, 2);
        target.plasma.temperature = 5; float before = target.plasma.energy(); tick(rf);
        near(target.plasma.energy() - before, 10, .001f, "RF energy input incorrect");
        rf.efficiency = 0; before = target.plasma.energy(); tick(rf); near(target.plasma.energy(), before, .001f, "unpowered RF heated plasma");
        rf.efficiency = 1; rf.rotation = 1; tick(rf); near(target.plasma.energy(), before, .001f, "wrong-facing RF heated target");
        target.plasma.deuterium = target.plasma.tritium = 0; rf.rotation = 2; target.plasma.temperature = 0; tick(rf);
        near(target.plasma.energy(), 0, .001f, "empty chamber stored RF energy");

        float peak = PlasmaCore.power(15, .5f, 5, 1, 0);
        near(PlasmaCore.power(15, 1, 5, 1, 0), peak * 4, .001f, "fusion power must scale with density squared");
        check(peak > PlasmaCore.power(5, .5f, 5, 1, 0) && peak > PlasmaCore.power(50, .5f, 5, 1, 0), "temperature response has no peak");
        check(peak > PlasmaCore.power(15, .5f, .1f, 1, 0), "confinement does not affect output");
        near(PlasmaCore.power(15, .5f, 5, 0, 0), 0, .001f, "single-isotope fuel produced fusion");
        var hot = new PlasmaCore(); hot.deuterium = hot.tritium = 8; hot.temperature = 15; hot.current = .8f;
        hot.advance(.1f, true, 2, 1, 1);
        check(hot.fusionPower > 0 && hot.helium > 0 && hot.wallHeat > 0, "fusion failed to yield ash and heat");
        var cold = new PlasmaCore(); cold.deuterium = cold.tritium = 8; cold.temperature = .5f;
        cold.advance(.1f, true, 2, 1, 1); near(cold.fusionPower, 0, .001f, "cold fuel fused");
        float hotMass = hot.amount(); hot.advance(.15f, false, 2, 1, 1);
        check(hot.quenched && hot.amount() < hotMass * .01f && hot.fusionPower == 0, "open-ring disruption did not quench");
        var strong = new PlasmaCore(); strong.deuterium = strong.tritium = 4; strong.temperature = 15;
        strong.advance(.1f, true, 2, 1, 1); float tau = strong.confinementTime;
        strong.advance(.1f, true, 0, 0, 0); check(strong.confinementTime < tau && strong.quenched, "loss of all fields did not quench");
        float currentBefore = strong.current; strong.advance(1, true, 0, 0, 0);
        check(strong.current < currentBefore, "CS power loss did not decay current");

        var divertor = (DivertorSegment.DivertorSegmentBuild)place(TokamakFusion.divertorSegment, 45, 40, 0);
        divertor.plasma.helium = 6; divertor.plasma.temperature = 10; divertor.plasma.wallHeat = 1000;
        divertor.liquids.add(Liquids.water, 10); divertor.service(1);
        near(divertor.plasma.helium, 4, .001f, "divertor ash mass"); check(divertor.items.get(CryonItems.heliumAsh) == 1, "ash item missing");
        near(divertor.plasma.wallHeat, 380, .001f, "divertor cooling and ash energy mismatch"); near(divertor.liquids.get(Liquids.water), 4, .001f, "coolant consumption mismatch");
        check(divertor.heat() > 0, "divertor exported no native heat");
        divertor.items.set(CryonItems.heliumAsh, TokamakFusion.divertorSegment.itemCapacity);
        divertor.service(1); near(divertor.plasma.helium, 4, .001f, "full ash buffer destroyed plasma ash");
        divertor.plasma.wallHeat = 0; float waterBefore = divertor.liquids.get(Liquids.water); divertor.service(1);
        near(divertor.liquids.get(Liquids.water), waterBefore, .001f, "cold divertor consumed water");
        divertor.enabled = false; divertor.plasma.wallHeat = 500; divertor.service(1);
        near(divertor.plasma.wallHeat, 500, .001f, "disabled divertor removed heat");
        divertor.enabled = true; divertor.items.clear(); divertor.ashProgress = .375f;
        divertor.plasma.deuterium = 2; divertor.plasma.tritium = 3; divertor.plasma.current = .6f;
        byte[] saved = save(divertor); divertor.plasma.deuterium = 0; divertor.ashProgress = 0;
        restore(divertor, saved);
        near(divertor.plasma.deuterium, 2, .001f, "saved fuel lost"); near(divertor.plasma.current, .6f, .001f, "saved current lost");
        near(divertor.ashProgress, .375f, .001f, "saved fractional ash lost"); near(divertor.plasma.wallHeat, 500, .001f, "saved wall energy lost");
        check(divertor.network == null, "saved network cache was retained");

        // Integrated ring: real spatial field lookup, directional inputs, thermal/ash outputs.
        var running = ring(65, 65);
        var exhaust = (DivertorSegment.DivertorSegmentBuild)place(TokamakFusion.divertorSegment, 67, 66, 0);
        var cs = (FusionMagnet.FusionMagnetBuild)place(TokamakFusion.centralSolenoid, 66, 66, 0);
        var pf = (FusionMagnet.FusionMagnetBuild)place(TokamakFusion.pfCoil, 66, 68, 0);
        var feed = (VacuumFuelInjector.VacuumFuelInjectorBuild)place(TokamakFusion.fuelInjector, 64, 65, 0);
        var heater = (RadiofrequencyHeater.RadiofrequencyHeaterBuild)place(TokamakFusion.radiofrequencyHeater, 66, 64, 1);
        Vars.state.teams.updateTeamStats();
        float peakPower = 0;
        for(int i = 0; i < 1800; i++){
            feed.liquids.set(deuterium, 40); feed.liquids.set(tritium, 40); exhaust.liquids.set(Liquids.water, 30);
            tick(feed, heater, running, exhaust);
            peakPower = Math.max(peakPower, running.plasma.fusionPower);
            check(Float.isFinite(running.plasma.temperature) && running.plasma.amount() <= 20.001f, "unstable integrated simulation");
        }
        check(running.closed() && running.network().magnets.contains(cs) && running.network().magnets.contains(pf), "powered spatial field scan missed coils");
        check(running.plasma.current > .5f && peakPower > 0, "integrated reactor did not establish current and fusion");
        float fuelBefore = total(running.network()); remove(66, 65);
        check(!running.closed(), "operating reactor remained closed after breach");
        for(int i = 0; i < 60; i++) tick(running, exhaust);
        check(total(running.network()) < fuelBefore * .01f && running.plasma.fusionPower == 0, "breached integrated ring kept burning");
        System.out.println("PASS: 2x2 topology, continuous path/brightness/temperature seams, dark empty cells, local propagation/heating, conservative circulation, directional inputs, fusion/ash, disruption, cooling, saves and 30-second operating ring; peak per-segment power=" + peakPower);
    }

    static String spatialSnapshot(VacuumNetwork network){
        StringBuilder json = new StringBuilder("{\"phase\":").append(network.visualPhase()).append(",\"members\":[");
        for(int index = 0; index < network.loop.size; index++){
            var b = network.loop.get(index); var path = b.channel;
            if(index > 0) json.append(',');
            json.append("{\"x\":").append(b.x).append(",\"y\":").append(b.y)
                    .append(",\"amount\":").append(b.plasma.amount()).append(",\"temperature\":").append(b.plasma.temperature)
                    .append(",\"ports\":[");
            for(int p = 0; p < path.portCount * 2; p++){ if(p > 0) json.append(','); json.append(path.ports[p]); }
            json.append("],\"samples\":[");
            for(int p = 0; p <= 24; p++){
                if(p > 0) json.append(',');
                var v = path.sample(p / 24f, new arc.math.geom.Vec2());
                json.append('[').append(v.x).append(',').append(v.y).append(',').append(path.intensity(p / 24f)).append(']');
            }
            json.append("]}");
        }
        return json.append("]}").toString();
    }
}
