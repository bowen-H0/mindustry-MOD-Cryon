package cryon.Type;

import mindustry.game.Team;
import mindustry.world.Tile;
import mindustry.world.blocks.units.UnitCargoLoader;
import mindustry.world.meta.BuildVisibility;

/** Preserves existing cargo drones and their saved loader while disabling new placement. */
public class LegacyCargoLoader extends UnitCargoLoader {
    public LegacyCargoLoader(String name){ super(name); }

    @Override public void init(){
        super.init();
        // HJSON requirements can restore visibility before init.
        buildVisibility = BuildVisibility.hidden;
        placeablePlayer = false;
        inEditor = false;
        hideDatabase = true;
    }

    @Override public boolean canPlaceOn(Tile tile, Team team, int rotation){ return false; }
}
