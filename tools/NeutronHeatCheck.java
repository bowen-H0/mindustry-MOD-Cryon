import arc.*;
import arc.files.*;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.*;
import cryon.Content.CryonItems;
import cryon.Type.RBMKReactor;

public class NeutronHeatCheck {
    static void near(float actual, float expected, String message) {
        if(Math.abs(actual - expected) > 0.001f)
            throw new AssertionError(message + ": " + actual + " != " + expected);
    }
    static RBMKReactor.ReactorPart part(String name, RBMKReactor.Kind kind) {
        var block = new RBMKReactor.ReactorPart(name, kind);
        block.np.step = 1;
        block.np.moveFast = block.np.moveSlow = 0;
        block.np.fastDecay = block.np.slowDecay = 0;
        block.np.conduct = block.np.dissipate = 0;
        return block;
    }
    static RBMKReactor.ReactorPart.ReactorPartBuild place(RBMKReactor.ReactorPart block, int x, int y) {
        Vars.world.tile(x, y).setBlock(block, Team.sharded);
        return (RBMKReactor.ReactorPart.ReactorPartBuild)Vars.world.build(x, y);
    }
    public static void main(String[] args) throws Exception {
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/cryon-neutron-heat-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){};
        // The compile dependency excludes built-in map assets.
        var defaults = mindustry.maps.Maps.class.getDeclaredField("defaultMapNames");
        defaults.setAccessible(true); defaults.set(null, new String[0]);
        Vars.init();
        mindustry.ai.UnitCommand.loadAll(); TeamEntries.load(); Items.load();
        mindustry.ai.UnitStance.loadAll(); StatusEffects.load(); Liquids.load();
        Bullets.load(); UnitTypes.load(); Blocks.load(); Loadouts.load();
        Weathers.load(); Planets.load(); CryonItems.load();
        var moderator = part("heat-test-moderator", RBMKReactor.Kind.moderator);
        var absorber = part("heat-test-absorber", RBMKReactor.Kind.absorber);
        var control = part("heat-test-control", RBMKReactor.Kind.control);
        var reflector = part("heat-test-reflector", RBMKReactor.Kind.reflector);
        var source = part("heat-test-source", RBMKReactor.Kind.source);
        Vars.content.init();
        Vars.world.loadGenerator(40, 40, tiles -> {
            for(int x = 0; x < 40; x++) for(int y = 0; y < 40; y++)
                tiles.set(x, y, new mindustry.world.Tile(x, y, Blocks.sand, Blocks.air, Blocks.air));
        });
        Time.delta = 1;
        var m = place(moderator, 5, 5);
        m.core.fast = 10; m.updateTile();
        near(m.core.fast, 5, "moderator fast"); near(m.core.slow, 5, "moderator slow");
        near(m.core.heat, 2.5f, "moderation heat");
        var a = place(absorber, 10, 10);
        a.core.inFast = 10; a.core.inSlow = 20; a.updateTile();
        near(a.core.fast, 1, "absorber fast"); near(a.core.slow, .2f, "absorber slow");
        near(a.core.heat, 28.8f, "absorption heat");
        near(a.heat(), .288f, "native heat output");
        var empty = place(absorber, 15, 15); empty.updateTile();
        near(empty.core.heat, 0, "idle heat");
        var c = place(control, 20, 20);
        c.core.fast = c.core.slow = 10; c.depth = 100; c.updateTile();
        near(c.core.heat, 14.1f, "control absorption heat");
        var tip = place(control, 25, 25);
        tip.depth = 0; tip.core.fast = 10; tip.updateTile();
        near(tip.core.heat, 1.77f, "graphite moderation and absorption heat");
        var r = place(reflector, 31, 30);
        var s = place(source, 30, 30); s.enabled = false;
        source.np.moveFast = 1; s.core.fast = 40; s.updateTile();
        near(r.core.heat, .5f, "reflection absorption heats reflector");
        // Heat generated in the plate must enter the existing conduction path.
        var sink = place(absorber, 11, 10);
        a.core.fast = a.core.slow = 0; absorber.np.conduct = .2f;
        a.updateTile();
        near(sink.core.heat, 1.44f, "plate heat conduction");
        near(a.core.heat + sink.core.heat, 28.8f, "conducted heat conservation");
        System.out.println("PASS: moderation, absorption, control/graphite, reflector capture, idle, native heat and conduction");
    }
}
