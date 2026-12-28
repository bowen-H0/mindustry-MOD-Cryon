package cryon.Type;

import mindustry.game.Team;
import mindustry.world.Tile;
import mindustry.world.blocks.units.UnitAssembler;
import mindustry.world.meta.BuildVisibility;

/** Retains native assembly for saved buildings while forbidding new placement. */
public class LegacyUnitAssembler extends UnitAssembler{
    public LegacyUnitAssembler(String name){ super(name); }

    @Override public void init(){
        super.init();
        // HJSON requirements restore shown visibility during parsing.
        buildVisibility = BuildVisibility.hidden;
        placeablePlayer = false;
    }

    @Override public boolean canPlaceOn(Tile tile, Team team, int rotation){ return false; }
}
