package cryon.Script;

import arc.Core;
import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Liquids;
import mindustry.entities.Fires;
import mindustry.entities.Puddles;
import mindustry.world.Tile;
import mindustry.world.meta.Env;

import static mindustry.Vars.*;

/** One opening ignition pass over oil terrain and spilled oil; native fire rules still apply. */
public final class InitialOilIgnitionScript extends MapScript{
    public static final String id = "initial-oil-ignite";
    private boolean complete;

    @Override public void update(){
        if(complete || net.client() || !build.enabled || !state.isGame() || state.isEditor()
                || state.isPaused() || state.gameOver || !state.rules.fire || !state.rules.hasEnv(Env.oxygen)) return;
        for(Tile tile : world.tiles){
            var puddle = Puddles.get(tile);
            if(tile.floor().liquidDrop == Liquids.oil
                    || puddle != null && puddle.liquid == Liquids.oil && puddle.amount > 0f){
                Fires.create(tile);
            }
        }
        complete = true;
    }

    @Override public void write(Writes write){ write.bool(complete); }
    @Override public void read(Reads read){ complete = read.bool(); }
    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("script.initial-oil-ignite.description")).wrap().width(300f);
    }
}
