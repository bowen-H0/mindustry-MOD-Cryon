package cryon.Type;

import arc.math.Mathf;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import cryon.Type.VacuumSegment.VacuumSegmentBuild;

/** Converts buffered D/T gas to cold plasma only in the immediately forward allied segment. */
public class VacuumFuelInjector extends FusionBlock {
    public Liquid deuterium, tritium;
    public float injectionPerSecond = 6f;

    public VacuumFuelInjector(String name){
        super(name);
        rotate = solid = update = hasLiquids = hasPower = true;
        canOverdrive = false;
        health = 300;
        liquidCapacity = 40f;
        consumePower(1.5f);
        buildType = VacuumFuelInjectorBuild::new;
    }

    @Override public void init(){
        if(deuterium == null) deuterium = Vars.content.liquid("cryon-deuterium");
        if(tritium == null) tritium = Vars.content.liquid("cryon-tritium");
        super.init();
    }

    public class VacuumFuelInjectorBuild extends FusionBuild {
        @Override public boolean acceptLiquid(Building source, Liquid liquid){
            return (liquid == deuterium || liquid == tritium) && liquid != null
                    && (source == null || (source.team == team && relativeTo(source) != rotation))
                    && liquids.get(liquid) < liquidCapacity;
        }
        @Override public void updateTile(){
            if(disabled || !enabled || efficiency <= 0f || deuterium == null || tritium == null) return;
            Building target = front();
            if(!(target instanceof VacuumSegmentBuild) || target.team != team) return;
            PlasmaCore core = ((VacuumSegmentBuild)target).plasma;
            float demand = injectionPerSecond * Math.min(delta(), 30f) / 60f * Mathf.clamp(efficiency);
            float d = Math.min(demand, liquids.get(deuterium)), t = Math.min(demand, liquids.get(tritium));
            float scale = Math.min(1f, Math.max(0f, PlasmaCore.capacity - core.amount()) / Math.max(0.0001f, d + t));
            liquids.remove(deuterium, core.inject(true, d * scale));
            liquids.remove(tritium, core.inject(false, t * scale));
        }
    }
}
