package cryon.Type;

import arc.struct.Seq;
import mindustry.entities.units.BuildPlan;
import mindustry.gen.Building;
import mindustry.input.Placement;
import mindustry.type.Item;
import mindustry.world.Block;
import mindustry.world.blocks.distribution.DuctBridge;
import mindustry.world.blocks.distribution.StackConveyor;

/** Native stack transport with a working single-tile input/output segment. */
public class AravisStackConveyor extends StackConveyor{
    public Block bridgeReplacement;

    public AravisStackConveyor(String name){
        super(name);
        outputRouter = false;
        buildType = AravisStackBuild::new;
    }

    @Override
    public void handlePlacementLine(Seq<BuildPlan> plans){
        if(bridgeReplacement instanceof DuctBridge bridge){
            Placement.calculateBridges(plans, bridge, false, block -> block instanceof StackConveyor);
        }
    }

    public class AravisStackBuild extends StackConveyorBuild{
        @Override
        public boolean acceptItem(Building source, Item item){
            if(source != null && source.team != team) return false;
            if(super.acceptItem(source, item)) return true;
            // A single segment has both endpoints. Keep native bulk loading rules for
            // longer lines, but let this segment receive items while unloading forward.
            return enabled && source != null && source != front()
                    && state == stateUnload && !(back() instanceof StackConveyorBuild)
                    && cooldown <= recharge - 1f
                    && (items.empty() || items.has(item)) && items.total() < itemCapacity;
        }
    }
}
