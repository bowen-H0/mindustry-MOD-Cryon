package cryon.Type;

import arc.Core;
import arc.scene.ui.layout.Table;
import cryon.Features.CampaignLiquidNetwork;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.ItemSelection;

/** A selectable liquid sink for remote senders, with normal adjacent pipe output. */
public class LiquidNetworkReceiver extends LiquidNetworkNode{
    public LiquidNetworkReceiver(String name){
        super(name);
        CampaignLiquidNetwork.install();
        outputsLiquid = true;
        saveConfig = copyConfig = true;
        buildType = LiquidNetworkReceiverBuild::new;
        config(Liquid.class, (LiquidNetworkReceiverBuild build, Liquid liquid) -> build.selected = liquid);
        configClear((LiquidNetworkReceiverBuild build) -> build.selected = null);
    }

    public class LiquidNetworkReceiverBuild extends LiquidNetworkBuild{
        public Liquid selected;
        @Override public boolean sending(){ return false; }
        @Override public Object config(){ return selected; }
        // Ordinary pipes cannot feed a receiver; network transfer is explicitly validated by the sender.
        @Override public boolean acceptLiquid(Building source, Liquid liquid){ return false; }

        public float spaceFor(Liquid liquid){
            return enabled && selected == liquid ? Math.max(0f, liquidCapacity - stored()) : 0f;
        }

        @Override public void updateTile(){
            if(!enabled) return;
            if(!Vars.net.client() && Vars.state.isCampaign() && selected != null){
                float amount = CampaignLiquidNetwork.receive(Vars.state.getSector(), team, selected,
                        Math.min(10f * delta(), spaceFor(selected)));
                if(amount > 0f) liquids.add(selected, amount);
            }
            // Drain old contents as well after the player changes the selected type.
            for(Liquid liquid : Vars.content.liquids()){
                if(liquids.get(liquid) > 0.0001f) dumpLiquid(liquid);
            }
        }

        @Override public void buildConfiguration(Table table){
            if(!Vars.state.isCampaign()){
                table.add("@cryon.liquid-network.campaign-only").width(300f).wrap().pad(8f).row();
            }
            table.add("@cryon.liquid-network.select-liquid").pad(6f).row();
            table.label(() -> Core.bundle.format("cryon.liquid-network.pending", (int)CampaignLiquidNetwork.available(
                    Vars.state.getSector(), team, selected))).pad(6f).row();
            ItemSelection.buildTable(LiquidNetworkReceiver.this, table,
                    Vars.content.liquids().select(liquid -> !liquid.hidden),
                    () -> selected, this::configure, 5, 6);
            table.row();
            table.button("@clear", () -> configure(null)).size(240f, 44f);
        }

        @Override public byte version(){ return 1; }
        @Override public void write(Writes write){
            super.write(write);
            write.s(selected == null ? -1 : selected.id);
        }
        @Override public void read(Reads read, byte revision){
            super.read(read, revision);
            selected = revision >= 1 ? Vars.content.liquid(read.s()) : null;
        }
    }
}
