package cryon.Script;

import arc.Core;
import arc.scene.ui.layout.Table;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;
import mindustry.world.modules.ItemModule;

import static mindustry.Vars.*;

/** Supplies real resources across planet restrictions using native, synchronized core inventories. */
public final class CoreSupplyScript extends MapScript{
    public static final String id = "core-supply";
    private float timer;
    private final ObjectSet<ItemModule> visited = new ObjectSet<>();
    private final Seq<ItemStack> refill = new Seq<>();

    @Override public void update(){
        if(net.client() || !build.enabled || team() == Team.derelict || !state.isGame()
                || state.isEditor() || state.isPaused() || state.gameOver) return;
        timer -= delta();
        if(timer > 0f) return;
        timer = 60f;
        visited.clear();
        for(CoreBuild core : team().cores()){
            if(!core.isValid() || core.team != team() || core.items == null || core.storageCapacity <= 0
                    || !visited.add(core.items)) continue;
            refill.clear();
            for(Item item : content.items()){
                // Skip internal category placeholders, without filtering by planet or research.
                if(!item.hidden && core.items.get(item) < core.storageCapacity)
                    refill.add(new ItemStack(item, core.storageCapacity));
            }
            if(!refill.isEmpty()) Call.setItems(core, refill.toArray(ItemStack.class));
        }
    }

    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("script.core-supply.description")).wrap().width(300f);
    }
}
