package cryon.Type;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.geom.Point2;
import arc.util.*;
import arc.util.io.*;
import mindustry.Vars;
import mindustry.entities.units.BuildPlan;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.graphics.*;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Edges;
import mindustry.world.blocks.heat.HeatBlock;
import mindustry.world.blocks.heat.HeatConsumer;

/** Undirected vacuum chamber. LiquidModule and PlasmaCore are independent stores. */
public class VacuumSegment extends FusionBlock {
    public TextureRegion centerRegion;
    public float toroidalField;
    public float maxWallHeat = 1200f;
    public static final Color plasmaColor = Color.valueOf("e9a4ff");
    public static final Color plasmaCoolColor = Color.valueOf("83b9ef");

    public VacuumSegment(String name){
        super(name);
        health = 500;
        update = solid = hasLiquids = outputsLiquid = true;
        rotate = false;
        canOverdrive = false;
        noUpdateDisabled = false;
        liquidCapacity = 30f;
        buildType = VacuumSegmentBuild::new;
    }

    @Override public void load(){
        super.load();
        centerRegion = Core.atlas.find(name + "-top", Core.atlas.find(name + "-center", region));

    }

    /** Positive overlap along a shared footprint edge; diagonal corner contacts are excluded. */
    public static int connectionDirection(int ax, int ay, int as, int bx, int by, int bs){
        int aminX = ax - (as - 1) / 2, amaxX = ax + as / 2;
        int aminY = ay - (as - 1) / 2, amaxY = ay + as / 2;
        int bminX = bx - (bs - 1) / 2, bmaxX = bx + bs / 2;
        int bminY = by - (bs - 1) / 2, bmaxY = by + bs / 2;
        if(Math.max(aminY, bminY) <= Math.min(amaxY, bmaxY)){
            if(amaxX + 1 == bminX) return 0;
            if(bmaxX + 1 == aminX) return 2;
        }
        if(Math.max(aminX, bminX) <= Math.min(amaxX, bmaxX)){
            if(amaxY + 1 == bminY) return 1;
            if(bmaxY + 1 == aminY) return 3;
        }
        return -1;
    }

    @Override public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> plans){
        final boolean[] connected = new boolean[4];
        for(Point2 edge : Edges.getEdges(size)){
            Building existing = Vars.world.build(plan.x + edge.x, plan.y + edge.y);
            if(!(existing instanceof VacuumSegmentBuild) || Vars.player == null || existing.team != Vars.player.team()) continue;
            final boolean[] removed = {false};
            plans.each(other -> {
                if(other.x == existing.tileX() && other.y == existing.tileY()) removed[0] = true;
            });
            if(!removed[0]){
                int direction = connectionDirection(plan.x, plan.y, size, existing.tileX(), existing.tileY(), existing.block.size);
                if(direction >= 0) connected[direction] = true;
            }
        }
        plans.each(other -> {
            if(!other.breaking && other.block instanceof VacuumSegment){
                int direction = connectionDirection(plan.x, plan.y, size, other.x, other.y, other.block.size);
                if(direction >= 0) connected[direction] = true;
            }
        });
        float width = size * Vars.tilesize;
        float[] ports = new float[16];
        int count = 0;
        for(int direction = 0; direction < 4; direction++) if(connected[direction]){
            ports[count * 2] = direction == 0 ? width / 2f : direction == 2 ? -width / 2f : 0f;
            ports[count * 2 + 1] = direction == 1 ? width / 2f : direction == 3 ? -width / 2f : 0f;
            count++;
        }
        if(bottomRegion.found()) Draw.rect(bottomRegion, plan.drawx(), plan.drawy(), width, width);
        VacuumPlasmaRenderer.previewFloor(plan.drawx(), plan.drawy(), ports, count);
        VacuumPlasmaRenderer.shell(centerRegion, plan.drawx(), plan.drawy(), width, ports, count);
    }

    @Override public void setBars(){
        super.setBars();
        addBar("fusion-loop", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.get(b.closed() ? "bar.cryon-loop-closed" : "bar.cryon-loop-open"),
                () -> b.closed() ? Pal.heal : Pal.remove, () -> b.closed() ? 1f : 0f));
        addBar("plasma-temperature", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-plasma-temperature", Strings.fixed(b.plasma.temperature, 1)),
                () -> plasmaColor, () -> Mathf.clamp(b.plasma.temperature / 15f)));
        addBar("plasma-density", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-plasma-density", Strings.fixed(b.plasma.density * 100f, 1)),
                () -> Pal.accent, () -> Mathf.clamp(b.plasma.density)));
        addBar("plasma-confinement", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-plasma-confinement", Strings.fixed(b.plasma.confinementTime, 2)),
                () -> Pal.heal, () -> Mathf.clamp(b.plasma.confinementTime / 10f)));
        addBar("fusion-power", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-fusion-power", Strings.fixed(b.plasma.fusionPower, 1)),
                () -> Pal.lightOrange, () -> Mathf.clamp(b.plasma.fusionPower / 240f)));
        addBar("fusion-wall", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-fusion-wall", Strings.fixed(b.plasma.wallHeat, 0)),
                () -> Pal.lightOrange, () -> Mathf.clamp(b.plasma.wallHeat / maxWallHeat)));
        addBar("plasma-ash", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-plasma-ash", Strings.fixed(b.plasma.ashFraction() * 100f, 1)),
                () -> Color.gray, () -> b.plasma.ashFraction()));
        addBar("plasma-current", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-plasma-current", Strings.fixed(b.plasma.current * 100f, 0)),
                () -> Pal.accent, () -> b.plasma.current));
        addBar("plasma-field", (VacuumSegmentBuild b) -> new Bar(
                () -> Core.bundle.format("bar.cryon-plasma-field", Strings.fixed(b.plasma.magneticField, 2)),
                () -> Pal.accent, () -> Mathf.clamp(b.plasma.magneticField / 2.6f)));
        removeBar("plasma-confinement");
        removeBar("plasma-ash");
        removeBar("plasma-current");
        removeBar("plasma-field");
    }

    public class VacuumSegmentBuild extends FusionBuild implements HeatBlock {
        public final PlasmaCore plasma = new PlasmaCore();
        public VacuumNetwork network;
        public PlasmaChannel channel;
        public int transportIndex, loopIndex = -1;

        public boolean connects(Building other){ return other != this && other instanceof VacuumSegmentBuild && other.team == team; }
        public int connectionMask(){
            int mask = 0;
            for(Building other : proximity) if(connects(other)){
                int direction = connectionDirection(tileX(), tileY(), size, other.tileX(), other.tileY(), other.block.size);
                if(direction >= 0) mask |= 1 << direction;
            }
            return mask;
        }
        public VacuumNetwork network(){
            if(network == null || network.invalid) network = VacuumNetwork.discover(this);
            return network;
        }
        public boolean closed(){ return network().closed; }
        public void invalidate(){
            if(network != null) network.invalid = true;
            // Captures can reconnect components whose cached network excludes this tile.
            for(Point2 edge : Edges.getEdges(size)){
                Building other = nearby(edge.x, edge.y);
                if(other instanceof VacuumSegmentBuild){
                    VacuumNetwork adjacent = ((VacuumSegmentBuild)other).network;
                    if(adjacent != null) adjacent.invalid = true;
                }
            }
        }
        @Override public void onProximityUpdate(){ super.onProximityUpdate(); invalidate(); }
        @Override public void onProximityRemoved(){ invalidate(); super.onProximityRemoved(); }
        @Override public void onRemoved(){ invalidate(); super.onRemoved(); }
        @Override public void changeTeam(Team next){ invalidate(); super.changeTeam(next); invalidate(); }
        public float tfField(){ return toroidalField * (hasPower ? (enabled ? efficiency : 0f) : 1f); }
        @Override public boolean acceptLiquid(Building source, Liquid liquid){
            return (source == null || source.team == team) && liquids.get(liquid) < liquidCapacity;
        }
        @Override public boolean canDumpLiquid(Building to, Liquid liquid){ return !connects(to); }

        /** Subclasses may extract ash and waste heat, after plasma physics. */
        public void service(float seconds){}

        @Override public void updateTile(){
            if(disabled) return;
            network().update();
            for(Liquid liquid : Vars.content.liquids()) if(liquids.get(liquid) > 0.001f) dumpLiquid(liquid);
        }

        @Override public float heat(){
            if(disabled) return 0f;
            int consumers = 0;
            for(Building other : proximity) if(other instanceof HeatConsumer) consumers++;
            return plasma.wallHeat / 100f / Math.max(1, consumers);
        }
        @Override public float heatFrac(){ return disabled ? 0f : Mathf.clamp(plasma.wallHeat / maxWallHeat); }

        @Override public void draw(){
            float width = size * Vars.tilesize;
            network();
            if(bottomRegion.found()) Draw.rect(bottomRegion, x, y, width, width);
            VacuumPlasmaRenderer.floor(channel);
            float liquidTotal = 0f;
            Tmp.c1.set(Color.clear);
            for(Liquid liquid : Vars.content.liquids()){
                float amount = liquids.get(liquid);
                if(amount > 0f){ Tmp.c1.lerp(liquid.color, amount / (liquidTotal + amount)); liquidTotal += amount; }
            }
            if(liquidTotal > 0.001f){
                Draw.color(Tmp.c1, Mathf.clamp(liquidTotal / liquidCapacity) * 0.18f);
                Fill.circle(x, y, width * 0.25f); Draw.reset();
            }
            VacuumPlasmaRenderer.plasma(this);
            // Upper metalwork has openings at the actual shared ports, so neighboring plasma joins.
            VacuumPlasmaRenderer.shell(centerRegion, x, y, width, channel.ports, channel.portCount);
            if(plasma.wallHeat > maxWallHeat * 0.5f){
                Draw.color(Pal.lightOrange, Mathf.clamp((plasma.wallHeat / maxWallHeat - 0.5f) * 0.45f));
                VacuumPlasmaRenderer.shell(centerRegion, x, y, width, channel.ports, channel.portCount); Draw.reset();
            }
        }

        @Override public byte version(){ return 1; }
        @Override public void write(Writes write){ super.write(write); plasma.write(write); }
        @Override public void read(Reads read, byte revision){
            super.read(read, revision); plasma.read(read); invalidate(); network = null;
        }
    }
}
