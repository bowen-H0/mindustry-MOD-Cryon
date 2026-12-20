package cryon.Type;

import mindustry.game.Team;
import mindustry.world.Tile;
import mindustry.world.blocks.payloads.PayloadConveyor;
import mindustry.world.meta.BuildVisibility;

/** Keeps saved payload belts working while preventing new placement. */
public class LegacyPayloadConveyor extends PayloadConveyor {
    public LegacyPayloadConveyor(String name){
        super(name);
    }

    @Override public void init(){
        super.init();
        // Apply after parsing: HJSON requirements restore shown visibility.
        buildVisibility = BuildVisibility.hidden;
        placeablePlayer = false;
        inEditor = false;
        hideDatabase = true;
    }

    @Override public boolean canPlaceOn(Tile tile, Team team, int rotation){ return false; }
}
