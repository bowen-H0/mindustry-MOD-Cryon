package cryon.Type;

import arc.Core;
import arc.graphics.g2d.TextureRegion;
import mindustry.Vars;
import mindustry.world.Block;

/** Direct siege production, reusing the corresponding mech factory's existing artwork. */
public class AravisSiegeFactory extends WaterCooledUnitFactory{
    public String spriteSource;

    public AravisSiegeFactory(String name){ super(name); }

    @Override
    public void load(){
        super.load();
        region = Core.atlas.find(spriteSource);
    }

    @Override
    protected TextureRegion findFactoryRegion(String suffix){
        return Core.atlas.find(spriteSource + suffix, super.findFactoryRegion(suffix));
    }

    @Override
    public void loadIcon(){
        super.loadIcon();
        Block source = Vars.content.block(spriteSource);
        TextureRegion fallback = Core.atlas.find("block-" + spriteSource + "-full", Core.atlas.find(spriteSource));
        fullIcon = source != null && source.fullIcon != null && source.fullIcon.found() ? source.fullIcon : fallback;
        uiIcon = source != null && source.uiIcon != null && source.uiIcon.found() ? source.uiIcon : fullIcon;
    }
}
