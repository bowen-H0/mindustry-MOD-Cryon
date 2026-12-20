import arc.math.geom.Point2;
import arc.struct.Seq;
import arc.util.Time;
import cryon.Type.PayloadNode;
import cryon.Type.PayloadNode.PayloadNodeBuild;
import mindustry.*;
import mindustry.content.*;
import mindustry.ctype.UnlockableContent;
import mindustry.game.*;
import mindustry.io.SaveIO;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.payloads.*;

/** Real arbitrary 2x2 production, native save/load and node delivery to material recycling. */
public class ConstructorDeconstructorCheck extends PayloadCargoCheck {
    public static void main(String[] args){
        try{ runIndustry(); System.exit(0); }catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void runIndustry() throws Exception {
        PayloadCargoCheck.run();
        Constructor constructor = (Constructor)Vars.content.block("cryon-cryo-constructor");
        PayloadDeconstructor deconstructor = (PayloadDeconstructor)Vars.content.block("cryon-cryo-deconstructor");
        check(constructor != null && deconstructor != null && deconstructor.size == 3, "Missing payload industry");
        check(deconstructor.techNode != null && deconstructor.techNode.parent.content == constructor
            && deconstructor.shownPlanets.contains(Vars.content.planet("cryon-cryon")), "Missing Cryon deconstructor research");
        Vars.logic.reset(); Vars.state.rules = new Rules(); Vars.state.rules.canGameOver = false;
        Vars.world.loadGenerator(80,70, tiles -> {
            tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
        });
        Vars.state.set(mindustry.core.GameState.State.playing); Time.delta = 1f;
        check(constructor.canProduce(Blocks.router) && constructor.canProduce(Blocks.siliconSmelter)
            && constructor.canProduce(Blocks.mechanicalDrill), "Non-wall 1x1/2x2 recipes still filtered");
        check(!constructor.canProduce(Blocks.vault), "Oversize construction allowed");
        check(!constructor.canProduce(Vars.content.block("cryon-nickel-conveyor")), "Retired building became buildable");
        Vars.state.rules.bannedBlocks.add(Blocks.router);
        check(!constructor.canProduce(Blocks.router), "Map block ban ignored");
        Vars.state.rules.bannedBlocks.remove(Blocks.router);
        Seq<UnlockableContent> options = new Seq<>(); constructor.getPlanConfigs(options);
        check(options.contains(Blocks.router) && options.contains(Blocks.siliconSmelter), "New recipes missing from configuration options");
        Vars.world.tile(15,30).setBlock(constructor, Team.sharded);
        Vars.world.tile(17,30).setBlock(Blocks.copperWall, Team.sharded); // hold the output for bridge pickup
        Vars.world.tile(30,30).setBlock(Vars.content.block("cryon-payload-node"), Team.sharded);
        Vars.world.tile(45,30).setBlock(deconstructor, Team.sharded);
        Constructor.ConstructorBuild producer = (Constructor.ConstructorBuild)Vars.world.build(15,30);
        PayloadNodeBuild node = (PayloadNodeBuild)Vars.world.build(30,30);
        PayloadDeconstructor.PayloadDeconstructorBuild recycler = (PayloadDeconstructor.PayloadDeconstructorBuild)Vars.world.build(45,30);
        node.configureAny(new Point2[]{new Point2(-15,0),new Point2(15,0)});
        check(recycler.acceptPayload(recycler, cargo(Blocks.siliconSmelter))
            && !recycler.acceptPayload(recycler, cargo(Blocks.vault)), "Deconstructor 2x2 input limit failed");
        Blocks.siliconSmelter.unlock(); producer.configureAny(Blocks.siliconSmelter);
        check(producer.recipe() == Blocks.siliconSmelter, "Non-wall recipe configuration failed");
        for(ItemStack requirement : Blocks.siliconSmelter.requirements) producer.items.add(requirement.item, requirement.amount);
        producer.efficiency = 0f;
        for(int i = 0; i < 300; i++) producer.updateTile();
        check(producer.progress == 0f && producer.payload == null, "Unpowered constructor produced cargo");
        producer.efficiency = 1f;
        int half = (int)(Blocks.siliconSmelter.buildTime / constructor.buildSpeed / 2f);
        for(int i = 0; i < half; i++) producer.updateTile();
        float progress = producer.progress;
        check(progress > 0f && producer.payload == null, "Construction did not progress");
        var data = arc.Core.settings.getDataDirectory();
        SaveIO.write(data.child("constructor-progress.msav")); SaveIO.load(data.child("constructor-progress.msav"));
        producer = (Constructor.ConstructorBuild)Vars.world.build(15,30);
        node = (PayloadNodeBuild)Vars.world.build(30,30);
        recycler = (PayloadDeconstructor.PayloadDeconstructorBuild)Vars.world.build(45,30);
        check(producer.recipe() == Blocks.siliconSmelter && producer.progress == progress, "Construction recipe/progress lost on load");
        producer.efficiency = 1f;
        int maxBuildTicks = (int)Math.ceil(Blocks.siliconSmelter.buildTime / constructor.buildSpeed) + 10;
        for(int i = 0; i < maxBuildTicks && producer.payload == null; i++) producer.updateTile();
        check(producer.payload != null && producer.payload.block() == Blocks.siliconSmelter, "Arbitrary 2x2 production failed");
        for(ItemStack requirement : Blocks.siliconSmelter.requirements)
            check(producer.items.get(requirement.item) == 0, "Construction did not consume the exact materials");
        node.efficiency = 1f; recycler.efficiency = 0f;
        for(int i = 0; i < 250; i++){ node.updateTile(); recycler.updateTile(); }
        check(producer.payload == null && node.payload == null && recycler.deconstructing instanceof BuildPayload,
            "Constructor-node-deconstructor chain failed");
        check(recycler.progress == 0f && recycler.items.total() == 0, "Unpowered deconstructor recycled cargo");
        recycler.efficiency = 1f;
        for(int i = 0; i < 10; i++) recycler.updateTile();
        float recycling = recycler.progress;
        check(recycling > 0f && recycler.deconstructing != null, "Powered deconstruction did not start");
        SaveIO.write(data.child("deconstructor-progress.msav")); SaveIO.load(data.child("deconstructor-progress.msav"));
        recycler = (PayloadDeconstructor.PayloadDeconstructorBuild)Vars.world.build(45,30);
        check(recycler.deconstructing != null && recycler.progress == recycling, "Deconstruction state lost on load");
        recycler.efficiency = 1f;
        int maxRecycleTicks = (int)Math.ceil(Blocks.siliconSmelter.buildTime / deconstructor.deconstructSpeed) + 30;
        for(int i = 0; i < maxRecycleTicks && recycler.deconstructing != null; i++) recycler.updateTile();
        check(recycler.deconstructing == null && recycler.payload == null, "Deconstruction did not finish");
        for(ItemStack requirement : Blocks.siliconSmelter.requirements)
            check(recycler.items.get(requirement.item) == requirement.amount,
                "Material recovery mismatch for " + requirement.item.name + ": " + recycler.items.get(requirement.item));
        // Native inventory backpressure must stop progress without discarding the building.
        recycler.handlePayload(recycler, cargo(Blocks.siliconSmelter)); recycler.payVector.setZero();
        recycler.updateTile();
        recycler.items.set(Items.copper, deconstructor.itemCapacity + 1);
        for(int i = 0; i < 30; i++) recycler.updateTile();
        check(recycler.progress == 0f && recycler.deconstructing != null, "Full recycler discarded/processed cargo");
        System.out.println("CONSTRUCTOR_DECONSTRUCTOR_PASS: all-category 1x1/2x2 choices, size/retirement/ban limits, exact production cost, power gating, real node delivery, complete material recovery, inventory backpressure and both machine save/load states");
    }
}
