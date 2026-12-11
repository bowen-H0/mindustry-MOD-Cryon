package cryon.Type;

import arc.Core;
import arc.math.Mathf;
import arc.util.Strings;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.blocks.defense.OverdriveProjector;
import mindustry.world.consumers.ConsumeLiquid;
import mindustry.world.meta.Stat;

import static mindustry.Vars.tilesize;

/** Native overdrive behavior with complete liquid-booster statistics and live readouts. */
public class SuperphaseOverdriveProjector extends OverdriveProjector{
    public SuperphaseOverdriveProjector(String name){
        super(name);
        buildType=SuperphaseOverdriveBuild::new;
    }
    private String speedText(float multiplier){
        return Core.bundle.format("cryon.overdrive.speed",Strings.autoFixed(multiplier,2),Mathf.round(Math.max(0f,multiplier-1f)*100f));
    }
    @Override public void setStats(){
        super.setStats();
        stats.remove(Stat.speedIncrease);
        stats.add(Stat.speedIncrease,speedText(speedBoost));
        // Native useTime is an item-consumption timer, not this liquid booster's production cycle.
        stats.remove(Stat.productionTime);
        stats.remove(Stat.booster);
        ConsumeLiquid booster=findConsumer(c->c instanceof ConsumeLiquid&&c.booster);
        if(booster!=null){
            stats.add(Stat.booster,table->{
                table.table(rows->{
                    rows.image(booster.liquid.uiIcon).size(32f).padRight(8f);
                    rows.add(booster.liquid.localizedName).left().padRight(10f);
                    rows.add(Core.bundle.format("cryon.overdrive.liquid-rate",Strings.autoFixed(booster.amount*60f,2))).left().row();
                    rows.add(speedText(speedBoost+speedBoostPhase)).colspan(3).left().row();
                    rows.add(Core.bundle.format("cryon.overdrive.boost-range",Strings.autoFixed((range+phaseRangeBoost)/tilesize,2)))
                        .colspan(3).left().row();
                }).left();
            });
        }
    }
    @Override public void setBars(){
        super.setBars();
        addBar("boost",(SuperphaseOverdriveBuild build)->new Bar(
            ()->speedText(build.realBoost()),()->Pal.accent,()->build.realBoost()/(speedBoost+speedBoostPhase)));
        addBar("overdrive-range",(SuperphaseOverdriveBuild build)->new Bar(
            ()->Core.bundle.format("cryon.overdrive.live-range",Strings.autoFixed(build.range()/tilesize,2)),
            ()->Pal.accent,()->build.range()/range));
    }
    public class SuperphaseOverdriveBuild extends OverdriveBuild{
        @Override public float range(){return SuperphaseOverdriveProjector.this.range+phaseHeat*phaseRangeBoost;}
    }
}
