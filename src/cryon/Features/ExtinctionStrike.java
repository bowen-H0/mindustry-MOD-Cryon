package cryon.Features;

import arc.Events;
import arc.graphics.g2d.Draw;
import arc.math.Interp;
import arc.math.Mathf;
import arc.struct.Seq;
import cryon.Fx.NukeFx;
import cryon.Script.NukeStrikeScript;
import mindustry.entities.Effect;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.Layer;

import static mindustry.Vars.*;

/** One map-wide bomb. Its flight/impact ledger outlives the processor and survives saving. */
public final class ExtinctionStrike{
    private static final String tag = "cryon-cscbcs-extinction-strike";
    private static final float fallTicks = 180f, waveTicks = 300f, blastTicks = 720f;
    private static final NukeStrikeScript visual = new NukeStrikeScript();
    private static boolean installed, impacted;
    private static String cached;
    private static String sounded;
    private static double start;
    private static float x, y, radius;

    private ExtinctionStrike(){}

    public static void install(){
        if(installed) return;
        installed = true;
        NukeFx.load();
        Events.run(Trigger.afterGameUpdate, ExtinctionStrike::update);
        if(!headless) Events.run(Trigger.draw, ExtinctionStrike::draw);
        Events.on(ResetEvent.class, event -> { cached = null; sounded = null; });
        Events.on(WorldLoadEvent.class, event -> { cached = null; sounded = null; });
    }

    private static boolean read(){
        if(state == null || !state.isGame() || state.isEditor()) return false;
        String value = state.rules.tags.get(tag, "");
        if(value.isEmpty()) return false;
        if(!value.equals(cached)){
            String[] fields = value.split("\\|");
            if(fields.length != 5) return false;
            try{
                start = Double.parseDouble(fields[0]); x = Float.parseFloat(fields[1]);
                y = Float.parseFloat(fields[2]); radius = Float.parseFloat(fields[3]);
                impacted = Boolean.parseBoolean(fields[4]);
                if(!Double.isFinite(start) || !Float.isFinite(x) || !Float.isFinite(y)
                        || !Float.isFinite(radius) || radius <= 0f) return false;
                cached = value;
            }catch(NumberFormatException ignored){ return false; }
        }
        return true;
    }

    private static void store(){
        String value = start + "|" + x + "|" + y + "|" + radius + "|" + impacted;
        state.rules.tags.put(tag, value); cached = value;
        if(net.server()) Call.setRules(state.rules);
    }

    public static void launch(){
        if(net.client() || state.rules.tags.containsKey(tag)) return;
        start = state.tick; x = world.unitWidth() / 2f; y = world.unitHeight() / 2f;
        radius = Mathf.len(x, y) * 1.08f;
        impacted = false; store();
    }

    private static void update(){
        if(net.client() || !read() || impacted || state.isPaused() || state.tick - start < fallTicks) return;
        // Commit impact before destroying anything: a reload cannot launch another bomb.
        impacted = true; store();
        Seq<Unit> units = new Seq<>(); Groups.unit.each(units::add);
        Seq<Building> buildings = new Seq<>(); Groups.build.each(buildings::add);
        for(Unit unit : units) if(!unit.dead) unit.kill();
        for(Building building : buildings) if(building.isValid()) building.kill();
    }

    private static void draw(){
        if(!read()) return;
        float age = (float)Math.max(0d, state.tick - start);
        if(age >= fallTicks + blastTicks) return;
        float previous = Draw.z();
        Draw.z(Layer.effect + 1f);
        visual.tx = x; visual.ty = y; visual.blastRadius = radius;
        visual.simpleWarning = false; visual.fallTime = fallTicks;
        if(age < fallTicks){
            visual.fallTimer = age;
            NukeFx.drawMissile(visual, 3f, Mathf.clamp(world.unitHeight() * 0.65f, 600f, 2400f));
        }else if(impacted){
            if(!cached.equals(sounded)){
                sounded = cached;
                Effect.shake(35f, 150f, x, y);
                Sounds.explosionReactor.play(1f, 0.5f, 0f);
            }
            visual.blastTimer = age - fallTicks; visual.waveTime = waveTicks; visual.blastTotal = blastTicks;
            visual.waveR = radius * Interp.pow2Out.apply(Mathf.clamp(visual.blastTimer / waveTicks));
            NukeFx.drawBlast(visual);
        }
        Draw.reset(); Draw.z(previous);
    }
}
