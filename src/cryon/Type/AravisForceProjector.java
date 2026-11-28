package cryon.Type;

import arc.Core;
import mindustry.world.blocks.defense.ForceProjector;

/** Native hexagonal projector, sharing vanilla artwork and all native shielding behavior. */
public class AravisForceProjector extends ForceProjector{
    public AravisForceProjector(String name){ super(name); }
    @Override public void load(){
        super.load();
        region = Core.atlas.find("force-projector");
        topRegion = Core.atlas.find("force-projector-top");
    }
    @Override public void loadIcon(){
        super.loadIcon();
        fullIcon = uiIcon = Core.atlas.find("force-projector");
    }
}
