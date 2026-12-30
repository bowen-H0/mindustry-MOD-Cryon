package cryon.Type;

import arc.math.Mathf;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import cryon.Type.VacuumSegment.VacuumSegmentBuild;
import cryon.Type.FusionMagnet.FusionMagnetBuild;

/** Cached same-team orthogonal graph; one physics update per network, independent of build order. */
public final class VacuumNetwork {
    public final Seq<VacuumSegmentBuild> members = new Seq<>();
    public final Seq<FusionMagnetBuild> magnets = new Seq<>();
    public final Seq<VacuumSegmentBuild> loop = new Seq<>();
    public boolean closed, invalid;
    public float circulationPhase;
    private float circulationRate;
    private float[] changeD, changeT, changeA, changeEnergy;
    private float lastTime = Float.NaN, accumulator, scanTimer;
    public static final float stepTicks = 5f;

    public static VacuumNetwork discover(VacuumSegmentBuild start){
        VacuumNetwork network = new VacuumNetwork();
        ObjectSet<VacuumSegmentBuild> visited = new ObjectSet<>();
        network.members.add(start); visited.add(start);
        boolean cycle = true;
        for(int index = 0; index < network.members.size; index++){
            VacuumSegmentBuild build = network.members.get(index);
            if(build.network != null) build.network.invalid = true;
            int degree = 0;
            for(Building other : build.proximity){
                if(build.connects(other)){
                    degree++;
                    VacuumSegmentBuild next = (VacuumSegmentBuild)other;
                    if(visited.add(next)) network.members.add(next);
                }
            }
            if(degree != 2) cycle = false;
        }
        // Minimum torus is a 3x3 array of modules: a 6x6-tile perimeter with 2x2 parts.
        network.closed = cycle && network.members.size >= 8;
        int index = 0;
        for(VacuumSegmentBuild build : network.members){
            build.network = network; build.transportIndex = index++; build.loopIndex = -1;
        }
        int count = network.members.size;
        network.changeD = new float[count]; network.changeT = new float[count];
        network.changeA = new float[count]; network.changeEnergy = new float[count];
        if(network.closed){
            VacuumSegmentBuild first = network.members.first();
            for(VacuumSegmentBuild build : network.members) if(build.pos() < first.pos()) first = build;
            VacuumSegmentBuild previous = null, current = first;
            do {
                current.loopIndex = network.loop.size;
                network.loop.add(current);
                VacuumSegmentBuild next = null;
                for(Building other : current.proximity) if(current.connects(other) && other != previous)
                    if(next == null || other.pos() < next.pos()) next = (VacuumSegmentBuild)other;
                previous = current; current = next;
            } while(current != first);
        }
        for(VacuumSegmentBuild build : network.members){
            VacuumSegmentBuild entry = null, exit = null;
            if(network.closed){
                entry = network.loop.get((build.loopIndex + count - 1) % count);
                exit = network.loop.get((build.loopIndex + 1) % count);
            }else{
                for(Building other : build.proximity) if(build.connects(other)){
                    if(exit == null) exit = (VacuumSegmentBuild)other;
                    else if(entry == null) entry = (VacuumSegmentBuild)other;
                }
            }
            build.channel = new PlasmaChannel(build, entry, exit);
        }
        return network;
    }

    public void update(){
        if(members.contains(member -> ((FusionBlock)member.block).disabled)) return;
        if(lastTime == Time.time || invalid) return;
        lastTime = Time.time;
        accumulator += Math.min(Time.delta, 30f);
        while(accumulator >= stepTicks && !invalid){
            accumulator -= stepTicks;
            simulate(stepTicks / 60f);
        }
    }

    private void scanMagnets(){
        magnets.clear();
        for(VacuumSegmentBuild member : members){
            Vars.indexer.eachBlock(member.team, member.x, member.y, 8f * Vars.tilesize,
                    b -> b instanceof FusionMagnetBuild, b -> magnets.addUnique((FusionMagnetBuild)b));
        }
    }

    /** Magnetically coupled current and conducting walls equalize; plasma remains spatially local. */
    private void equalizeSupport(){
        float current = 0f, wall = 0f;
        for(VacuumSegmentBuild build : members){
            PlasmaCore core = build.plasma;
            current += core.current; wall += core.wallHeat;
        }
        for(VacuumSegmentBuild build : members){
            PlasmaCore core = build.plasma;
            core.current = current / members.size; core.wallHeat = wall / members.size;
        }
    }

    private void clearChanges(){
        java.util.Arrays.fill(changeD, 0f); java.util.Arrays.fill(changeT, 0f);
        java.util.Arrays.fill(changeA, 0f); java.util.Arrays.fill(changeEnergy, 0f);
    }

    private void exchange(int from, int to, float d, float t, float ash, float energy){
        changeD[from] -= d; changeD[to] += d; changeT[from] -= t; changeT[to] += t;
        changeA[from] -= ash; changeA[to] += ash; changeEnergy[from] -= energy; changeEnergy[to] += energy;
    }

    private void commitChanges(){
        for(VacuumSegmentBuild build : members){
            PlasmaCore core = build.plasma;
            int index = build.transportIndex;
            float energy = Math.max(0f, core.energy() + changeEnergy[index]);
            core.deuterium = Math.max(0f, core.deuterium + changeD[index]);
            core.tritium = Math.max(0f, core.tritium + changeT[index]);
            core.helium = Math.max(0f, core.helium + changeA[index]);
            core.temperature = core.amount() > 0f ? energy / core.amount() : 0f;
            core.refresh();
        }
    }

    /** Simultaneous finite-volume edge exchange: matter and energy cannot skip empty neighbors. */
    public void transport(float seconds){
        clearChanges();
        int degree = 1;
        for(VacuumSegmentBuild build : members) degree = Math.max(degree, build.channel.portCount);
        float fraction = Math.min(0.8f / degree, seconds * 1.5f);
        for(VacuumSegmentBuild a : members) for(Building other : a.proximity){
            if(!a.connects(other) || a.pos() >= other.pos()) continue;
            VacuumSegmentBuild b = (VacuumSegmentBuild)other;
            PlasmaCore ac = a.plasma, bc = b.plasma;
            exchange(a.transportIndex, b.transportIndex, (ac.deuterium - bc.deuterium) * fraction,
                    (ac.tritium - bc.tritium) * fraction, (ac.helium - bc.helium) * fraction,
                    (ac.energy() - bc.energy()) * fraction);
        }
        commitChanges();
        if(!closed) return;
        float current = 0f;
        for(VacuumSegmentBuild build : members) current += build.plasma.current;
        float rate = 4f * current / members.size;
        circulationRate = rate;
        float moving = 1f - (float)Math.exp(-seconds * rate);
        circulationPhase += seconds * rate;
        clearChanges();
        for(int index = 0; index < loop.size; index++){
            VacuumSegmentBuild a = loop.get(index), b = loop.get((index + 1) % loop.size);
            PlasmaCore core = a.plasma;
            exchange(a.transportIndex, b.transportIndex, core.deuterium * moving, core.tritium * moving,
                    core.helium * moving, core.energy() * moving);
        }
        commitChanges();
    }

    public float visualPhase(){ return circulationPhase + circulationRate * accumulator / 60f; }

    /** Liquids diffuse along each edge, never use Conduit's facing or pressure transport. */
    public void diffuseLiquids(float seconds){
        float fraction = Math.min(0.25f, seconds * 3f);
        for(VacuumSegmentBuild a : members) for(Building other : a.proximity){
            if(!a.connects(other) || a.pos() >= other.pos()) continue;
            VacuumSegmentBuild b = (VacuumSegmentBuild)other;
            for(Liquid liquid : Vars.content.liquids()){
                float difference = a.liquids.get(liquid) / a.block.liquidCapacity - b.liquids.get(liquid) / b.block.liquidCapacity;
                VacuumSegmentBuild from = difference > 0f ? a : b, to = difference > 0f ? b : a;
                float amount = Math.min(Math.abs(difference) * Math.min(a.block.liquidCapacity, b.block.liquidCapacity) * fraction,
                        Math.max(0f, to.block.liquidCapacity - to.liquids.get(liquid)));
                amount = Math.min(amount, from.liquids.get(liquid));
                if(amount > 0.000001f){ from.liquids.remove(liquid, amount); to.liquids.add(liquid, amount); }
            }
        }
    }

    public void simulate(float seconds){
        scanTimer -= seconds;
        if(scanTimer <= 0f){ scanMagnets(); scanTimer = 0.5f; }
        equalizeSupport();
        transport(seconds);
        diffuseLiquids(seconds);
        // CS induces current throughout the linked torus, even when the CS sits inside its empty center.
        float cs = 0f;
        for(FusionMagnetBuild magnet : magnets){
            if(!magnet.isValid() || magnet.team != members.first().team) continue;
            FusionMagnet block = (FusionMagnet)magnet.block;
            if(block.kind == FusionMagnet.Kind.cs) cs += magnet.strength();
        }
        cs = Mathf.clamp(cs);
        for(VacuumSegmentBuild build : members){
            float pf = 0f;
            for(FusionMagnetBuild magnet : magnets){
                if(!magnet.isValid() || magnet.team != build.team) continue;
                FusionMagnet block = (FusionMagnet)magnet.block;
                if(block.kind == FusionMagnet.Kind.pf && build.within(magnet, block.range)) pf += magnet.strength();
            }
            boolean wasQuenched = build.plasma.quenched;
            // A CS has a finite heating budget shared by the loop, rather than multiplied by its length.
            if(closed) build.plasma.addEnergy(40f * cs * (1f - build.plasma.current) * seconds / members.size);
            build.plasma.advance(seconds, closed, build.tfField(), Mathf.clamp(pf), cs);
            if(!Vars.headless && build.plasma.quenched && !wasQuenched)
                mindustry.content.Fx.steam.at(build.x, build.y);
        }
        // Conduct heat to the divertor without creating or discarding wall energy.
        float wall = 0f;
        for(VacuumSegmentBuild build : members) wall += build.plasma.wallHeat;
        for(VacuumSegmentBuild build : members){
            build.plasma.wallHeat = wall / members.size;
            build.service(seconds);
            build.plasma.wallHeat *= (float)Math.exp(-0.002f * seconds);
            float limit = ((VacuumSegment)build.block).maxWallHeat;
            build.plasma.wallHeat = Math.min(build.plasma.wallHeat, limit * 0.85f);
        }
    }
}
