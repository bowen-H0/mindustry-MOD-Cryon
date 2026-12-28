import arc.*;
import arc.files.Fi;
import arc.graphics.g2d.TextureRegion;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.io.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.payloads.*;
import mindustry.world.blocks.units.*;
import mindustry.world.consumers.ConsumeItems;
import java.nio.file.Files;

/** Packaged progression, real native upgrades, resource gating and save compatibility. */
public class CryonReconstructionCheck{
    static final String[][] lines = {
        {"comet", "bolide", "umbra", "sagitta", "hydra"},
        {"buffer", "guardian", "peak", "blaze", "eternal"},
        {"littorina", "natica", "murex", "charonia", "syrinx"},
        {"nadir", "apex", "exotic", "libration", "lagrange"},
        {"benignitas", "salus", "propugno", "ratio", "veritas"},
        {"minimus", "danae", "pammelas", "schmidti", "sloani"}
    };
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    static UnitType unit(String name){ return Vars.content.unit("cryon-" + name); }
    static Block block(String name){ return Vars.content.block("cryon-" + name); }
    static void tick(Reconstructor.ReconstructorBuild build, int count, float power){
        for(int i = 0; i < count; i++){
            Time.delta = 1f; Time.time += 1f; build.power.status = power;
            build.updateConsumption(); build.updateTile();
        }
    }
    static void fuel(Reconstructor.ReconstructorBuild build){
        var recipe = (ConsumeItems)build.block.findConsumer(c -> c instanceof ConsumeItems);
        for(ItemStack stack : recipe.items) build.items.set(stack.item, stack.amount);
        if(build.block.hasLiquids){
            for(var liquid : Vars.content.liquids()){
                if(build.block.consumesLiquid(liquid)) build.liquids.set(liquid, build.block.liquidCapacity);
            }
        }
    }
    public static void main(String[] args){
        try{ run(); System.exit(0); }
        catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings(); Core.bundle = I18NBundle.createEmptyBundle();
        Core.atlas = new arc.graphics.g2d.TextureAtlas(){
            @Override public AtlasRegion find(String name){ return new AtlasRegion(); }
            @Override public boolean has(String name){ return false; }
        };
        Fi data = new Fi(Files.createTempDirectory("cryon-reconstruction-").toFile());
        Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init(); Core.settings.setJson(JsonIO.json);
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        Vars.logic = new Logic();
        Vars.netServer = new mindustry.core.NetServer(); Vars.netClient = new mindustry.core.NetClient();
        var mod = Vars.mods.locateMod("cryon");
        check(!mod.hasContentErrors(), "Packaged content errors");
        for(var b : Vars.content.blocks()) b.uiIcon = new TextureRegion();
        for(var u : Vars.content.units()) u.uiIcon = new TextureRegion();
        for(var i : Vars.content.items()) i.uiIcon = new TextureRegion();
        for(var l : Vars.content.liquids()) l.uiIcon = new TextureRegion();
        mod.main.init();
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);
        Timer.instance().clear();

        var projector = (UnitFactory)block("unit-projector");
        check(projector.plans.size == lines.length, "Projector includes units outside the six allowed lines");
        for(var line : lines){
            check(projector.plans.count(p -> p.unit == unit(line[0])) == 1, "Missing/duplicate projector plan: " + line[0]);
        }
        for(String old : new String[]{"mechanical-factory", "mechanical-assembler",
                "t3universal-assembler", "t4universal-assembler", "t5universal-assembler"}){
            var retired = block(old);
            check(retired != null && !retired.buildVisibility.visible() && !retired.placeablePlayer,
                "Old factory remains buildable: " + old + " visible=" + retired.buildVisibility.visible()
                    + " placeable=" + retired.placeablePlayer);
            check(retired.techNode == null, "Old factory remains in research: " + old);
            check(!retired.canPlaceOn(null, Team.sharded, 0), "Retired factory accepts new placement: " + old);
        }
        for(var node : TechTree.all){
            if(node.objectives == null) continue;
            for(var objective : node.objectives){
                if(objective instanceof Objectives.Research research){
                    check(!research.content.name.matches("cryon-(t[345]universal-assembler|mechanical-factory|mechanical-assembler)"),
                        "Research still requires a retired factory: " + node.content.name);
                }
            }
        }
        Vars.state.rules = new Rules(); Vars.state.rules.canGameOver = false; Vars.state.rules.unitCap = 1000;
        Vars.state.set(mindustry.core.GameState.State.playing);
        Vars.world.loadGenerator(70, 50, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        for(int tier = 2; tier <= 5; tier++){
            var reconstructor = (Reconstructor)block("t" + tier + "factory");
            check(reconstructor.upgrades.size == lines.length, "Reconstructor includes units outside the six allowed lines: " + tier);
            check(reconstructor.size == tier + 1, "Wrong reconstructor size: " + tier);
            check(reconstructor.techNode.parent.content == block(tier == 2 ? "unit-projector" : "t" + (tier - 1) + "factory"),
                "Broken factory research chain: " + tier);
            for(var line : lines){
                var from = unit(line[tier - 2]); var to = unit(line[tier - 1]);
                check(reconstructor.upgrades.count(pair -> pair[0] == from && pair[1] == to) == 1,
                    "Missing/duplicate upgrade: " + from.name + " -> " + to.name);
                from.unlock(); to.unlock();
                Vars.world.tile(20, 20).setBlock(Blocks.air);
                Vars.world.tile(20, 20).setBlock(reconstructor, Team.sharded);
                var build = (Reconstructor.ReconstructorBuild)Vars.world.build(20, 20);
                var payload = new UnitPayload(from.create(Team.sharded));
                check(build.acceptPayload(build, payload), "Cannot accept intended unit: " + from.name);
                build.handlePayload(build, payload); build.payVector.setZero();
                tick(build, 3, 1f);
                check(build.progress == 0f, "Upgraded without materials");
                fuel(build); tick(build, 3, 0f);
                check(build.progress == 0f, "Upgraded without power");
                if(reconstructor.hasLiquids){
                    build.liquids.clear(); tick(build, 3, 1f);
                    check(build.progress == 0f, "Upgraded without liquid"); fuel(build);
                }
                build.progress = reconstructor.constructTime - 1f;
                tick(build, 1, 1f);
                check(build.payload != null && build.payload.unit.type == to, "Actual upgrade failed: " + from.name);
                check(build.items.empty(), "Upgrade did not consume exact item recipe");
            }
        }
        // Keep a real in-progress T5 payload across a native save/load round trip.
        var t5 = (Reconstructor)block("t5factory");
        Vars.world.tile(20, 20).setBlock(Blocks.air); Vars.world.tile(20, 20).setBlock(t5, Team.sharded);
        var build = (Reconstructor.ReconstructorBuild)Vars.world.build(20, 20);
        build.handlePayload(build, new UnitPayload(unit("sagitta").create(Team.sharded))); build.payVector.setZero();
        fuel(build); tick(build, 5, 1f); float progress = build.progress;
        check(progress > 0f, "T5 did not start");
        String[] retiredNames = {"mechanical-factory", "mechanical-assembler",
            "t3universal-assembler", "t4universal-assembler", "t5universal-assembler"};
        for(int i = 0; i < retiredNames.length; i++){
            var retired = block(retiredNames[i]);
            // Loading a saved building must still work even though new placement is forbidden.
            Vars.world.tile(8 + i * 11, 36).setBlock(retired, Team.sharded);
            var oldBuild = Vars.world.build(8 + i * 11, 36);
            oldBuild.health = 123f;
            var plans = (arc.struct.Seq<?>)retired.getClass().getField("plans").get(retired);
            check(plans.size > 0, "Retired factory lost its existing recipes: " + retired.name);
        }
        SaveIO.write(data.child("progress.msav")); SaveIO.load(data.child("progress.msav"));
        build = (Reconstructor.ReconstructorBuild)Vars.world.build(20, 20);
        check(build.progress == progress && build.payload.unit.type == unit("sagitta"), "Lost upgrade progress on load");
        for(int i = 0; i < retiredNames.length; i++){
            var oldBuild = Vars.world.build(8 + i * 11, 36);
            check(oldBuild != null && oldBuild.block == block(retiredNames[i]) && oldBuild.health == 123f,
                "Lost retired building on load: " + retiredNames[i]);
        }
        System.out.println("CRYON_RECONSTRUCTION_PASS: exactly 6 projector lines including submarines, 24 actual upgrades, sizes/research, retired factories, resource gating, exact recipes and native save/load");
    }
}
