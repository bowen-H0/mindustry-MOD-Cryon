package cryon.Script;

import arc.Core;
import arc.Events;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import cryon.Features.MapAlliances;
import cryon.Story.DesolateFleetCutscene;
import cryon.Story.DesolateBattlefield;
import cryon.UI.RadioDialogue;
import cryon.Type.JavaProcessor.JavaProcessorBuild;
import mindustry.content.StatusEffects;
import mindustry.game.EventType.*;
import mindustry.game.SpawnGroup;
import mindustry.gen.*;
import mindustry.type.UnitType;
import mindustry.world.Tile;

import static mindustry.Vars.*;

/** Final-sector director. Keeps the old nuclear save layout for compatibility only. */
public final class DesolatePlainScript extends NuclearCleansingScript{
    public static final String id = "desolate_plain", mapTag = "cryon-desolate-director";
    private static final String finalWaveTag = "cryon-desolate-final-wave";
    private static final String rosterTag = "cryon-desolate-fleet-roster-2";
    private static final String packet = "cryon-desolate-fleet";
    public static final int waiting = 0, intro = 1, battle = 2, complete = 3;
    public static final float fleetArrival = 15f;
    public static final float returnStart = 300f, introDuration = 360f;
    public static final double fleetFlag = 840100d;
    public static final int escortsPerType = 4, fleetSize = 1 + 5 * escortsPerType;
    private static final String[] escorts = {"hydra", "eternal", "syrinx", "lagrange", "veritas"};
    private static DesolatePlainScript active;
    private static boolean installed;
    public int phase, spawnedMask;
    public float elapsed, centerX, centerY, heading;
    public boolean cleansingStarted;
    public DesolateBattlefield battlefield;

    public static void install(){
        if(installed) return;
        installed = true;
        DesolateFleetCutscene.install();
        Events.on(ResetEvent.class, event -> active = null);
        Events.run(Trigger.afterGameUpdate, () -> {
            DesolatePlainScript script = current();
            if(script != null && script.phase == intro) script.poseFleet();
        });
        Events.on(ClientLoadEvent.class, event -> {
            if(headless) return;
            netClient.addPacketHandler(packet, data -> {
                String[] args = data.split("\\|");
                if(args.length != 6) return;
                try{
                    Building b = world.build(Integer.parseInt(args[0]));
                    if(!(b instanceof JavaProcessorBuild)) return;
                    MapScript script = ((JavaProcessorBuild)b).script;
                    if(!(script instanceof DesolatePlainScript)) return;
                    DesolatePlainScript director = (DesolatePlainScript)script;
                    director.phase = Integer.parseInt(args[1]);
                    director.elapsed = Float.parseFloat(args[2]);
                    director.centerX = Float.parseFloat(args[3]);
                    director.centerY = Float.parseFloat(args[4]);
                    director.heading = Float.parseFloat(args[5]);
                }catch(NumberFormatException ignored){}
            });
        });
    }

    @Override protected void init(){
        active = this;
        stopNuclearStrikes();
        prepareRules();
        battlefield = new DesolateBattlefield(this);
    }

    public static DesolatePlainScript current(){
        return active != null && active.build != null && active.build.isAdded()
            && active.build.script == active ? active : null;
    }

    public void prepareRules(){
        configureRules(phase);
    }

    private static void configureRules(int phase){
        if(net.client()) return;
        if(!state.rules.tags.containsKey(finalWaveTag)){
            state.rules.tags.put(finalWaveTag, Integer.toString(state.rules.winWave > 0 ? state.rules.winWave : 100));
        }
        state.rules.tags.put(mapTag, "true");
        // Enemy builders must also work on survival maps with no enemy core.
        state.rules.teams.get(state.rules.waveTeam).infiniteResources = true;
        // Retire the old intrusion gate so its load handler cannot undo this director's gate.
        state.rules.tags.remove("cryon-intrusion-win-wave");
        state.rules.tags.remove("cryon-intrusion-wave-timer");
        state.rules.spawns = state.rules.spawns.copy();
        state.rules.spawns.removeAll(g -> fleetType(g.type));
        for(int i = 0; i < state.rules.spawns.size; i++){
            SpawnGroup group = state.rules.spawns.get(i).copy();
            if(group.items != null && group.items.item == cryon.Content.CryonItems.nuclearExplosive) group.items = null;
            group.end = Math.min(group.end, finalWave() - 2);
            state.rules.spawns.set(i, group);
        }
        state.rules.winWave = phase == complete ? finalWave() : 0;
        if(phase != waiting || state.wave >= finalWave()) state.rules.waveTimer = false;
    }

    public static int finalWave(){ return state.rules.tags.getInt(finalWaveTag, 100); }
    private static boolean fleetType(UnitType type){
        return type != null && (type.name.equals("cryon-roche") || type.name.equals("cryon-threshold") || type.name.equals("cryon-eon"));
    }

    private boolean enemiesRemain(){
        return Groups.unit.contains(u -> !u.dead && u.health > 0f && u.isEnemy()
            && !MapAlliances.allied(u.team, state.rules.defaultTeam));
    }

    private void dialogueOnce(String cue, boolean play){
        String tag = "cryon-desolate-radio-" + cue;
        if(state.rules.tags.getBool(tag)) return;
        state.rules.tags.put(tag, "true");
        if(play) RadioDialogue.broadcastKey(mindustry.game.Team.crux, "Crux", "cryon.desolate.radio." + cue);
    }

    private void stopNuclearStrikes(){
        running = false;
        cleansingStarted = false;
        timer = 0f;
        for(NukeStrikeScript strike : strikes){
            strike.phase = NukeStrikeScript.DONE;
            strike.hudEpoch++;
            strike.removed();
        }
        strikes.clear();
    }

    @Override public int launchSalvo(){ return 0; }

    public static UnitType fleetType(int slot){
        return content.unit("cryon-" + (slot == 0 ? "eon" : escorts[(slot - 1) % escorts.length]));
    }

    private void migrateFleet(){
        if(state.rules.tags.getBool(rosterTag)) return;
        state.rules.tags.put(rosterTag, "true");
        if(phase != intro && phase != battle) return;
        // Old saves had four Roches, two Thresholds and two Eons in slots 0..7.
        for(Unit unit : Groups.unit.copy()){
            if(unit.team == state.rules.waveTeam && unit.flag >= fleetFlag && unit.flag < fleetFlag + fleetSize) unit.remove();
        }
        spawnedMask = 0;
        elapsed = 0f;
        phase = intro;
        clampCenter();
        syncIntro();
    }

    @Override public void update(){
        active = this;
        stopNuclearStrikes();
        if(state.isEditor() || state.gameOver) return;
        if(net.client()){
            if(phase == intro && !state.isPaused()) elapsed = Math.min(introDuration, elapsed + delta());
            if(phase == intro) poseFleet();
            return;
        }
        migrateFleet();
        // Tags survive saves without changing the processor's binary save format.
        dialogueOnce("opening", phase == waiting && state.wave <= 2);
        battlefield.update();
        // state.wave == finalWave() means the preceding (normally 99th) wave just began.
        if(phase == waiting && state.wave >= finalWave()) dialogueOnce("fleet", true);
        if(phase == waiting && state.wave >= finalWave()){
            state.rules.waveTimer = false;
            state.wavetime = state.rules.waveSpacing;
            if(!enemiesRemain() && !spawner.isSpawning()) startIntro();
        }
        if(phase == intro){
            elapsed += delta();
            for(int slot = 0; slot < fleetSize; slot++){
                if(elapsed >= fleetArrival && (spawnedMask & (1 << slot)) == 0) spawnSlot(slot);
                Unit unit = fleetUnit(slot);
                if(unit != null){
                    Vec2 pos = entryPosition(slot);
                    unit.set(pos);
                    unit.rotation = heading;
                    unit.vel.setZero();
                    unit.apply(StatusEffects.unmoving, 2f);
                    unit.apply(StatusEffects.disarmed, 2f);
                    unit.apply(StatusEffects.invincible, 2f);
                }
            }
            if(elapsed >= introDuration){
                phase = battle;
                for(int i = 0; i < fleetSize; i++){
                    Unit unit = fleetUnit(i);
                    if(unit == null) continue;
                    unit.unapply(StatusEffects.unmoving);
                    unit.unapply(StatusEffects.disarmed);
                    unit.unapply(StatusEffects.invincible);
                }
                syncIntro();
            }
        }else if(phase == battle && !enemiesRemain() && !spawner.isSpawning()){
            phase = complete;
            running = false;
            state.rules.winWave = finalWave();
            state.wave = Math.max(state.wave, finalWave() + 1);
            if(state.isCampaign()) Call.sectorCapture();
            syncIntro();
        }
    }

    private void startIntro(){
        for(int slot = 0; slot < fleetSize; slot++){
            if(fleetType(slot) == null) throw new IllegalStateException("Missing desolate fleet unit in slot " + slot);
        }
        Tile spawn = spawner.getFirstSpawn();
        centerX = spawn == null ? world.unitWidth() / 2f : spawn.worldx();
        centerY = spawn == null ? world.unitHeight() - 500f : spawn.worldy();
        Building core = state.rules.defaultTeam.core();
        heading = core == null ? 270f : Angles.angle(centerX, centerY, core.x, core.y);
        // Keep the complete formation, including large hulls, inside the map.
        clampCenter();
        phase = intro;
        elapsed = 0f;
        syncIntro();
    }

    private void clampCenter(){
        float marginX = Math.min(960f, world.unitWidth() * 0.45f);
        float marginY = Math.min(960f, world.unitHeight() * 0.45f);
        centerX = Mathf.clamp(centerX, marginX, world.unitWidth() - marginX);
        centerY = Mathf.clamp(centerY, marginY, world.unitHeight() - marginY);
    }

    public Vec2 formation(int slot){
        float scale = Math.min(1f, Math.min(world.unitWidth(), world.unitHeight()) / 2000f);
        float forward = slot == 0 ? 330f : 60f - (slot - 1) / escorts.length * 200f;
        float lateral = slot == 0 ? 0f : ((slot - 1) % escorts.length - 2) * 220f;
        return new Vec2().trns(heading, forward * scale, lateral * scale).add(centerX, centerY);
    }

    public float entryProgress(){
        return Mathf.clamp((elapsed - fleetArrival) / (returnStart - fleetArrival));
    }

    public float entryOffset(){
        float scale = Math.min(1f, Math.min(world.unitWidth(), world.unitHeight()) / 2000f);
        float distance = 480f * scale;
        float dx = -Mathf.cosDeg(heading), dy = -Mathf.sinDeg(heading);
        float margin = Math.min(120f, Math.min(world.unitWidth(), world.unitHeight()) * 0.08f);
        for(int i = 0; i < fleetSize; i++){
            Vec2 position = formation(i);
            if(dx > 0.001f) distance = Math.min(distance, (world.unitWidth() - margin - position.x) / dx);
            if(dx < -0.001f) distance = Math.min(distance, (margin - position.x) / dx);
            if(dy > 0.001f) distance = Math.min(distance, (world.unitHeight() - margin - position.y) / dy);
            if(dy < -0.001f) distance = Math.min(distance, (margin - position.y) / dy);
        }
        float remaining = 1f - entryProgress();
        return Math.max(0f, distance) * remaining * remaining;
    }

    public Vec2 entryPosition(int slot){
        return formation(slot).add(new Vec2().trns(heading + 180f, entryOffset()));
    }

    private void poseFleet(){
        for(int i = 0; i < fleetSize; i++){
            Unit unit = fleetUnit(i);
            if(unit == null) continue;
            unit.set(entryPosition(i));
            unit.rotation = heading;
            unit.vel.setZero();
        }
    }

    public static boolean entering(Unit unit){
        DesolatePlainScript script = current();
        return script != null && script.phase == intro && unit.team == state.rules.waveTeam
            && unit.flag >= fleetFlag && unit.flag < fleetFlag + fleetSize;
    }

    public Unit fleetUnit(int slot){
        return Groups.unit.find(u -> u.team == state.rules.waveTeam && u.flag == fleetFlag + slot && !u.dead);
    }

    private void spawnSlot(int slot){
        if(fleetUnit(slot) == null){
            UnitType type = fleetType(slot);
            Vec2 pos = entryPosition(slot);
            Unit unit = type.create(state.rules.waveTeam);
            unit.set(pos);
            unit.rotation = heading;
            unit.flag = fleetFlag + slot;
            if(slot == 0) unit.apply(StatusEffects.boss, Float.MAX_VALUE);
            unit.apply(StatusEffects.unmoving, 2f);
            unit.apply(StatusEffects.disarmed, 2f);
            unit.apply(StatusEffects.invincible, 2f);
            unit.add();
            cryon.Features.ReinforcementArrival.broadcast(unit);
        }
        spawnedMask |= 1 << slot;
    }

    private void syncIntro(){
        if(net.server()){
            Call.setRules(state.rules);
            Call.clientPacketReliable(packet, build.pos() + "|" + phase + "|" + elapsed + "|" + centerX + "|" + centerY + "|" + heading);
        }
    }

    @Override public void configure(String data){} // The sector has no player-configurable nuclear schedule.
    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("cryon.desolate.processor-help")).wrap().width(300f);
    }
    @Override public void removed(){
        super.removed();
        if(active == this) active = null;
    }
    @Override public void write(Writes write){
        super.write(write);
        write.i(phase); write.i(spawnedMask); write.f(elapsed);
        write.f(centerX); write.f(centerY); write.f(heading); write.bool(cleansingStarted);
    }
    @Override public void read(Reads read){
        super.read(read);
        phase = read.i(); spawnedMask = read.i(); elapsed = read.f();
        centerX = read.f(); centerY = read.f(); heading = read.f(); cleansingStarted = read.bool();
        stopNuclearStrikes();
        prepareRules();
    }
}
