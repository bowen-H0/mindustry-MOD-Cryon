package cryon.Type;

import mindustry.Vars;
import mindustry.graphics.Drawf;
import mindustry.graphics.Pal;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/** PF stabilizes the column; CS induces loop current and supplies ohmic startup heat. */
public class FusionMagnet extends FusionBlock {
    public enum Kind { pf, cs }
    public final Kind kind;
    public float range = 8f * Vars.tilesize;

    public FusionMagnet(String name, Kind kind){
        super(name);
        this.kind = kind;
        solid = update = hasPower = true;
        canOverdrive = false;
        health = 320;
        consumePower(kind == Kind.pf ? 8f : 12f);
        buildType = FusionMagnetBuild::new;
    }

    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.range, range / Vars.tilesize, StatUnit.blocks);
    }

    public class FusionMagnetBuild extends FusionBuild {
        public float strength(){ return !disabled && enabled ? Math.min(1f, efficiency) : 0f; }
        @Override public void drawSelect(){ super.drawSelect(); Drawf.dashCircle(x, y, range, Pal.accent); }
    }
}
