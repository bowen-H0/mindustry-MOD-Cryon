package cryon.Script;

import arc.Core;
import arc.Events;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.util.Timer;
import arc.util.io.Reads;
import arc.util.io.Writes;
import cryon.Features.MapAlliances;
import cryon.Type.SpaceJumpAbility;
import cryon.UI.RadioDialogue;
import mindustry.entities.Units;
import mindustry.game.EventType.*;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.type.UnitType;

import static mindustry.Vars.*;

/** One map-wide reinforcement per player team, arriving during the opening radio message. */
public final class EmergencyFleetScript extends MapScript{
    public static final String id = "emergency-fleet";
    private static final int fleetSize = 18, completeMask = (1 << fleetSize) - 1;
    private static final String tag = "cryon-emergency-fleet-used-";
    public static float detectionRadius(){
        return ((mindustry.world.blocks.defense.turrets.Turret)mindustry.content.Blocks.afflict).range * 2f;
    }
    public static final String message = "未知舰队正在接近。出动我方紧急支援舰队。";
    public int phase, spawnedMask;
    public float elapsed, centerX, centerY, heading, targetX, targetY;
    private Team playerTeam;
    private boolean dialogueSent;
    private static boolean installed;
    private static final String arrivalPacket = "cryon-emergency-fleet";

    public static void install(){
        if(installed) return;
        installed = true;
        Events.on(ClientLoadEvent.class, event -> {
            if(headless) return;
            netClient.addPacketHandler(arrivalPacket, data -> {
                String[] fields = data.split("\\|");
                if(fields.length != 4) return;
                try{
                    receiveArrival(Integer.parseInt(fields[0]), Float.parseFloat(fields[1]),
                        Float.parseFloat(fields[2]), Float.parseFloat(fields[3]), 0, state);
                }catch(NumberFormatException ignored){}
            });
        });
    }

    private static void receiveArrival(int id, float x, float y, float heading, int attempt,
                                       mindustry.core.GameState game){
        if(state != game || !state.isGame()) return;
        Unit unit = Groups.unit.getByID(id);
        // The reliable arrival message may precede the new entity's first snapshot.
        if(unit == null){
            if(attempt < 30) Timer.schedule(() -> receiveArrival(id, x, y, heading, attempt + 1, game), 0.1f);
            return;
        }
        arrive(unit, x, y, heading);
    }

    private static void arrive(Unit unit, float x, float y, float heading){
        for(mindustry.entities.abilities.Ability ability : unit.abilities){
            if(ability instanceof SpaceJumpAbility){
                ((SpaceJumpAbility)ability).finish(unit, x, y, heading);
                break;
            }
        }
    }

    private Team friendly(){ return playerTeam == null ? state.rules.defaultTeam : playerTeam; }
    private UnitType type(int slot){
        return content.unit(slot < 4 ? "cryon-charonia" : slot < 6 ? "cryon-libration"
            : slot < 10 ? "cryon-exotic" : "cryon-natica");
    }
    private float dialogueDuration(){ return RadioDialogue.pageDuration(message, 0f) * 60f; }

    @Override public void update(){
        if(!build.enabled || !state.isGame() || state.isPaused() || state.isEditor() || state.gameOver) return;
        if(net.client()) return;
        if(phase == 0){
            if(state.rules.tags.getBool(tag + friendly().id)){ phase = 4; return; }
            // Allied teams and neutral/derelict objects must not raise an alarm.
            Unit threat = Groups.unit.find(u -> !u.dead && u.health > 0f && u.team != Team.derelict
                && !MapAlliances.allied(u.team, friendly()) && friendly().cores().contains(c -> u.within(c, detectionRadius())));
            if(threat == null) return;
            Building core = friendly().cores().min(c -> c.dst2(threat));
            playerTeam = friendly();
            targetX = threat.x; targetY = threat.y;
            heading = Angles.angle(core.x, core.y, targetX, targetY);
            Vec2 center = new Vec2().trns(heading, 80f).add(core.x, core.y);
            centerX = Mathf.clamp(center.x, 60f, Math.max(60f, world.unitWidth() - 60f));
            centerY = Mathf.clamp(center.y, 60f, Math.max(60f, world.unitHeight() - 60f));
            state.rules.tags.put(tag + playerTeam.id, "true");
            phase = 1; elapsed = 0f;
        }
        if(phase == 1){
            if(!dialogueSent){
                RadioDialogue.broadcastPage(friendly(), "玩家", message, RadioDialogue.Mode.normal, 0f,
                    elapsed / 60f, "cryon.emergency-fleet.dialogue", "cryon.emergency-fleet.player", dialogueDuration() / 60f);
                dialogueSent = true;
            }
            elapsed += delta();
            if(elapsed >= dialogueDuration()) phase = 3;
        }
        // Older saves may still be waiting in the removed fly-in animation.
        if(phase == 2) phase = 3;
        if(phase == 1 || phase == 3){
            for(int slot = 0; slot < fleetSize; slot++){
                if((spawnedMask & (1 << slot)) != 0) continue;
                UnitType type = type(slot);
                if(type == null || !type.supportsEnv(state.rules.env) || !Units.canCreate(friendly(), type)) continue;
                Vec2 position = formation(slot);
                Unit unit = type.spawn(friendly(), position.x, position.y);
                unit.rotation = heading;
                Units.notifyUnitSpawn(unit);
                Events.fire(new UnitCreateEvent(unit, build));
                if(unit.isCommandable()) unit.command().commandPosition(new Vec2(targetX, targetY));
                // Use the actual fold ability: its normal arrival effect, sound and reconstruction.
                arrive(unit, unit.x, unit.y, heading);
                cryon.Features.ReinforcementArrival.broadcast(unit);
                if(net.server()) Call.clientPacketReliable(arrivalPacket,
                    unit.id + "|" + unit.x + "|" + unit.y + "|" + heading);
                spawnedMask |= 1 << slot;
            }
        }
        if(phase == 3 && spawnedMask == completeMask) phase = 4;
    }

    private Vec2 formation(int slot){
        float scale = Math.min(1f, Math.min(world.unitWidth(), world.unitHeight()) / 480f);
        float forward, lateral;
        if(slot < 4){
            forward = 72f; lateral = (slot - 1.5f) * 60f;
        }else if(slot < 6){
            forward = 0f; lateral = (slot - 4.5f) * 80f;
        }else if(slot < 10){
            forward = -64f; lateral = (slot - 7.5f) * 50f;
        }else{
            int index = slot - 10;
            forward = -112f - (index / 4) * 40f; lateral = (index % 4 - 1.5f) * 50f;
        }
        Vec2 position = new Vec2().trns(heading, forward * scale, lateral * scale).add(centerX, centerY);
        return position.set(Mathf.clamp(position.x, 16f, world.unitWidth() - 16f),
            Mathf.clamp(position.y, 16f, world.unitHeight() - 16f));
    }

    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("cryon.emergency-fleet.help")).wrap().width(300f);
    }

    @Override public void write(Writes write){
        write.i(phase); write.i(spawnedMask); write.f(elapsed);
        write.f(centerX); write.f(centerY); write.f(heading); write.f(targetX); write.f(targetY); write.i(friendly().id);
    }
    @Override public void read(Reads read){
        phase = read.i(); spawnedMask = read.i(); elapsed = read.f();
        centerX = read.f(); centerY = read.f(); heading = read.f(); targetX = read.f(); targetY = read.f(); playerTeam = Team.get(read.i());
        dialogueSent = false;
    }
}
