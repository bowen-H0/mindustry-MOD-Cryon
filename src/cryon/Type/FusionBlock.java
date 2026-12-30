package cryon.Type;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.util.Eachable;
import mindustry.Vars;
import mindustry.entities.units.BuildPlan;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BuildVisibility;

/** Separate bottom and upper shell layers; source sprites remain native 64x64 for size 2. */
public class FusionBlock extends Block {
    public TextureRegion bottomRegion, topRegion;
    public boolean disabled;
    public FusionBlock(String name){
        super(name);
        size = 2;
    }

    @Override public void init(){
        super.init();
        if(disabled){
            buildVisibility = BuildVisibility.hidden;
            // Keep the original building entity/save layout; runtime guards stop operation.
            placeablePlayer = inEditor = false;
            hideDatabase = true;
        }
    }

    @Override public boolean canPlaceOn(Tile tile, Team team, int rotation){
        return !disabled && super.canPlaceOn(tile, team, rotation);
    }

    @Override public void load(){
        super.load();
        bottomRegion = Core.atlas.find(name + "-bottom");
        topRegion = Core.atlas.find(name + "-top", region);
    }

    @Override protected TextureRegion[] icons(){
        TextureRegion layeredIcon = Core.atlas.find(name + "-full");
        return layeredIcon.found() ? new TextureRegion[]{layeredIcon} : super.icons();
    }

    @Override public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> plans){
        float width = size * Vars.tilesize;
        Draw.rect(fullIcon, plan.drawx(), plan.drawy(), width, width, rotate && rotateDraw ? plan.rotation * 90f : 0f);
    }

    public class FusionBuild extends Building {
        @Override public boolean shouldConsume(){ return !disabled && super.shouldConsume(); }
        @Override public void draw(){
            float width = size * Vars.tilesize;
            if(bottomRegion.found()) Draw.rect(bottomRegion, x, y, width, width, drawrot());
            Draw.rect(topRegion, x, y, width, width, drawrot());
            drawTeamTop();
        }
    }
}
