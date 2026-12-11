package cryon.Type;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.io.*;
import cryon.Content.CryonItems;
import cryon.Content.NanoEnvironment;
import cryon.Fx.NanoFeedbackFx;
import mindustry.content.*;
import mindustry.entities.Damage;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.*;
import static mindustry.Vars.*;

/** Separate seed input, finite molding batches and caustic-controlled reaction capacity. */
public class NanoReactor extends Block{
    public float cycleTime = 600f, capacityLimit = 100f;
    public float capacityGrowth = 0.8f / 60f, burnTime = 60f, capacityBurn = 2f;
    public int seedCapacity = 30;
    public static final Color nanoColor = Color.valueOf("4ce68c");

    public NanoReactor(String name){
        super(name);
        requirements(Category.crafting, ItemStack.with(Items.silicon, 600, Items.titanium, 500,
            Items.phaseFabric, 150, Items.surgeAlloy, 200));
        size = 4; health = 2400;
        update = solid = hasItems = acceptsItems = hasPower = true;
        outputsPower = false; itemCapacity = 60; canOverdrive = false;
        consumePowerCond(30f, (NanoReactorBuild b) -> b.canReplicate() || b.capacity > 0f);
        buildType = NanoReactorBuild::new;
    }

    @Override public boolean outputsItems(){ return true; }
    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.productionTime, cycleTime / 60f, StatUnit.seconds);
        stats.add(Stat.input, Core.bundle.get("stat.cryon-nano-food"));
        stats.add(Stat.output, Core.bundle.get("stat.cryon-nano-replication"));
    }
    @Override public void setBars(){
        super.setBars();
        addBar("nano-input", (NanoReactorBuild b) -> new Bar(
            () -> Core.bundle.format("bar.cryon-nano-input", b.seeds, seedCapacity),
            () -> nanoColor, () -> b.seeds / (float)seedCapacity));
        addBar("nano-capacity", (NanoReactorBuild b) -> new Bar(
            () -> Core.bundle.get("bar.cryon-nano-capacity"), () -> Color.scarlet,
            () -> b.capacity / capacityLimit));
        addBar("nano-molding", (NanoReactorBuild b) -> new Bar(
            () -> Core.bundle.get("bar.cryon-nano-molding"), () -> nanoColor,
            () -> b.progress / cycleTime));
    }

    public class NanoReactorBuild extends Building{
        public float progress, capacity, burnProgress;
        public int seeds;
        private float dumpClock;
        private boolean exploded;

        public float replicationSpeed(){ return 1f + Math.max(0, seeds - 1) / (float)(seedCapacity - 1); }
        public boolean canReplicate(){ return enabled && seeds > 0; }
        @Override public int getMaximumAccepted(Item item){
            return item == CryonItems.nanoMaterial ? seedCapacity : item == CryonItems.sodiumHydroxide ? itemCapacity : 0;
        }
        @Override public boolean acceptItem(Building source, Item item){
            return item == CryonItems.nanoMaterial ? seeds < seedCapacity
                : item == CryonItems.sodiumHydroxide && items.get(item) < itemCapacity;
        }
        @Override public int acceptStack(Item item, int amount, Teamc source){
            if(item == CryonItems.nanoMaterial) return Math.min(amount, seedCapacity - seeds);
            return item == CryonItems.sodiumHydroxide ? super.acceptStack(item, amount, source) : 0;
        }
        @Override public void handleItem(Building source, Item item){
            if(item == CryonItems.nanoMaterial) seeds = Math.min(seedCapacity, seeds + 1);
            else if(item == CryonItems.sodiumHydroxide) super.handleItem(source, item);
        }
        @Override public void handleStack(Item item, int amount, Teamc source){
            if(item == CryonItems.nanoMaterial) seeds = Math.min(seedCapacity, seeds + amount);
            else if(item == CryonItems.sodiumHydroxide) super.handleStack(item, amount, source);
        }
        @Override public boolean canDump(Building to, Item item){ return item == CryonItems.nanoMaterial; }
        @Override public void updateTile(){
            if(net.client()) return;
            dumpClock += Time.delta;
            if(dumpClock >= 5f){
                dumpClock %= 5f;
                for(int i = 0; i < 16 && items.get(CryonItems.nanoMaterial) > 0; i++){
                    if(!dump(CryonItems.nanoMaterial)) break;
                }
            }
            if(!enabled || power.status < 0.98f) return;
            // Burning excess capacity remains possible when the input is empty.
            if(capacity > 0f && items.has(CryonItems.sodiumHydroxide)){
                burnProgress += Time.delta;
                while(burnProgress >= burnTime && items.has(CryonItems.sodiumHydroxide)){
                    burnProgress -= burnTime;
                    items.remove(CryonItems.sodiumHydroxide, 1);
                    capacity = Math.max(0f, capacity - capacityBurn);
                }
            }
            if(!canReplicate()) return;
            float step = Time.delta * replicationSpeed();
            capacity += capacityGrowth * step;
            if(capacity >= capacityLimit){ kill(); return; }
            progress += step;
            while(progress >= cycleTime){
                progress -= cycleTime;
                // Input seeds never join output inventory. Blocked output cannot feed back or explode.
                int output = Math.min(seeds * 2, Math.max(0, itemCapacity - items.get(CryonItems.nanoMaterial)));
                items.add(CryonItems.nanoMaterial, output);
                NanoFeedbackFx.event(NanoFeedbackFx.grow, x, y, size, 2);
            }
        }
        @Override public void onDestroyed(){
            if(!exploded && !net.client()){
                exploded = true; // Set before area damage: adjacent reactors can chain-react.
                int radius = 6 + Math.min(10, (int)(capacity / 10f));
                NanoEnvironment.seed(x, y, radius);
                NanoFeedbackFx.event(NanoFeedbackFx.explosion, x, y, radius * tilesize, 3);
                Damage.damage(x, y, radius * tilesize, 2000f + capacity * 8f);
            }
            super.onDestroyed();
        }
        @Override public void draw(){
            super.draw();
            Draw.color(nanoColor, Color.scarlet, Mathf.clamp(capacity / capacityLimit));
            Draw.alpha(0.4f + Mathf.absin(Time.time, 8f, 0.4f));
            Fill.circle(x, y, 2f + 4f * Mathf.clamp(seeds / (float)seedCapacity));
            Draw.reset();
            if(capacity > capacityLimit * 0.75f){
                NanoFeedbackFx.ambient(NanoFeedbackFx.warning, x, y, 0f, 12f);
            }else if(canReplicate() && power.status >= 0.98f){
                NanoFeedbackFx.ambient(NanoFeedbackFx.charge, x, y, 0f, 22f);
            }
        }
        @Override public byte version(){ return 2; }
        @Override public void write(Writes w){
            super.write(w); w.f(progress); w.f(capacity); w.i(seeds); w.f(burnProgress);
        }
        @Override public void read(Reads r, byte revision){
            super.read(r, revision);
            progress = r.f();
            float oldDanger = r.f();
            if(revision >= 2){
                capacity = oldDanger; seeds = Mathf.clamp(r.i(), 0, seedCapacity); burnProgress = r.f();
            }else{
                // Old inventory becomes a bounded seed input; discard the retired food stocks.
                seeds = Math.min(seedCapacity, items.get(CryonItems.nanoMaterial));
                items.clear();
                capacity = Math.min(capacityLimit * 0.99f, oldDanger / 180f * capacityLimit);
                progress = Math.min(progress, cycleTime);
            }
        }
    }
}
