package cryon.Type;

import mindustry.game.Team;
import mindustry.world.Tile;
import mindustry.world.blocks.distribution.MassDriver;
import mindustry.world.meta.BuildVisibility;

/** Keeps existing mass drivers working in old saves while disabling new placement. */
public class LegacyMassDriver extends MassDriver {
    public LegacyMassDriver(String name){ super(name); }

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
