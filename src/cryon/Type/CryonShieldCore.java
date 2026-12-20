package cryon.Type;

import arc.Core;
import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Strings;
import arc.util.io.Reads;
import arc.util.io.Writes;
import cryon.Features.MapAlliances;
import mindustry.entities.bullet.*;
import mindustry.game.EventType.Trigger;
import mindustry.gen.*;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.ui.Bar;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatCat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.*;

/** A core's one-use, time-limited field. The world ledger survives upgrades and rebuilding. */
public class CryonShieldCore extends CoreBlock{
    public static final Stat shieldStat = new Stat("cryon-core-shield-duration", StatCat.function);
    public float shieldRadius = 360f, shieldDuration = 18000f;
    private static final String ledgerPrefix = "cryon.core-shield.deadline.";
    private static boolean installed;

    public CryonShieldCore(String name){
        super(name);
        update = true;
        buildType = CryonShieldCoreBuild::new;
        if(!installed){
            installed = true;
            Events.run(Trigger.afterGameUpdate, CryonShieldCore::blockUnits);
        }
    }

    @Override public void init(){
        super.init();
        clipSize = Math.max(clipSize, shieldRadius * 2f + 16f);
    }

    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.range, shieldRadius / tilesize, StatUnit.blocks);
        stats.add(shieldStat, table -> table.add(Core.bundle.format("stat.cryon-core-shield", shieldDuration / 60f)));
    }

    @Override public void setBars(){
        super.setBars();
        addBar("one-use-shield", (CryonShieldCoreBuild b) -> new Bar(
                () -> b.remaining() <= 0f ? Core.bundle.get("bar.cryon-core-shield-spent")
                        : Core.bundle.format("bar.cryon-core-shield", Strings.fixed(b.remaining() / 60f, 1)),
                () -> b.team.color, () -> Mathf.clamp(b.remaining() / shieldDuration)));
    }

    /** Circular swept intersection also catches projectiles that cross the entire field in one tick. */
    private static float crossing(float ax, float ay, float bx, float by, float x, float y, float radius){
        float ox = ax - x, oy = ay - y, vx = bx - ax, vy = by - ay;
        float c = ox * ox + oy * oy - radius * radius;
        if(c <= 0f) return 0f;
        float a = vx * vx + vy * vy, b = ox * vx + oy * vy;
        float discriminant = b * b - a * c;
        if(a < 0.00001f || discriminant < 0f) return -1f;
        float t = (-b - Mathf.sqrt(discriminant)) / a;
        return t >= 0f && t <= 1f ? t : -1f;
    }

    private static float fieldHit(Bullet bullet, float ex, float ey){
        float missionHit = cryon.Features.OrbitalReinforcementShield.fieldHit(bullet, ex, ey);
        float best = missionHit < 0f ? 2f : missionHit;
        for(var data : state.teams.getActive()){
            if(MapAlliances.allied(data.team, bullet.team)) continue;
            for(CoreBuild core : data.cores){
                if(!(core instanceof CryonShieldCoreBuild shield) || !shield.shieldActive()) continue;
                float hit = crossing(bullet.x, bullet.y, ex, ey, shield.x, shield.y,
                        ((CryonShieldCore)shield.block).shieldRadius);
                if(hit >= 0f) best = Math.min(best, hit);
            }
        }
        return best <= 1f ? best : -1f;
    }

    private static float beamLength(BulletType type){
        if(type instanceof LaserBulletType laser) return laser.length;
        if(type instanceof ContinuousBulletType laser) return laser.length;
        if(type instanceof RailBulletType rail) return rail.length;
        if(type instanceof ShrapnelBulletType shrapnel) return shrapnel.length;
        return -1f;
    }

    private static void beamLength(BulletType type, float length){
        if(type instanceof LaserBulletType laser) laser.length = length;
        else if(type instanceof ContinuousBulletType laser) laser.length = length;
        else if(type instanceof RailBulletType rail) rail.length = length;
        else if(type instanceof ShrapnelBulletType shrapnel) shrapnel.length = length;
    }

    public static boolean intercept(Bullet bullet){
        if(net.client() || bullet.absorbed || beamLength(bullet.type) >= 0f) return false;
        float hit = fieldHit(bullet, bullet.x + bullet.vel.x * arc.util.Time.delta,
                bullet.y + bullet.vel.y * arc.util.Time.delta);
        if(hit < 0f) return false;
        bullet.absorb();
        return true;
    }

    public static float clipBeam(Bullet bullet){
        float length = beamLength(bullet.type);
        if(length < 0f) return -1f;
        float hit = fieldHit(bullet, bullet.x + Mathf.cosDeg(bullet.rotation()) * length,
                bullet.y + Mathf.sinDeg(bullet.rotation()) * length);
        if(hit < 0f) return -1f;
        beamLength(bullet.type, Math.max(0f, length * hit - 6f));
        return length;
    }

    public static void restoreBeam(Bullet bullet, float length){
        if(length >= 0f) beamLength(bullet.type, length);
    }

    /** Enforce after movement, including fast units crossing the entire field in one frame. */
    public static void blockUnits(){
        if(net.client() || state == null || !state.isGame()) return;
        for(var data : state.teams.getActive()){
            for(CoreBuild core : data.cores){
                if(!(core instanceof CryonShieldCoreBuild shield) || !shield.shieldActive()) continue;
                float radius = ((CryonShieldCore)shield.block).shieldRadius;
                Groups.unit.each(unit -> {
                    if(unit.dead || MapAlliances.allied(shield.team, unit.team)) return;
                    float boundary = radius + unit.hitSize / 2f;
                    float hit = crossing(unit.lastX, unit.lastY, unit.x, unit.y,
                            shield.x, shield.y, boundary);
                    if(hit < 0f && !unit.within(shield, boundary)) return;
                    // Keep an entering unit on its entry side; eject existing occupants radially.
                    float px = unit.x, py = unit.y;
                    if(hit >= 0f && Mathf.dst(unit.lastX, unit.lastY, shield.x, shield.y) >= boundary){
                        px = Mathf.lerp(unit.lastX, unit.x, hit);
                        py = Mathf.lerp(unit.lastY, unit.y, hit);
                    }
                    float nx = px - shield.x, ny = py - shield.y;
                    float distance = Mathf.len(nx, ny);
                    if(distance < 0.001f){
                        nx = Mathf.cosDeg(unit.id * 137.5f);
                        ny = Mathf.sinDeg(unit.id * 137.5f);
                    }else{
                        nx /= distance;
                        ny /= distance;
                    }
                    unit.set(shield.x + nx * (boundary + 0.1f), shield.y + ny * (boundary + 0.1f));
                    float inward = unit.vel.x * nx + unit.vel.y * ny;
                    if(inward < 0f) unit.vel.sub(nx * inward, ny * inward);
                });
            }
        }
    }

    public class CryonShieldCoreBuild extends CoreBuild{
        private double shieldDeadline = Double.NaN;
        private String ledgerKey(){ return ledgerPrefix + pos(); }

        private void startShield(){
            if(state == null || state.rules == null || state.isEditor() || net.client()) return;
            if(!Double.isNaN(shieldDeadline)) return;
            String key = ledgerKey();
            String saved = state.rules.tags.get(key);
            try{ shieldDeadline = saved == null ? state.tick + shieldDuration : Double.parseDouble(saved); }
            catch(NumberFormatException ignored){ shieldDeadline = 0d; }
            state.rules.tags.put(key, Double.toString(shieldDeadline));
        }

        public float remaining(){
            if(state == null || state.rules == null) return 0f;
            if(Double.isNaN(shieldDeadline)) return 0f;
            return (float)Math.max(0d, shieldDeadline - state.tick);
        }

        public boolean shieldActive(){ return !dead && isValid() && remaining() > 0f; }

        @Override public void updateTile(){
            super.updateTile();
            startShield();
            if(!shieldActive() || net.client()) return;
            // Also collect stationary shots and custom bullets outside the normal bullet hook.
            Groups.bullet.intersect(x - shieldRadius, y - shieldRadius, shieldRadius * 2f, shieldRadius * 2f,
                    bullet -> {
                        if(!bullet.absorbed && !MapAlliances.allied(team, bullet.team)
                                && beamLength(bullet.type) < 0f && within(bullet, shieldRadius)) bullet.absorb();
                    });
        }

        @Override public void damage(float amount){
            startShield();
            if(!shieldActive()) super.damage(amount);
        }

        @Override public void damage(mindustry.game.Team source, float amount){
            startShield();
            if(!shieldActive()) super.damage(source, amount);
        }

        @Override public float handleDamage(float amount){
            return shieldActive() ? 0f : super.handleDamage(amount);
        }

        @Override public void draw(){
            super.draw();
            if(!shieldActive()) return;
            Draw.z(Layer.shields);
            Draw.color(team.color, 0.06f);
            Fill.circle(x, y, shieldRadius);
            Draw.color(team.color, 0.65f);
            Lines.stroke(1.5f);
            Lines.circle(x, y, shieldRadius);
            Draw.reset();
        }

        @Override public void drawSelect(){
            super.drawSelect();
            if(shieldActive()) Drawf.dashCircle(x, y, shieldRadius, team.color);
        }

        @Override public byte version(){ return 2; }

        @Override public void write(Writes out){
            super.write(out);
            out.d(shieldDeadline);
        }

        @Override public void read(Reads in, byte revision){
            super.read(in, revision);
            shieldDeadline = revision >= 2 ? in.d() : Double.NaN;
        }
    }
}
