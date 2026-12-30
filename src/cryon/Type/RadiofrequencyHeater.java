package cryon.Type;

import arc.math.Mathf;
import mindustry.gen.Building;
import cryon.Type.VacuumSegment.VacuumSegmentBuild;

/** Directional RF launcher; empty chambers cannot accumulate free heating energy. */
public class RadiofrequencyHeater extends FusionBlock {
    public float heatingPerSecond = 600f;
    public RadiofrequencyHeater(String name){
        super(name);
        rotate = solid = update = hasPower = true;
        canOverdrive = false;
        health = 300;
        consumePower(30f);
        buildType = RadiofrequencyHeaterBuild::new;
    }
    public class RadiofrequencyHeaterBuild extends FusionBuild {
        @Override public void updateTile(){
            if(disabled || !enabled || efficiency <= 0f) return;
            Building target = front();
            if(target instanceof VacuumSegmentBuild && target.team == team)
                ((VacuumSegmentBuild)target).plasma.addEnergy(
                        heatingPerSecond * Math.min(delta(), 30f) / 60f * Mathf.clamp(efficiency));
        }
    }
}
