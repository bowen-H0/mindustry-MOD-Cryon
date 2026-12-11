package cryon.Type;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import cryon.Content.CryonItems;
import mindustry.content.*;
import mindustry.type.*;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.meta.Env;

/** Late quartz production with an optional, consumed soda boost. Reuses existing artwork. */
public class SodaQuartzCrystallizer extends GenericCrafter{
    public SodaQuartzCrystallizer(String name){
        super(name);
        size = 4;
        health = 1600;
        hasItems = hasLiquids = hasPower = true;
        itemCapacity = 80;
        liquidCapacity = 80f;
        craftTime = 120f;
        envEnabled |= Env.space;
        requirements(Category.crafting, ItemStack.with(CryonItems.farstarAlloy, 160,
            Items.titanium, 200, CryonItems.nickel, 150, CryonItems.nanoMaterial, 80));
        consumePower(12f);
        consumeItems(ItemStack.with(Items.silicon, 4));
        consumeLiquid(Liquids.ozone, 6f / 60f);
        consumeItem(CryonItems.sodiumCarbonate, 1).boost();
        outputItem = new ItemStack(CryonItems.quartz, 8);
        buildType = SodaQuartzBuild::new;
    }

    @Override public void load(){
        super.load();
        region = Core.atlas.find("cryon-quartz-reactor");
        fullIcon = uiIcon = region;
    }

    public class SodaQuartzBuild extends GenericCrafterBuild{
        @Override public float getProgressIncrease(float baseTime){
            return super.getProgressIncrease(baseTime) * (1f + optionalEfficiency);
        }
        @Override public void draw(){
            Draw.rect(region, x, y, size * 8f, size * 8f);
            Draw.color(Color.valueOf("bdefff"));
            Lines.stroke(0.8f + warmup * 0.6f);
            for(int i = 0; i < 4; i++){
                float angle = i * 90f + 45f;
                Lines.poly(x + Mathf.cosDeg(angle) * 8f, y + Mathf.sinDeg(angle) * 8f, 4, 3f, 45f);
            }
            Draw.reset();
        }
    }
}
