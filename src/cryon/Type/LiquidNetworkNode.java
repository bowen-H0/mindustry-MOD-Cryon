package cryon.Type;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import mindustry.graphics.Drawf;
import mindustry.graphics.Pal;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;

/** Common shell; neither endpoint needs power, launch fuel, or a launch cycle. */
public abstract class LiquidNetworkNode extends Block{
    public LiquidNetworkNode(String name){
        super(name);
        size = 3;
        health = 600;
        solid = update = hasLiquids = configurable = true;
        liquidCapacity = 1000f;
        canOverdrive = false;
    }

    @Override public void load(){
        super.load();
        // Reuse the native launch pad until dedicated artwork is supplied.
        region = Core.atlas.find(name, "launch-pad");
    }

    @Override public void setBars(){
        super.setBars();
        removeBar("liquid");
        addBar("network-liquid", (LiquidNetworkBuild build) -> new Bar(
                () -> Core.bundle.format("cryon.liquid-network.storage", (int)build.stored(), (int)liquidCapacity),
                () -> build.liquids.currentAmount() > 0f ? build.liquids.current().color : Pal.accent,
                () -> build.stored() / liquidCapacity));
    }

    public abstract class LiquidNetworkBuild extends Building{
        public float stored(){ return liquids.sum((liquid, amount) -> amount); }
        public abstract boolean sending();

        @Override public void draw(){
            super.draw();
            Color color = sending() ? Pal.accent : Color.valueOf("7fe4e8");
            Draw.color(color);
            Lines.stroke(1.5f);
            Lines.circle(x, y, 6f);
            float direction = sending() ? 1f : -1f;
            Drawf.arrow(x, y - 7f * direction, x, y + 7f * direction, 3f, 4f, color);
            Draw.reset();
        }

        @Override public boolean canDumpLiquid(Building to, Liquid liquid){
            return to.team == team && !(to instanceof LiquidNetworkBuild);
        }
    }
}
