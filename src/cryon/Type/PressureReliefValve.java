package cryon.Type;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Strings;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Liquids;
import mindustry.entities.Effect;
import mindustry.gen.Building;
import mindustry.gen.Call;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;

/** Side-mounted relief valve; vents nearby heat pipes without becoming a liquid input. */
public class PressureReliefValve extends Block{
    /** Visible directional leak: a short jet followed by expanding mist/droplets. */
    public static final Effect dischargeEffect = new Effect(28f, e -> {
        Draw.z(Layer.effect);
        Draw.color(e.color, Color.white, 0.45f);
        Draw.alpha(e.fout() * 0.85f);
        Lines.stroke(1.3f * e.fout());
        Lines.lineAngle(e.x, e.y, e.rotation, 4f + 13f * e.fin());
        Angles.randLenVectors(e.id, 7, 2f + 20f * e.finpow(), e.rotation, 22f, (dx, dy) -> {
            Fill.circle(e.x + dx, e.y + dy, (0.8f + 1.8f * e.fin()) * e.fout());
        });
        Draw.reset();
    });
    public float openingPressure = 1.2f, closingPressure = 1f;
    /** Maximum discharge per tick, per adjacent pipe. */
    public float ventRate = 4f;

    public PressureReliefValve(String name){
        super(name);
        update = solid = true;
        canOverdrive = false;
        health = 320;
        group = BlockGroup.liquids;
        buildType = PressureReliefValveBuild::new;
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("pressure", (PressureReliefValveBuild b) -> new Bar(
            () -> Core.bundle.format("bar.cryon-relief-pressure", Strings.fixed(b.highestPressure(), 2)),
            () -> Pal.lightOrange,
            () -> Mathf.clamp(b.highestPressure() / 2f)));
    }

    public class PressureReliefValveBuild extends Building{
        public boolean venting;
        private float effectCooldown;
        private float discharged, largestDischarge;
        private Liquid dischargedLiquid;

        public float highestPressure(){
            float highest = 0f;
            for(Building other : proximity){
                if(other.team == team && other instanceof RBMKFluid.HeatPipe.HeatPipeBuild pipe){
                    highest = Math.max(highest, pipe.pressure());
                }
            }
            return highest;
        }

        private float release(RBMKFluid.HeatPipe.HeatPipeBuild pipe, Liquid liquid, float remaining){
            float amount = Math.min(remaining, pipe.liquids.get(liquid));
            pipe.liquids.remove(liquid, amount);
            discharged += amount;
            if(amount > largestDischarge){
                largestDischarge = amount;
                dischargedLiquid = liquid;
            }
            return remaining - amount;
        }

        private void prepareRelief(RBMKFluid.HeatPipe.HeatPipeBuild pipe){
            if(pipe.reliefSampleTime == Time.time) return;
            pipe.reliefSampleTime = Time.time;
            float pressure = pipe.pressure();
            pipe.reliefOpen = pressure >= openingPressure
                    || (pipe.reliefOpen && pressure > closingPressure);
            int valves = 0;
            for(Building adjacent : pipe.proximity){
                if(adjacent.team == team && adjacent.enabled && adjacent instanceof PressureReliefValveBuild){
                    valves++;
                }
            }
            float excess = Math.max(0f, pipe.total() - pipe.block.liquidCapacity * closingPressure);
            pipe.reliefQuota = pipe.reliefOpen && valves > 0 ? excess / valves : 0f;
        }

        @Override
        public void updateTile(){
            // The server sends effects to clients; visuals must not depend on clients
            // catching a brief pressure spike before the server has already vented it.
            if(Vars.net.client()) return;
            effectCooldown = Math.max(0f, effectCooldown - Time.delta);
            if(!enabled){
                venting = false;
                return;
            }

            discharged = largestDischarge = 0f;
            dischargedLiquid = null;
            {
                for(Building other : proximity){
                    if(other.team != team || !(other instanceof RBMKFluid.HeatPipe.HeatPipeBuild pipe)) continue;
                    // Snapshot pressure before any valve drains this pipe. Reserve
                    // equal shares so the first update cannot consume its neighbors' discharge.
                    prepareRelief(pipe);
                    float excess = pipe.total() - pipe.block.liquidCapacity * closingPressure;
                    if(excess <= 0f) continue;
                    float remaining = Math.min(Math.min(excess, pipe.reliefQuota), ventRate * delta());
                    // Steam first, then water and any other fluid occupying the pipe.
                    remaining = release(pipe, RBMKFluid.hotSteam, remaining);
                    remaining = release(pipe, RBMKFluid.coldSteam, remaining);
                    remaining = release(pipe, Liquids.water, remaining);
                    if(remaining > 0f){
                        for(Liquid liquid : Vars.content.liquids()){
                            if(remaining <= 0f) break;
                            remaining = release(pipe, liquid, remaining);
                        }
                    }
                    pipe.noSleep();
                }
            }
            venting = discharged > 0.001f;
            if(discharged > 0.001f && dischargedLiquid != null && effectCooldown <= 0f){
                // Emit immediately even for a single short opening. More discharge
                // produces a denser stream, without creating gameplay puddles.
                effectCooldown = Mathf.clamp(12f / discharged, 2f, 6f);
                dischargeEffect.at(x, y + 3f, 90f, dischargedLiquid.color);
                Call.effect(dischargeEffect, x, y + 3f, 90f, dischargedLiquid.color);
            }
        }

        @Override
        public void draw(){
            super.draw();
            if(venting){
                Draw.color(Pal.lightOrange);
                Fill.circle(x, y, 1f + Mathf.absin(4f, 0.3f));
                Draw.reset();
            }
        }
    }
}
