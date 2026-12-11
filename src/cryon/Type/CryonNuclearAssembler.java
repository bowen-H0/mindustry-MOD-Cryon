package cryon.Type;

import arc.graphics.Color;
import cryon.Content.CryonItems;
import cryon.Fx.FactoryProductionFx;
import mindustry.Vars;
import mindustry.content.Items;
import mindustry.game.Team;
import mindustry.type.*;
import mindustry.world.Tile;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.draw.*;
import mindustry.world.meta.Env;

/** Fictional game-material assembly, restricted to Cryon's campaign layers. */
public class CryonNuclearAssembler extends GenericCrafter{
    public CryonNuclearAssembler(String name){
        super(name);
        size = 3;
        health = 1200;
        hasItems = hasPower = true;
        itemCapacity = 40;
        craftTime = 240f;
        envEnabled |= Env.space | Env.underwater;
        requirements(Category.crafting, ItemStack.with(CryonItems.farstarAlloy, 80,
            CryonItems.nickel, 100, Items.silicon, 150, Items.graphite, 120));
        consumePower(20f);
        consumeItems(ItemStack.with(Items.fissileMatter, 2, CryonItems.neutronite, 1));
        outputItem = new ItemStack(CryonItems.nuclearExplosive, 4);
        Color color = Color.valueOf("ff815b");
        craftEffect = FactoryProductionFx.complete(2, size, color);
        updateEffect = FactoryProductionFx.activity(2, size, color);
        updateEffectChance = 0.035f;
        drawer = new DrawMulti(new DrawDefault(), new FactoryProductionFx.ProcessDraw(2, color));
        buildType = CryonNuclearAssemblerBuild::new;
    }
    public boolean onCryon(){
        var sector = Vars.state.rules.sector;
        if(sector == null) return true; // Custom maps have no campaign planet.
        String planet = sector.planet.name;
        return planet.equals("cryon-cryon") || planet.equals("cryon-cryon-depths");
    }
    @Override public boolean canPlaceOn(Tile tile, Team team, int rotation){
        return onCryon() && super.canPlaceOn(tile, team, rotation);
    }
    public class CryonNuclearAssemblerBuild extends GenericCrafterBuild{
        @Override public boolean shouldConsume(){ return onCryon() && super.shouldConsume(); }
        @Override public void updateTile(){
            if(!onCryon()){ dumpOutputs(); return; }
            super.updateTile();
        }
    }
}
