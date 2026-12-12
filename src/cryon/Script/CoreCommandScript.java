package cryon.Script;

import arc.Core;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.struct.IntMap;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import arc.util.io.Reads;
import arc.util.io.Writes;
import cryon.Features.MapAlliances;
import cryon.Type.JavaProcessor.JavaProcessorBuild;
import mindustry.Vars;
import mindustry.ai.types.BuilderAI;
import mindustry.ai.types.CommandAI;
import mindustry.ai.types.FlyingAI;
import mindustry.ai.types.GroundAI;
import mindustry.entities.Units;
import mindustry.gen.*;
import mindustry.type.UnitType;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

/** One elected processor per team coordinates persistent core engineers and idle combat units. */
public class CoreCommandScript extends MapScript{
    public static final String id = "core-command";
    public static final float respawnDelay = 600f;
    // Exact integer doubles survive native unit saves. Each home has a stable, unique marker.
    private static final double markerBase = 7300000000000d;
    private static final float defenseRadius = 240f;
    private final IntMap<Slot> slots = new IntMap<>();
    private final Seq<Unit> soldiers = new Seq<>();
    private final Seq<CoreBuild> cores = new Seq<>();
    private float scan;
    private boolean active, offensive;
    private CoreBuild assaultObjective;

    private static final class Slot{
        int pos;
        Unit unit;
        float cooldown;
    }

    private static final class EngineerAI extends BuilderAI{
        final CoreCommandScript owner;
        final CoreBuild home;
        Building repair;
        EngineerAI(CoreCommandScript owner, CoreBuild home){
            this.owner = owner;
            this.home = home;
            rebuildPeriod = 30f;
            alwaysFlee = true;
        }
        @Override public boolean useFallback(){ return false; }
        @Override protected boolean nearEnemy(int x, int y){
            // Keep reconstruction within this core's territory and outside active combat.
            CoreBuild nearest = owner.nearestCore(x * Vars.tilesize, y * Vars.tilesize);
            return nearest != home || super.nearEnemy(x, y);
        }
        private boolean canRepair(){
            return repair != null && repair.isValid() && repair.team == unit.team && repair.damaged()
                    && Units.closestEnemy(unit.team, repair.x, repair.y, defenseRadius,
                        enemy -> enemy.targetable(unit.team) && !MapAlliances.allied(unit.team, enemy.team)) == null;
        }
        @Override public void updateMovement(){
            if(!owner.active || !home.isValid() || home.team != unit.team){ unit.resetController(); return; }
            super.updateMovement();
            if(unit.plans.isEmpty() && following == null && assistFollowing == null && enemy == null){
                if(canRepair()) moveTo(repair, unit.range() * 0.75f);
                else moveTo(home, home.block.size * Vars.tilesize + 24f);
            }
        }
        @Override public void updateTargeting(){
            super.updateTargeting();
            if(unit.plans.isEmpty() && canRepair()){
                target = repair;
                unit.lookAt(repair);
                // Generic combat targeting rejects same-team buildings; aim healing mounts explicitly.
                for(var mount : unit.mounts){
                    var weapon = mount.weapon;
                    if(!weapon.controllable || !weapon.aiControllable || weapon.bullet == null
                            || !weapon.bullet.heals() || !weapon.bullet.collidesTeam) continue;
                    mount.target = repair;
                    mount.aimX = repair.x;
                    mount.aimY = repair.y;
                    mount.rotate = true;
                    mount.shoot = unit.within(repair, Math.max(0f, weapon.range() - unit.hitSize));
                    unit.isShooting |= mount.shoot;
                }
            }
        }
    }

    /** Native CommandAI supplies terrain pathfinding, range management and weapon targeting. */
    private static final class SoldierAI extends CommandAI{
        final CoreCommandScript owner;
        boolean manual, issuing;
        final boolean reserve;
        SoldierAI(CoreCommandScript owner, boolean reserve){ this.owner = owner; this.reserve = reserve; }
        @Override public void commandPosition(Vec2 position, boolean stop){
            if(!issuing) manual = true;
            super.commandPosition(position, stop);
        }
        @Override public void commandTarget(Teamc target, boolean stop){
            if(!issuing) manual = true;
            super.commandTarget(target, stop);
        }
        @Override public void init(){
            issuing = true;
            try{ super.init(); }finally{ issuing = false; }
        }
        @Override public void updateUnit(){
            // Native path completion can call commandPosition/commandTarget internally.
            issuing = true;
            try{ super.updateUnit(); }finally{ issuing = false; }
        }
        @Override public void commandQueue(arc.math.geom.Position position){
            if(!issuing) manual = true;
            super.commandQueue(position);
        }
        @Override public void command(mindustry.ai.UnitCommand command){
            if(!issuing) manual = true;
            super.command(command);
        }
        @Override public void clearCommands(){
            if(!issuing) manual = true;
            super.clearCommands();
        }
        void order(Teamc enemy, Vec2 position){
            issuing = true;
            try{
                // Reuse ongoing paths; do not reset the native command every scan.
                if(enemy != null){ if(attackTarget != enemy) super.commandTarget(enemy, true); }
                else if(targetPos == null || !targetPos.within(position, 16f) || attackTarget != null)
                    super.commandPosition(position, true);
            }finally{ issuing = false; }
        }
    }

    /** Patrol can preempt automatic orders, but must preserve orders issued by the player. */
    static boolean availableForPatrol(Unit unit){
        if(unit.controller() instanceof SoldierAI ai) return ai.owner.active && !ai.manual;
        return unit.controller() instanceof CommandAI command && !command.hasCommand();
    }

    private boolean enabled(){
        return build != null && build.isValid() && build.enabled && build.team != mindustry.game.Team.derelict
                && !Vars.state.isEditor() && Vars.state.rules.logicUnitControl;
    }

    private boolean elected(){
        for(Building other : team().data().buildings){
            if(other instanceof JavaProcessorBuild processor && processor != build
                    && processor.script instanceof CoreCommandScript script && script.enabled()
                    && processor.pos() < build.pos()) return false;
        }
        return true;
    }

    @Override public void update(){
        if(Vars.net.client()) return;
        if(build != null && build.isValid() && build.enabled && !Vars.state.isEditor()){
            team().rules().rtsAi = false;
        }
        if(!enabled() || !elected()){
            if(active) release();
            return;
        }
        active = true;
        for(Slot slot : slots.values()) slot.cooldown = Math.max(0f, slot.cooldown - delta());
        scan -= delta();
        if(scan > 0f) return;
        scan = 30f;
        cores.clear();
        for(CoreBuild core : team().cores()) if(core.isValid() && core.team == team()) cores.add(core);
        updateEngineers();
        updateSoldiers();
    }

    private CoreBuild nearestCore(float x, float y){
        CoreBuild result = null;
        float best = Float.MAX_VALUE;
        for(CoreBuild core : cores){
            float distance = core.dst2(x, y);
            if(distance < best){ best = distance; result = core; }
        }
        return result;
    }

    private static boolean marked(Unit unit){
        return unit.flag >= markerBase && unit.flag <= markerBase + 0xffffffffL;
    }

    private boolean idle(Unit unit){
        if(unit.isPlayer() || unit.mineTile != null || !unit.plans.isEmpty()) return false;
        if(unit.controller() instanceof CommandAI command)
            return !(command instanceof SoldierAI) && !command.hasCommand();
        Class<?> type = unit.controller().getClass();
        return type == BuilderAI.class || type == GroundAI.class || type == FlyingAI.class;
    }

    private void updateEngineers(){
        // Recover native saved units by marker, never by transient entity IDs.
        IntMap<Unit> existing = new IntMap<>();
        for(Unit unit : Groups.unit){
            if(unit.team != team() || !unit.isValid() || unit.dead || !marked(unit)) continue;
            int pos = (int)(long)(unit.flag - markerBase);
            CoreBuild home = null;
            for(CoreBuild core : cores) if(core.pos() == pos){ home = core; break; }
            if(home == null || unit.type != ((CoreBlock)home.block).unitType){
                if(!unit.isPlayer()) Call.unitDespawn(unit);
                continue;
            }
            if(existing.containsKey(pos)){
                // Only script-marked duplicates are retired; player core units are untouched.
                if(!unit.isPlayer()) Call.unitDespawn(unit);
            }else existing.put(pos, unit);
        }
        var iterator = slots.entries().iterator();
        while(iterator.hasNext()){
            Slot slot = iterator.next().value;
            if(!cores.contains(core -> core.pos() == slot.pos)) iterator.remove();
        }
        for(CoreBuild core : cores){
            Slot slot = slots.get(core.pos());
            if(slot == null){ slot = new Slot(); slot.pos = core.pos(); slots.put(slot.pos, slot); }
            Unit found = existing.get(slot.pos);
            if(found == null && slot.unit != null){ slot.unit = null; slot.cooldown = respawnDelay; }
            slot.unit = found;
            UnitType type = ((CoreBlock)core.block).unitType;
            if(slot.unit == null && slot.cooldown <= 0f && type != null && type.buildSpeed > 0f
                    && type.supportsEnv(Vars.state.rules.env) && Units.canCreate(team(), type)){
                Unit unit = type.create(team());
                unit.set(core.x, core.y);
                // spawnedByCore=true is despawned by the engine unless controlled by a player.
                unit.spawnedByCore = false;
                unit.flag = markerBase + Integer.toUnsignedLong(core.pos());
                unit.add();
                slot.unit = unit;
            }
            Unit unit = slot.unit;
            if(unit == null || unit.isPlayer()) continue;
            EngineerAI ai;
            if(unit.controller() instanceof EngineerAI current && current.owner == this && current.home == core) ai = current;
            else{
                boolean previousEngineer = unit.controller() instanceof EngineerAI;
                if(!previousEngineer && !idle(unit)) continue;
                ai = new EngineerAI(this, core);
                unit.controller(ai);
            }
            ai.repair = null;
            float best = Float.MAX_VALUE;
            for(Building site : team().data().buildings){
                if(!site.isValid() || !site.damaged() || site instanceof mindustry.world.blocks.ConstructBlock.ConstructBuild
                        || nearestCore(site.x, site.y) != core) continue;
                float score = unit.dst2(site) * (site instanceof CoreBuild ? 0.25f : 1f);
                if(score < best){ best = score; ai.repair = site; }
            }
        }
    }

    private boolean combatUnit(Unit unit){
        return unit.isValid() && !unit.dead && unit.team == team() && unit.flag == 0d
                && !unit.type.coreUnitDock && unit.type.buildSpeed <= 0f
                && StibnitePatrolScript.selectable(unit.type);
    }

    private void updateSoldiers(){
        ObjectSet<UnitType> reserved = StibnitePatrolScript.reservedTypes(team());
        soldiers.removeAll(unit -> {
            boolean keep = combatUnit(unit) && !reserved.contains(unit.type) && unit.controller() instanceof SoldierAI ai && ai.owner == this && !ai.manual;
            if(!keep && unit.controller() instanceof SoldierAI ai && ai.owner == this && !ai.manual) unit.resetController();
            return !keep;
        });
        if(cores.isEmpty()){
            release();
            return;
        }
        for(Unit unit : team().data().units){
            if(combatUnit(unit) && !reserved.contains(unit.type) && !soldiers.contains(unit, true) && idle(unit)){
                unit.controller(new SoldierAI(this, soldiers.size % 3 == 0));
                soldiers.add(unit);
            }
        }
        // One threat per threatened site, matched to units that can actually hit it.
        ObjectSet<Unit> threats = new ObjectSet<>();
        for(Building site : team().data().buildings){
            if(!site.isValid() || site.block.privileged) continue;
            Unit enemy = Units.closestEnemy(team(), site.x, site.y, defenseRadius,
                    other -> other.targetable(team()) && !MapAlliances.allied(team(), other.team));
            if(enemy != null) threats.add(enemy);
        }
        planAssault(threats.isEmpty());
        for(int i = 0; i < soldiers.size; i++){
            Unit unit = soldiers.get(i);
            SoldierAI ai = (SoldierAI)unit.controller();
            // One fleet objective: replacements follow the same advance as surviving attackers.
            if(!ai.reserve && validEnemy(unit, assaultObjective)){
                ai.order(assaultObjective, null);
                continue;
            }
            // Finish a local engagement instead of switching victims on every strategy scan.
            if(ai.attackTarget instanceof Unit enemy && validEnemy(unit, enemy)
                    && unit.within(enemy, Math.max(defenseRadius * 2f, unit.range() * 2f))) continue;
            Unit threat = null;
            float distance = Float.MAX_VALUE;
            for(Unit enemy : threats){
                if(!enemy.checkTarget(unit.type.targetAir, unit.type.targetGround)) continue;
                float dst = unit.dst2(enemy);
                if(dst < distance){ distance = dst; threat = enemy; }
            }
            if(threat != null){ ai.order(threat, null); continue; }
            // Spread the reserve across all cores instead of piling onto the processor.
            CoreBuild home = cores.get(i % cores.size);
            float angle = i * 137.5f;
            float radius = home.block.size * Vars.tilesize + 64f;
            Vec2 point = new Vec2().trns(angle, radius).add(home.x, home.y);
            point.x = arc.math.Mathf.clamp(point.x, Vars.tilesize, Vars.world.unitWidth() - Vars.tilesize);
            point.y = arc.math.Mathf.clamp(point.y, Vars.tilesize, Vars.world.unitHeight() - Vars.tilesize);
            ai.order(null, point);
        }
    }

    private void planAssault(boolean frontClear){
        if(soldiers.isEmpty()){ assaultObjective = null; offensive = false; return; }
        if(assaultObjective != null && assaultObjective.isValid() && assaultObjective.health > 0f
                && !MapAlliances.allied(team(), assaultObjective.team)) return;
        assaultObjective = null;
        if(!offensive && (!frontClear || soldiers.size < 6)) return;
        Vec2 center = new Vec2();
        float strength = 0f;
        int count = 0;
        for(Unit unit : soldiers){
            SoldierAI ai = (SoldierAI)unit.controller();
            if(ai.reserve || !unit.type.targetGround) continue;
            center.add(unit.x, unit.y);
            strength += unit.health;
            count++;
        }
        if(count == 0) return;
        center.scl(1f / count);
        CoreBuild objective = null;
        for(Unit unit : soldiers){
            CoreBuild core = unit.closestEnemyCore();
            if(validEnemy(unit, core) && (objective == null || core.dst2(center) < objective.dst2(center))) objective = core;
        }
        if(objective == null){ offensive = false; return; }
        float[] resistance = {0f};
        Units.nearbyEnemies(team(), objective.x, objective.y, 320f, enemy -> {
            if(!MapAlliances.allied(team(), enemy.team)) resistance[0] += enemy.health;
        });
        // Evaluate whether to launch as a fleet, never per ship while it is already fighting.
        if(offensive || strength > Math.max(1200f, resistance[0] * 1.15f)){
            assaultObjective = objective;
            offensive = true;
        }
    }

    private static boolean validEnemy(Unit soldier, Teamc target){
        if(target == null || target.team() == mindustry.game.Team.derelict
                || MapAlliances.allied(soldier.team, target.team())) return false;
        if(target instanceof Unit enemy)
            return enemy.isValid() && !enemy.dead && enemy.health > 0f && enemy.targetable(soldier.team)
                && enemy.checkTarget(soldier.type.targetAir, soldier.type.targetGround);
        return target instanceof Building building && building.isValid() && building.health > 0f
            && soldier.type.targetGround;
    }

    private void release(){
        active = false;
        assaultObjective = null;
        offensive = false;
        for(Unit unit : soldiers){
            if(unit.isValid() && unit.controller() instanceof SoldierAI ai && ai.owner == this && !ai.manual){
                ai.clearCommands(); unit.resetController();
            }
        }
        soldiers.clear();
        for(Slot slot : slots.values()){
            if(slot.unit != null && slot.unit.isValid() && slot.unit.controller() instanceof EngineerAI ai && ai.owner == this){
                slot.unit.clearBuilding(); slot.unit.resetController();
            }
        }
        scan = 0f;
    }

    @Override public void removed(){ if(!Vars.net.client()) release(); }
    @Override public void write(Writes write){
        write.i(slots.size);
        for(Slot slot : slots.values()){
            write.i(slot.pos);
            // Preserve a death detected between strategy scans, including across save/load.
            write.f(slot.unit != null && (!slot.unit.isValid() || slot.unit.dead) ? respawnDelay : slot.cooldown);
        }
    }
    @Override public void read(Reads read){
        slots.clear();
        int count = read.i();
        if(count < 0 || count > 65536) throw new IllegalArgumentException("Invalid core slot count");
        for(int i = 0; i < count; i++){
            Slot slot = new Slot(); slot.pos = read.i(); slot.cooldown = Math.max(0f, read.f()); slots.put(slot.pos, slot);
        }
        scan = 0f;
    }
    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("script.core-command.description")).width(300f).wrap();
        table.row();
        table.label(() -> Core.bundle.format("script.core-command.status", slots.size, soldiers.size)).width(300f).wrap();
    }
}
