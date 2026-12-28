package cryon.Type;

import arc.Core;
import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import cryon.Features.CampaignLiquidNetwork;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.type.Sector;

/** Launch-pad-style transport to another established sector of the current planet. */
public class LiquidNetworkSender extends LiquidNetworkNode{
    public float transferRate = 10f;
    public LiquidNetworkSender(String name){
        super(name);
        CampaignLiquidNetwork.install();
        buildType = LiquidNetworkSenderBuild::new;
        config(Integer.class, (LiquidNetworkSenderBuild build, Integer id) -> {
            Sector source = Vars.state.getSector();
            if(source != null && id >= 0 && id < source.planet.sectors.size){
                Sector target = source.planet.sectors.get(id);
                if(target != source && target.hasBase()){
                    source.info.destination = target;
                    source.saveInfo();
                    build.destination = id;
                }
            }
        });
        configClear((LiquidNetworkSenderBuild build) -> build.destination = -1);
    }
    public class LiquidNetworkSenderBuild extends LiquidNetworkBuild{
        public int destination = -1;
        private int nextLiquid;
        @Override public boolean sending(){ return true; }
        @Override public float stored(){ return liquids.currentAmount(); }
        @Override public Object config(){ return destination < 0 ? null : destination; }
        public Sector destination(){
            Sector source = Vars.state.getSector();
            return source == null ? null : source.info.destination;
        }
        @Override public boolean acceptLiquid(Building source, Liquid liquid){
            // All types/directions are accepted, independently of configuration or transport status.
            return (source == null || source.team == team) && liquids.get(liquid) < liquidCapacity;
        }
        @Override public void updateTile(){
            if(!enabled || Vars.net.client() || !Vars.state.isCampaign()) return;
            Sector target = destination();
            if(target == null || !target.hasBase()) return;
            float remaining = Math.max(0f, transferRate * delta());
            int count = Vars.content.liquids().size;
            // Rotate priority so a continuous input cannot starve other liquid types.
            for(int i = 0; i < count && remaining > 0f; i++){
                Liquid liquid = Vars.content.liquids().get((nextLiquid + i) % count);
                float sent = CampaignLiquidNetwork.send(target, team, liquid, Math.min(remaining, liquids.get(liquid)));
                if(sent > 0f){ liquids.remove(liquid, sent); remaining -= sent; }
            }
            if(count > 0) nextLiquid = (nextLiquid + 1) % count;
        }
        @Override public arc.Graphics.Cursor getCursor(){
            return !Vars.state.isCampaign() || Vars.net.client()
                    ? arc.Graphics.Cursor.SystemCursor.arrow : super.getCursor();
        }
        @Override public boolean shouldShowConfigure(mindustry.gen.Player player){
            return Vars.state.isCampaign();
        }
        @Override public void display(Table table){
            super.display(table);
            if(!Vars.state.isCampaign() || Vars.net.client() || team != Vars.player.team()) return;
            table.row();
            table.label(() -> {
                Sector target = destination();
                return Core.bundle.format("launch.destination", target == null || !target.hasBase()
                        ? Core.bundle.get("sectors.nonelaunch") : "[accent]" + target.name());
            }).pad(4).wrap().width(200f).left();
        }
        @Override public void buildConfiguration(Table table){
            if(!Vars.state.isCampaign() || Vars.net.client()){
                deselect();
                return;
            }
            table.button(mindustry.gen.Icon.upOpen, mindustry.ui.Styles.cleari, () -> {
                Vars.ui.planet.showSelect(Vars.state.rules.sector, other -> {
                    if(Vars.state.isCampaign() && other.planet == Vars.state.rules.sector.planet){
                        Sector previous = Vars.state.rules.sector.info.destination;
                        Vars.state.rules.sector.info.destination = other;
                        if(previous != null) previous.info.refreshImportRates(Vars.state.getPlanet());
                        Vars.state.rules.sector.saveInfo();
                    }
                });
                deselect();
            }).size(40f);
        }
        @Override public byte version(){ return 1; }
        @Override public void write(Writes write){ super.write(write); write.i(destination); }
        @Override public void read(Reads read, byte revision){
            super.read(read, revision);
            destination = revision >= 1 ? read.i() : -1;
        }
    }
}
