package cryon.Type;

import arc.util.io.*;
import cryon.Content.CryonItems;
import mindustry.content.Liquids;
import mindustry.gen.Building;
import mindustry.type.Item;

/** A ring member which extracts helium ash and rejects wall heat with optional water cooling. */
public class DivertorSegment extends VacuumSegment {
    public float ashPerSecond = 1f, passiveCooling = 40f, waterPerSecond = 6f, heatPerWater = 100f;

    public DivertorSegment(String name){
        super(name);
        hasItems = true;
        itemCapacity = 30;
        allowConfigInventory = false;
        buildType = DivertorSegmentBuild::new;
    }
    @Override public boolean outputsItems(){ return true; }

    public class DivertorSegmentBuild extends VacuumSegmentBuild {
        /** Fractional ash item, preserved through saves; never discard ash into a full buffer. */
        public float ashProgress, exhaustPower;
        @Override public boolean acceptItem(Building source, Item item){ return false; }

        @Override public void service(float seconds){
            exhaustPower = 0f;
            if(!enabled) return;
            float room = Math.max(0f, itemCapacity - items.total() - ashProgress);
            float removed = Math.min(plasma.helium, Math.min(room, ashPerSecond * seconds) * 2f);
            plasma.helium -= removed;
            plasma.wallHeat += removed * plasma.temperature;
            ashProgress += removed / 2f;
            int whole = (int)ashProgress;
            if(whole > 0){ items.add(CryonItems.heliumAsh, whole); ashProgress -= whole; }
            plasma.refresh();

            float passive = Math.min(plasma.wallHeat, passiveCooling * seconds);
            plasma.wallHeat -= passive;
            float water = Math.min(liquids.get(Liquids.water), Math.min(waterPerSecond * seconds, plasma.wallHeat / heatPerWater));
            if(water > 0f) liquids.remove(Liquids.water, water);
            float heat = passive + water * heatPerWater;
            plasma.wallHeat = Math.max(0f, plasma.wallHeat - water * heatPerWater);
            exhaustPower = seconds > 0f ? heat / seconds : 0f;
        }

        @Override public void updateTile(){ if(disabled) return; super.updateTile(); dump(CryonItems.heliumAsh); }
        @Override public float heat(){ return disabled ? 0f : super.heat() + exhaustPower / 100f / Math.max(1, heatConsumers()); }
        private int heatConsumers(){
            int count = 0;
            for(Building other : proximity) if(other instanceof mindustry.world.blocks.heat.HeatConsumer) count++;
            return count;
        }
        @Override public void write(Writes write){ super.write(write); write.f(ashProgress); }
        @Override public void read(Reads read, byte revision){
            super.read(read, revision); float saved = read.f();
            ashProgress = Float.isFinite(saved) ? Math.max(0f, Math.min(saved, 0.999999f)) : 0f;
            exhaustPower = 0f;
        }
    }
}
