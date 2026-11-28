package cryon.Type;

import arc.Core;

/** Uses the existing Aravis repair-station artwork without replacing any user sprites. */
public class AravisAdvancedRepairTower extends WaterCooledRepairTower{
    public AravisAdvancedRepairTower(String name){ super(name); }
    @Override public void load(){
        super.load();
        region = Core.atlas.find("cryon-aravis-unit-repairer");
        glow = Core.atlas.find("cryon-aravis-unit-repairer-glow");
    }
    @Override public void loadIcon(){
        super.loadIcon();
        fullIcon = uiIcon = Core.atlas.find("cryon-aravis-unit-repairer");
    }
}
