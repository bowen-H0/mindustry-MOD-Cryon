package cryon.Type;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.Angles;
import arc.math.geom.Geometry;
import arc.math.geom.Rect;
import arc.math.geom.Vec2;
import arc.math.geom.Point2;
import arc.struct.IntSeq;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Effect;
import mindustry.gen.Sounds;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.Item;
import mindustry.world.blocks.payloads.*;
import mindustry.world.meta.*;
import cryon.Features.MapAlliances;

/** Linked energy bridges carry the actual payload; the owning node keeps it until accepted. */
public class PayloadNode extends PayloadBlock {
    public float range = 240f, bridgeSpeed = 4f, payloadLimit = 32f;
    public float chargeTime = 40f, impactDamage = 75f;
    public int maxLinks = 4;
    private static final Color beamColor = Pal.accent;
    private TextureRegion arrow;
    public final Effect impactEffect = new Effect(30f, e -> {
        Draw.color(Color.white, Pal.accent, e.fin());
        Lines.stroke(3f * e.fout());
        Lines.circle(e.x, e.y, 3f + e.finpow() * (e.rotation + 12f));
        for(int i = 0; i < 8; i++){
            float angle = i * 45f;
            Lines.lineAngle(e.x + Angles.trnsx(angle, e.finpow() * e.rotation),
                e.y + Angles.trnsy(angle, e.finpow() * e.rotation), angle, 8f * e.fout());
        }
        Lines.stroke(1f); Draw.reset();
    });

    public PayloadNode(String name){
        super(name);
        size = 3;
        health = 520;
        solid = true;
        acceptsPayload = outputsPayload = true;
        configurable = saveConfig = copyConfig = clearOnDoubleTap = true;
        hasItems = hasLiquids = false;
        consumePower(2f);
        buildType = PayloadNodeBuild::new;
        config(Integer.class, (PayloadNodeBuild build, Integer pos) -> build.toggleLink(pos));
        config(Point2[].class, (PayloadNodeBuild build, Point2[] offsets) -> {
            build.links.clear();
            build.outputLocks.clear();
            for(Point2 offset : offsets){
                if(build.links.size >= maxLinks) break;
                int pos = Point2.pack(build.tileX() + offset.x, build.tileY() + offset.y);
                if(pos != build.pos() && Mathf.dst(offset.x, offset.y) * Vars.tilesize <= range)
                    build.links.addUnique(pos);
            }
        });
        configClear((PayloadNodeBuild build) -> { build.links.clear(); build.outputLocks.clear(); });
    }

    @Override public void init(){
        super.init();
        updateClipRadius(range + size * Vars.tilesize);
    }
    @Override public void load(){
        super.load();
        arrow = arc.Core.atlas.find("bridge-arrow");
    }
    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.linkRange, range / Vars.tilesize, StatUnit.blocks);
        stats.add(Stat.payloadCapacity, payloadLimit / Vars.tilesize, StatUnit.blocks);
    }
    @Override public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        Drawf.dashCircle(x * Vars.tilesize + offset, y * Vars.tilesize + offset, range, Pal.placing);
    }

    public class PayloadNodeBuild extends PayloadBlockBuild<Payload> {
        public final IntSeq links = new IntSeq();
        public final IntSeq outputLocks = new IntSeq();
        public int flightTo = -1, lastSource = -1, outputIndex;
        public float flightProgress, startX, startY, endX, endY;
        public float chargeProgress, recoil;
        private Healthc collisionTarget;
        private float hitFraction;
        private final Rect collisionRect = new Rect();

        public boolean validLink(Building other){
            return other != null && other != this && other.isValid() && !other.isPayload()
                && other.team == team && dst2(other) <= range * range
                && (other.block.outputsPayload || other.block.acceptsPayload);
        }
        public void toggleLink(int pos){
            if(links.contains(pos)){ links.removeValue(pos); outputLocks.removeValue(pos); return; }
            if(links.size < maxLinks && validLink(Vars.world.build(pos))) links.add(pos);
        }
        @Override public boolean acceptItem(Building source, Item item){ return false; }
        @Override public int acceptStack(Item item, int amount, Teamc source){ return 0; }
        @Override public boolean acceptPayload(Building source, Payload cargo){
            return enabled && payload == null && cargo != null && cargo.size() <= payloadLimit + 0.001f
                && source != null && source.team == team;
        }
        @Override public void handlePayload(Building source, Payload cargo){
            super.handlePayload(source, cargo);
            lastSource = source.pos();
            if(source instanceof PayloadNodeBuild) payVector.setZero();
            updatePayload();
        }
        @Override public Payload getPayload(){ return flightTo == -1 && hasArrived() ? payload : null; }
        @Override public Payload takePayload(){
            if(getPayload() == null) return null;
            lastSource = -1;
            return super.takePayload();
        }

        private void beginFlight(int destination, float sx, float sy, float ex, float ey){
            flightTo = destination;
            flightProgress = 0f;
            chargeProgress = 0f;
            startX = sx; startY = sy; endX = ex; endY = ey;
            payVector.setZero();
            updatePayload();
        }
        private void endFlight(){
            flightTo = -1;
            flightProgress = 0f;
            chargeProgress = 0f;
            payVector.setZero();
            updatePayload();
        }

        @Override public void updateTile(){
            super.updateTile();
            recoil = Mathf.approachDelta(recoil, 0f, 0.06f);
            if(!enabled || efficiency <= 0f) return;
            if(flightTo != -1){
                if(payload == null){ endFlight(); return; }
                Building target = Vars.world.build(flightTo);
                if(flightTo != pos() && (!links.contains(flightTo) || !validLink(target))){
                    endFlight(); // Link removed or captured: keep the cargo in its owning node.
                    return;
                }
                if(chargeProgress < 1f){
                    chargeProgress = Math.min(1f, chargeProgress + edelta() / chargeTime);
                    if(chargeProgress >= 1f && !Vars.net.client()){
                        float angle = Angles.angle(endX - startX, endY - startY);
                        recoil = 1f;
                        Call.effect(Fx.shootBig2, startX, startY, angle, beamColor);
                        Call.effect(Fx.shootPayloadDriver, startX, startY, angle, beamColor);
                        Call.soundAt(Sounds.massdriver, startX, startY, 1f, 0.7f);
                        Effect.shake(3f, 3f, startX, startY);
                    }
                    return;
                }
                float oldX = Mathf.lerp(startX, endX, flightProgress), oldY = Mathf.lerp(startY, endY, flightProgress);
                flightProgress = Math.min(1f, flightProgress + bridgeSpeed * edelta()
                    / Math.max(1f, Mathf.dst(startX, startY, endX, endY)));
                updatePayload();
                if(!Vars.net.client() && strike(oldX, oldY, payload.x(), payload.y())) return;
                if(Vars.net.client() || flightProgress < 1f) return;
                if(flightTo == pos()){
                    receiveFlight();
                    endFlight();
                }else if(target.acceptPayload(this, payload)){
                    receiveFlight();
                    target.handlePayload(this, payload);
                    if(!(target instanceof PayloadNodeBuild)) outputLocks.addUnique(target.pos());
                    payload = null;
                    lastSource = -1;
                    endFlight();
                }
                return;
            }
            if(payload != null && !moveInPayload()) return;
            if(Vars.net.client()) return;
            // Native conveyors and bays can be both inputs and outputs. Do not
            // pull a delivery straight back; wait until its recipient has used it.
            for(int i = outputLocks.size - 1; i >= 0; i--){
                Building target = Vars.world.build(outputLocks.get(i));
                if(!validLink(target) || target.getPayload() == null) outputLocks.removeIndex(i);
            }
            if(payload == null){
                // Only pull from output buildings; consuming factories must keep their inputs.
                for(int i = 0; i < links.size; i++){
                    Building source = Vars.world.build(links.get(i));
                    if(!validLink(source) || outputLocks.contains(source.pos()) || source instanceof PayloadNodeBuild
                        || !source.block.outputsPayload || !source.enabled) continue;
                    Payload offered = source.getPayload();
                    if(!acceptPayload(source, offered)) continue;
                    Payload taken = source.takePayload();
                    if(taken == null) continue;
                    payload = taken;
                    payRotation = taken.rotation();
                    lastSource = source.pos();
                    beginFlight(pos(), source.x, source.y, x, y);
                    return;
                }
            }else{
                for(int i = 0; i < links.size; i++){
                    int index = (outputIndex + i) % links.size, position = links.get(index);
                    if(position == lastSource) continue;
                    Building target = Vars.world.build(position);
                    if(!validLink(target) || !target.acceptPayload(this, payload)) continue;
                    outputIndex = (index + 1) % links.size;
                    beginFlight(position, x, y, target.x, target.y);
                    return;
                }
            }
        }

        private void receiveFlight(){
            float angle = Angles.angle(endX - startX, endY - startY);
            Call.effect(Fx.payloadReceive, endX, endY, angle, beamColor);
            Call.soundAt(Sounds.massdriverReceive, endX, endY, 1f, 0.7f);
            Effect.shake(2f, 2f, endX, endY);
        }

        /** Earliest segment/circle contact, including an initial overlap. */
        private float circleHit(float ax, float ay, float bx, float by, float cx, float cy, float radius){
            float dx = bx - ax, dy = by - ay, ox = ax - cx, oy = ay - cy;
            float c = ox * ox + oy * oy - radius * radius;
            if(c <= 0f) return 0f;
            float a = dx * dx + dy * dy;
            if(a < 0.000001f) return -1f;
            float b = ox * dx + oy * dy, discriminant = b * b - a * c;
            if(discriminant < 0f) return -1f;
            float t = (-b - Mathf.sqrt(discriminant)) / a;
            return t >= 0f && t <= 1f ? t : -1f;
        }

        private boolean strike(float ax, float ay, float bx, float by){
            // A waiting payload is not a continuous damage field.
            if(Mathf.dst2(ax, ay, bx, by) < 0.000001f) return false;
            float radius = payload.size() / 2f;
            collisionTarget = null; hitFraction = Float.POSITIVE_INFINITY;
            float minX = Math.min(ax, bx) - radius, minY = Math.min(ay, by) - radius;
            float maxX = Math.max(ax, bx) + radius, maxY = Math.max(ay, by) + radius;
            Groups.unit.intersect(minX, minY, maxX - minX, maxY - minY, enemy -> {
                if(enemy.dead || !enemy.hittable() || MapAlliances.allied(team, enemy.team)) return;
                float t = circleHit(ax, ay, bx, by, enemy.x, enemy.y, radius + enemy.hitSize / 2f);
                if(t >= 0f && t < hitFraction){ hitFraction = t; collisionTarget = enemy; }
            });
            for(int tx = Math.max(0, Mathf.floor(minX / Vars.tilesize)); tx <= Math.min(Vars.world.width() - 1, Mathf.ceil(maxX / Vars.tilesize)); tx++){
                for(int ty = Math.max(0, Mathf.floor(minY / Vars.tilesize)); ty <= Math.min(Vars.world.height() - 1, Mathf.ceil(maxY / Vars.tilesize)); ty++){
                    Building enemy = Vars.world.build(tx, ty);
                    if(enemy == null || enemy.dead || MapAlliances.allied(team, enemy.team)) continue;
                    float half = enemy.block.size * Vars.tilesize / 2f + radius;
                    collisionRect.setCentered(enemy.x, enemy.y, half * 2f, half * 2f);
                    float t;
                    if(collisionRect.contains(ax, ay)) t = 0f;
                    else{
                        Vec2 hit = Geometry.raycastRect(ax, ay, bx, by, collisionRect);
                        if(hit == null) continue;
                        t = Mathf.dst(ax, ay, hit.x, hit.y) / Mathf.dst(ax, ay, bx, by);
                    }
                    if(t >= 0f && t <= 1f && t < hitFraction){ hitFraction = t; collisionTarget = enemy; }
                }
            }
            if(collisionTarget == null) return false;
            float hx = Mathf.lerp(ax, bx, hitFraction), hy = Mathf.lerp(ay, by, hitFraction);
            float size = payload.size(), damage = impactDamage * Mathf.sqr(size / Vars.tilesize);
            Payload lost = payload;
            payload = null; // Clear ownership before native destruction callbacks or explosions run.
            lastSource = -1;
            endFlight();
            lost.set(hx, hy, lost.rotation());
            if(collisionTarget instanceof Building) ((Building)collisionTarget).damage(team, damage);
            else collisionTarget.damage(damage);
            Call.effect(Fx.hitBulletBig, hx, hy, 0f, beamColor);
            Call.effect(impactEffect, hx, hy, size, beamColor);
            Call.soundAt(Sounds.massdriverReceive, hx, hy, 0.8f, 1f);
            Effect.shake(4f, 5f, hx, hy);
            lost.destroyed();
            return true;
        }

        @Override public void updatePayload(){
            if(payload == null) return;
            if(flightTo != -1){
                payload.set(Mathf.lerp(startX, endX, flightProgress), Mathf.lerp(startY, endY, flightProgress), payRotation);
            }else super.updatePayload();
        }

        private void bridge(float sx, float sy, float ex, float ey, boolean active){
            // Plain geometry preserves the driver's exact gold, without a green beam texture tint.
            Draw.color(beamColor, active ? 0.75f : 0.22f);
            Lines.stroke(active ? 5f + recoil * 4f : 1.3f);
            Lines.line(sx, sy, ex, ey);
            if(active){
                Draw.color(Color.white, 0.7f);
                Lines.stroke(1f);
                Lines.line(sx, sy, ex, ey);
                float angle = Angles.angle(ex - sx, ey - sy);
                Draw.color(beamColor);
                for(int i = 0; i < 4; i++){
                    float t = (Time.time / 65f + i / 4f) % 1f;
                    if(arrow != null && arrow.found()) Draw.rect(arrow, Mathf.lerp(sx, ex, t), Mathf.lerp(sy, ey, t), angle);
                }
            }
            Lines.stroke(1f); Draw.reset();
        }
        private void drawFlight(){
            if(payload == null || flightTo == -1) return;
            float angle = Angles.angle(endX - startX, endY - startY);
            Draw.z(Layer.effect);
            Draw.color(beamColor);
            if(chargeProgress < 1f){
                float c = chargeProgress, width = payload.size() / 2f + 16f * (1f - c);
                float px = Angles.trnsx(angle + 90f, width), py = Angles.trnsy(angle + 90f, width);
                Lines.stroke(0.5f + c * 1.8f);
                Lines.line(startX + px, startY + py, endX - px, endY - py);
                Lines.line(startX - px, startY - py, endX + px, endY + py);
                Lines.circle(startX, startY, width);
                Lines.poly(startX, startY, 4, width + 4f, Time.time * 2f);
                Drawf.light(startX, startY, width * 4f, beamColor, c * 0.7f);
            }else if(flightProgress < 1f){
                Drawf.tri(payload.x(), payload.y(), payload.size() * 0.75f, payload.size() + 22f, angle + 180f);
                Draw.color(Color.white);
                Lines.stroke(2f);
                Lines.lineAngle(payload.x(), payload.y(), angle + 180f, payload.size() + 10f);
                Drawf.light(payload.x(), payload.y(), payload.size() * 4f, beamColor, 0.65f);
            }
            Lines.stroke(1f); Draw.reset();
        }
        @Override public void drawPayload(){
            if(payload == null) return;
            updatePayload();
            Draw.z(flightTo == -1 ? Layer.blockOver : Layer.flyingUnitLow - 1f);
            payload.draw();
        }
        @Override public void draw(){
            float z = Draw.z();
            Draw.rect(block.region, x, y);
            Draw.z(Layer.power);
            for(int i = 0; i < links.size; i++){
                Building target = Vars.world.build(links.get(i));
                if(validLink(target)) bridge(x, y, target.x, target.y, false);
            }
            if(payload != null && flightTo != -1) bridge(startX, startY, endX, endY, enabled && efficiency > 0f);
            drawFlight();
            drawPayload();
            Draw.z(z);
        }
        @Override public void onRemoved(){
            endFlight();
            super.onRemoved();
        }

        @Override public boolean onConfigureBuildTapped(Building other){
            if(other == this){ configure(null); return false; }
            if(validLink(other)){ configure(other.pos()); return false; }
            return true;
        }
        @Override public Point2[] config(){
            Point2[] result = new Point2[links.size];
            for(int i = 0; i < links.size; i++) result[i] = new Point2(Point2.x(links.get(i)) - tileX(), Point2.y(links.get(i)) - tileY());
            return result;
        }
        @Override public void drawSelect(){ Drawf.dashCircle(x, y, range, beamColor); }
        @Override public void drawConfigure(){
            drawSelect();
            Drawf.square(x, y, size * Vars.tilesize / 2f + 1f, Pal.accent);
            for(int i = 0; i < links.size; i++){
                Building target = Vars.world.build(links.get(i));
                if(validLink(target)){
                    Drawf.square(target.x, target.y, target.block.size * Vars.tilesize / 2f + 1f, beamColor);
                    Drawf.dashLine(beamColor, x, y, target.x, target.y);
                }
            }
        }
        @Override public byte version(){ return 1; }
        @Override public void write(Writes write){
            super.write(write);
            write.i(links.size);
            for(int i = 0; i < links.size; i++) write.i(links.get(i));
            write.i(outputLocks.size);
            for(int i = 0; i < outputLocks.size; i++) write.i(outputLocks.get(i));
            write.i(flightTo); write.i(lastSource); write.i(outputIndex);
            write.f(flightProgress); write.f(startX); write.f(startY); write.f(endX); write.f(endY);
            write.f(chargeProgress); write.f(recoil);
        }
        @Override public void read(Reads read, byte revision){
            super.read(read, revision);
            links.clear();
            int count = read.i();
            for(int i = 0; i < count; i++){
                int link = read.i();
                if(links.size < maxLinks) links.addUnique(link);
            }
            outputLocks.clear();
            count = read.i();
            for(int i = 0; i < count; i++){
                int lock = read.i();
                if(outputLocks.size < maxLinks) outputLocks.addUnique(lock);
            }
            flightTo = read.i(); lastSource = read.i(); outputIndex = read.i();
            flightProgress = read.f(); startX = read.f(); startY = read.f(); endX = read.f(); endY = read.f();
            chargeProgress = revision >= 1 ? read.f() : flightTo == -1 ? 0f : 1f;
            recoil = revision >= 1 ? read.f() : 0f;
        }
    }
}
