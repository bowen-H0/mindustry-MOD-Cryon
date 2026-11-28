package cryon.Script;

import arc.Core;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.struct.ObjectMap;
import arc.struct.IntMap;
import arc.struct.ObjectSet;
import arc.struct.Seq;
import arc.scene.ui.TextField;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.ai.types.CommandAI;
import mindustry.ai.types.LogicAI;
import mindustry.entities.Units;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.logic.LUnitControl;
import mindustry.type.UnitType;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Tile;
import cryon.Features.MapAlliances;

/** Processor-owned patrols using native logic AI for movement and anti-air aiming. */
public final class StibnitePatrolScript extends MapScript{
    public static final String id = "stibnite-patrol";
    public static final String configPrefix = "patrol-units:";
    private static final float hostileClearance = 8f * Vars.tilesize;
    private static final int zoneTiles = 16;
    private final Seq<Building> sites = new Seq<>();
    private IntMap<Zone> zones = new IntMap<>();
    private final Seq<Zone> zoneList = new Seq<>();
    private final ObjectMap<Unit, Patrol> patrols = new ObjectMap<>();
    private final ObjectMap<Unit, Alert> alerts = new ObjectMap<>();
    private final ObjectSet<String> selectedTypes = ObjectSet.with("cryon-aravis-flak-car");
    private final ObjectMap<UnitType, Class<?>> defaultControllers = new ObjectMap<>();
    private float scanTimer, clock;

    /** Never fall back to enemy-core pathing, or use a shortcut through enemy structures. */
    private static final class PatrolAI extends LogicAI{
        final StibnitePatrolScript owner;
        private final Vec2 destination = new Vec2(), waypoint = new Vec2();

        PatrolAI(StibnitePatrolScript owner){this.owner = owner;}

        @Override
        public void updateMovement(){
            if(control != LUnitControl.pathfind){
                super.updateMovement();
                return;
            }
            float goalX = moveX, goalY = moveY;
            boolean found;
            if(unit.isFlying()){
                // Flying units steer over terrain/buildings and around hostile structures.
                float step = Math.min(unit.dst(goalX, goalY), Math.max(32f, unit.hitSize * 2f));
                float direction = unit.angleTo(goalX, goalY), best = Float.MAX_VALUE;
                found = false;
                for(int i = 0; i < 7; i++){
                    float offset = i == 0 ? 0f : ((i + 1) / 2) * 45f * (i % 2 == 0 ? -1f : 1f);
                    destination.trns(direction + offset, step).add(unit.x, unit.y);
                    if(Vars.world.tileWorld(destination.x, destination.y) == null
                            || !owner.awayFromHostiles(destination.x, destination.y)) continue;
                    float score = destination.dst2(goalX, goalY) + Math.abs(offset) * step;
                    if(score < best){ best = score; waypoint.set(destination); found = true; }
                }
            }else{
                found = Vars.controlPath.getPathPosition(unit, destination.set(goalX, goalY), destination, waypoint, null);
            }
            if(found && owner.awayFromHostiles(waypoint.x, waypoint.y)){
                control = LUnitControl.move;
                moveX = waypoint.x;
                moveY = waypoint.y;
            }else{
                control = LUnitControl.stop;
            }
            super.updateMovement();
            control = LUnitControl.pathfind;
            moveX = goalX;
            moveY = goalY;
        }
    }

    private static final class Patrol{
        Zone zone, failedZone;
        int corner;
        float x, y, stuck, retryAt, failedUntil, bestDistance = Float.MAX_VALUE;
        boolean hasPoint;
    }

    private static final class Zone{
        int key, count;
        float sumX, sumY, lastAirCovered = -600f, lastGroundCovered = -600f;
        Building guard;
    }

    private static final class Alert{
        Unit enemy;
        float expires, nextBroadcast;
        final Seq<Unit> responders = new Seq<>();
    }

    @Override
    public void update(){
        if(Vars.net.client()) return;
        if(!build.enabled || Vars.state.isEditor() || !Vars.state.rules.logicUnitControl){
            release();
            return;
        }

        clock += delta();
        scanTimer -= delta();
        if(scanTimer <= 0f){
            scanTimer = 60f;
            refreshSites();
            recruit();
            updateCoverage();
        }

        var alertIterator = alerts.entries().iterator();
        while(alertIterator.hasNext()){
            Alert alert = alertIterator.next().value;
            if(!validAlert(alert)) alertIterator.remove();
        }

        // Assignment scoring also traverses patrols; keep the outer iterator independent.
        var iterator = new ObjectMap.Entries<Unit, Patrol>(patrols);
        while(iterator.hasNext()){
            var entry = iterator.next();
            Unit unit = entry.key;
            if(!unit.isValid() || unit.dead || unit.team != team() || unit.flag != 0
                    || !selectedTypes.contains(unit.type.name) || !owns(unit)){
                if(unit.isValid() && owns(unit)) unit.resetController();
                iterator.remove();
                continue;
            }
            updatePatrol(unit, entry.value);
        }
    }

    private boolean owns(Unit unit){
        return unit.controller() instanceof LogicAI ai && ai.controller == build;
    }

    private void refreshSites(){
        sites.clear();
        IntMap<Zone> refreshed = new IntMap<>();
        int columns = (Vars.world.width() + zoneTiles - 1) / zoneTiles;
        for(Building site : team().data().buildings){
            if(site.isValid() && site.team == team() && !site.block.privileged) sites.add(site);
        }
        if(sites.isEmpty()) sites.add(build);
        for(Building site : sites){
            int key = site.tileX() / zoneTiles + site.tileY() / zoneTiles * columns;
            Zone zone = refreshed.get(key);
            if(zone == null){
                zone = zones.get(key);
                if(zone == null){ zone = new Zone(); zone.key = key; }
                zone.count = 0;
                zone.sumX = zone.sumY = 0f;
                zone.guard = null;
                refreshed.put(key, zone);
            }
            zone.count++;
            zone.sumX += site.x;
            zone.sumY += site.y;
        }
        for(Building site : sites){
            Zone zone = refreshed.get(site.tileX() / zoneTiles + site.tileY() / zoneTiles * columns);
            float cx = zone.sumX / zone.count, cy = zone.sumY / zone.count;
            if(zone.guard == null || site.dst2(cx, cy) < zone.guard.dst2(cx, cy)) zone.guard = site;
        }
        zones = refreshed;
        zoneList.clear();
        for(Zone zone : zones.values()) zoneList.add(zone);
        zoneList.sort(zone -> zone.key);
    }

    /** Reserve configured patrol types even before the next recruitment scan. */
    static ObjectSet<UnitType> reservedTypes(mindustry.game.Team team){
        ObjectSet<UnitType> result = new ObjectSet<>();
        if(Vars.state.isEditor() || !Vars.state.rules.logicUnitControl) return result;
        for(Building building : team.data().buildings){
            if(building.isValid() && building.enabled && building.team == team
                    && building instanceof cryon.Type.JavaProcessor.JavaProcessorBuild processor
                    && processor.script instanceof StibnitePatrolScript patrol){
                for(String name : patrol.selectedTypes){
                    UnitType type = Vars.content.unit(name);
                    if(selectable(type)) result.add(type);
                }
            }
        }
        return result;
    }

    private void recruit(){
        for(String name : selectedTypes){
            UnitType type = Vars.content.unit(name);
            if(selectable(type)) recruit(type);
        }
    }

    private void recruit(UnitType type){
        Seq<Unit> available = team().data().unitCache(type);
        if(available == null) return;
        Class<?> defaultController = defaultControllers.get(type);
        if(defaultController == null){
            defaultController = type.aiController.get().getClass();
            defaultControllers.put(type, defaultController);
        }
        for(Unit unit : available){
            if(!unit.isValid() || unit.dead || unit.flag != 0 || patrols.containsKey(unit)) continue;
            // Patrol preempts core automation; player commands and unrelated processors stay protected.
            boolean idleCommand = CoreCommandScript.availableForPatrol(unit);
            boolean defaultAI = unit.controller().getClass() == defaultController;
            if(!owns(unit) && !idleCommand && !defaultAI) continue;
            if(!(unit.controller() instanceof PatrolAI)){
                LogicAI ai = new PatrolAI(this);
                ai.controller = build;
                unit.controller(ai);
            }
            Patrol patrol = new Patrol();
            patrol.corner = Math.floorMod(unit.id, 4);
            patrols.put(unit, patrol);
        }
    }

    private void updateCoverage(){
        for(Zone zone : zoneList){
            for(Unit unit : patrols.keys()){
                if(unit.isValid() && owns(unit) && unit.within(zone.guard, coverageRadius(unit))){
                    markCovered(zone, unit);
                }
            }
        }
    }

    private boolean validZone(Zone zone){
        return zone != null && zones.get(zone.key) == zone && zone.guard != null
                && zone.guard.isValid() && zone.guard.team == team();
    }

    private void markCovered(Zone zone, Unit unit){
        if(unit.type.targetAir) zone.lastAirCovered = clock;
        if(unit.type.targetGround) zone.lastGroundCovered = clock;
    }

    private void assignZone(Unit unit, Patrol patrol){
        Zone best = null;
        float bestScore = -Float.MAX_VALUE;
        for(Zone zone : zoneList){
            if(!validZone(zone) || zone == patrol.failedZone && clock < patrol.failedUntil) continue;
            int assignedAir = 0, assignedGround = 0;
            for(var entry : patrols){
                if(entry.key == unit || !entry.key.isValid() || !owns(entry.key) || !validZone(entry.value.zone)) continue;
                Unit assigned = entry.key;
                if(zone.guard.within(entry.value.zone.guard, coverageRadius(assigned) * 1.25f)){
                    if(assigned.type.targetAir) assignedAir++;
                    if(assigned.type.targetGround) assignedGround++;
                }
            }
            // Cover unassigned areas first, then favor regions not visited recently.
            // Capped building weight keeps a large conveyor field from starving remote outposts.
            float lastCovered = clock;
            if(unit.type.targetAir) lastCovered = Math.min(lastCovered, zone.lastAirCovered);
            if(unit.type.targetGround) lastCovered = Math.min(lastCovered, zone.lastGroundCovered);
            float age = Mathf.clamp((clock - lastCovered) / 60f, 0f, 120f);
            int missing = (unit.type.targetAir && assignedAir == 0 ? 1 : 0)
                    + (unit.type.targetGround && assignedGround == 0 ? 1 : 0);
            int assignedNearby = (unit.type.targetAir ? assignedAir : 0) + (unit.type.targetGround ? assignedGround : 0);
            float score = missing * 100000f + age * 100f
                    - assignedNearby * 1000f + Math.min(zone.count, 20) * 2f
                    - unit.dst(zone.guard) * 0.01f;
            if(score > bestScore){ bestScore = score; best = zone; }
        }
        patrol.zone = best;
        patrol.hasPoint = false;
        patrol.stuck = 0f;
        patrol.bestDistance = Float.MAX_VALUE;
    }

    private boolean validAlert(Alert alert){
        return alert.expires >= clock && alert.enemy.isValid() && !alert.enemy.dead
                && alert.enemy.targetable(team()) && !MapAlliances.allied(team(), alert.enemy.team)
                && nearFriendlyBuildings(alert.enemy.x, alert.enemy.y, 24f * Vars.tilesize);
    }

    private boolean nearFriendlyBuildings(float x, float y, float radius){
        for(Zone zone : zoneList) if(validZone(zone) && zone.guard.within(x, y, radius)) return true;
        return false;
    }

    private void broadcast(Unit source, Unit enemy){
        Alert alert = alerts.get(enemy);
        if(alert == null){ alert = new Alert(); alert.enemy = enemy; alerts.put(enemy, alert); }
        alert.expires = clock + 180f;
        if(clock < alert.nextBroadcast) return;
        alert.nextBroadcast = clock + 30f;
        alert.responders.clear();
        alert.responders.add(source);
        // At most two nearby reinforcements; the rest retain broad-area coverage.
        for(int i = 0; i < 2; i++){
            Unit closest = null;
            float distance = Float.MAX_VALUE;
            for(Unit candidate : patrols.keys()){
                if(!candidate.isValid() || !owns(candidate) || alert.responders.contains(candidate, true)
                        || attackRange(candidate, enemy) <= 0f
                        || !candidate.within(enemy, Math.max(source.range(), candidate.range()) * 2.5f)) continue;
                float dst = candidate.dst2(enemy);
                if(dst < distance){ distance = dst; closest = candidate; }
            }
            if(closest != null) alert.responders.add(closest);
        }
    }

    private Alert nearbyAlert(Unit unit){
        Alert best = null;
        float distance = Float.MAX_VALUE;
        for(Alert alert : alerts.values()){
            if(!validAlert(alert) || !alert.responders.contains(unit, true)
                    || attackRange(unit, alert.enemy) <= 0f
                    || !unit.within(alert.enemy, unit.range() * 2.5f)) continue;
            float dst = unit.dst2(alert.enemy);
            if(dst < distance){ distance = dst; best = alert; }
        }
        return best;
    }

    private void updatePatrol(Unit unit, Patrol patrol){
        LogicAI ai = (LogicAI)unit.controller();
        ai.controlTimer = LogicAI.logicControlTimeout;
        Unit enemy = Units.closestEnemy(team(), unit.x, unit.y, unit.range(),
                other -> attackRange(unit, other) > 0f && other.targetable(team())
                        && !MapAlliances.allied(team(), other.team));
        if(enemy != null) broadcast(unit, enemy);
        Alert alert = enemy == null ? nearbyAlert(unit) : null;
        if(alert != null) enemy = alert.enemy;
        ai.aimControl = LUnitControl.targetp;
        ai.mainTarget = enemy;
        float range = enemy == null ? 0f : attackRange(unit, enemy);
        ai.shoot = enemy != null && unit.within(enemy, range * 0.95f);
        if(enemy != null){
            if(ai.shoot){
                ai.control = LUnitControl.stop;
            }else{
                // Move only into firing range of a reported aircraft near friendly buildings.
                float angle = enemy.angleTo(unit);
                float tx = enemy.x + Mathf.cosDeg(angle) * range * 0.75f;
                float ty = enemy.y + Mathf.sinDeg(angle) * range * 0.75f;
                if(nearFriendlyBuildings(tx, ty, Math.max(range, 8f * Vars.tilesize)) && awayFromHostiles(tx, ty)){
                    ai.control = LUnitControl.pathfind;
                    ai.moveX = tx;
                    ai.moveY = ty;
                }else ai.control = LUnitControl.stop;
            }
            patrol.stuck = 0f;
            return;
        }

        if(!validZone(patrol.zone)) assignZone(unit, patrol);
        if(patrol.zone == null || clock < patrol.retryAt){
            ai.control = LUnitControl.stop;
            return;
        }
        if(!patrol.hasPoint && !findPoint(unit, patrol)){
            patrol.failedZone = patrol.zone;
            patrol.failedUntil = clock + 600f;
            patrol.retryAt = clock + 30f;
            advance(unit, patrol);
            ai.control = LUnitControl.stop;
            return;
        }

        float distance = unit.dst(patrol.x, patrol.y);
        if(distance + Vars.tilesize < patrol.bestDistance){
            patrol.bestDistance = distance;
            patrol.stuck = 0f;
        }else{
            patrol.stuck += delta();
        }
        if(distance <= 2f * Vars.tilesize || patrol.stuck >= 600f){
            if(patrol.stuck >= 600f){
                patrol.failedZone = patrol.zone;
                patrol.failedUntil = clock + 600f;
            }else{
                markCovered(patrol.zone, unit);
            }
            advance(unit, patrol);
            ai.control = LUnitControl.stop;
            return;
        }
        ai.control = LUnitControl.pathfind;
        ai.moveX = patrol.x;
        ai.moveY = patrol.y;
    }

    private void advance(Unit unit, Patrol patrol){
        patrol.corner = (patrol.corner + 1) % 4;
        assignZone(unit, patrol);
    }

    private boolean findPoint(Unit unit, Patrol patrol){
        Building guard = patrol.zone.guard;
        float radius = guard.block.size * Vars.tilesize / 2f + Math.max(4f * Vars.tilesize, unit.hitSize);
        float angle = patrol.corner * 90f;
        int tx = mindustry.core.World.toTile(guard.x + Mathf.cosDeg(angle) * radius);
        int ty = mindustry.core.World.toTile(guard.y + Mathf.sinDeg(angle) * radius);
        float best = Float.MAX_VALUE;
        // Move blocked perimeter points onto nearby traversable ground.
        for(int dx = -4; dx <= 4; dx++) for(int dy = -4; dy <= 4; dy++){
            Tile tile = Vars.world.tile(tx + dx, ty + dy);
            float distance = dx * dx + dy * dy;
            if(tile == null || (!unit.isFlying() && (tile.solid() || !unit.canPass(tile.x, tile.y))) || distance >= best
                    || !awayFromHostiles(tile.worldx(), tile.worldy())) continue;
            best = distance;
            patrol.x = tile.worldx();
            patrol.y = tile.worldy();
            patrol.hasPoint = true;
        }
        return patrol.hasPoint;
    }

    private boolean awayFromHostiles(float x, float y){
        return Units.findEnemyTile(team(), x, y, hostileClearance,
                other -> !MapAlliances.allied(team(), other.team)) == null;
    }

    private static float coverageRadius(Unit unit){
        return Math.max(4f * Vars.tilesize, unit.range() * 0.85f);
    }

    private static float attackRange(Unit unit, Unit enemy){
        if(enemy.dead || !enemy.isValid() || !enemy.checkTarget(unit.type.targetAir, unit.type.targetGround)) return 0f;
        float range = 0f;
        for(var weapon : unit.type.weapons){
            if(weapon.noAttack || !weapon.controllable || weapon.bullet == null
                    || !enemy.checkTarget(weapon.bullet.collidesAir, weapon.bullet.collidesGround)) continue;
            range = Math.max(range, weapon.range());
        }
        return range;
    }

    public static boolean selectable(UnitType type){
        return type != null && !type.internal && type.logicControllable && type.speed > 0f
                && (type.targetAir || type.targetGround)
                && type.weapons.contains(weapon -> !weapon.noAttack && weapon.controllable && weapon.bullet != null
                        && (weapon.bullet.collidesAir || weapon.bullet.collidesGround));
    }

    public String selection(){
        Seq<String> names = new Seq<>();
        for(String name : selectedTypes) names.add(name);
        names.sort();
        return names.toString(",");
    }

    public static boolean validSelection(String text){
        if(text == null || text.length() > 16384) return false;
        if(text.isEmpty()) return true;
        String[] names = text.split(",", -1);
        if(names.length > 256) return false;
        for(String name : names) if(!selectable(Vars.content.unit(name))) return false;
        return true;
    }

    public void configure(String text){
        if(!validSelection(text)) return;
        selectedTypes.clear();
        if(!text.isEmpty()) for(String name : text.split(",")) selectedTypes.add(name);
        var iterator = new ObjectMap.Entries<Unit, Patrol>(patrols);
        while(iterator.hasNext()){
            Unit unit = iterator.next().key;
            if(!selectedTypes.contains(unit.type.name)){
                if(unit.isValid() && owns(unit)) unit.resetController();
                iterator.remove();
            }
        }
        alerts.clear();
        scanTimer = 0f;
    }

    @Override public void write(Writes write){ write.str(selection()); }
    @Override public void read(Reads read){ configure(read.str()); }

    private void chooseUnits(){
        BaseDialog dialog = new BaseDialog("@script.stibnite-patrol.choose");
        dialog.name = "cryon-patrol-unit-picker";
        ObjectSet<String> chosen = new ObjectSet<>();
        chosen.addAll(selectedTypes);
        TextField search = dialog.cont.field("", text -> {}).width(440f).get();
        search.name = "cryon-patrol-unit-search";
        search.setMessageText(Core.bundle.get("script.stibnite-patrol.search"));
        dialog.cont.row();
        Table list = new Table();
        Runnable rebuild = () -> {
            list.clear();
            Seq<UnitType> types = Vars.content.units().select(StibnitePatrolScript::selectable);
            types.sort((first, second) -> first.localizedName.compareTo(second.localizedName));
            String query = search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            for(UnitType type : types){
                if(!type.localizedName.toLowerCase(java.util.Locale.ROOT).contains(query)
                        && !type.name.toLowerCase(java.util.Locale.ROOT).contains(query)) continue;
                list.image(type.uiIcon).size(32f).pad(4f);
                list.check(type.localizedName, chosen.contains(type.name), checked -> {
                    if(checked) chosen.add(type.name); else chosen.remove(type.name);
                }).width(340f).left().pad(4f).get().name = "cryon-patrol-type-" + type.name;
                list.row();
            }
        };
        search.changed(rebuild);
        rebuild.run();
        dialog.cont.pane(list).width(440f).maxHeight(440f);
        dialog.buttons.button("@cancel", dialog::hide).size(160f, 54f);
        dialog.buttons.button("@ok", () -> {
            Seq<String> names = new Seq<>();
            for(String name : chosen) names.add(name);
            names.sort();
            build.configure(configPrefix + names.toString(","));
            dialog.hide();
        }).size(160f, 54f).get().name = "cryon-patrol-units-apply";
        dialog.show();
    }

    private void release(){
        for(Unit unit : patrols.keys()){
            if(unit.isValid() && owns(unit)) unit.resetController();
        }
        patrols.clear();
        alerts.clear();
        scanTimer = 0f;
    }

    @Override
    public void removed(){
        if(!Vars.net.client()) release();
    }

    @Override
    public void buildUI(Table table){
        table.row();
        table.button("@script.stibnite-patrol.choose", this::chooseUnits).width(280f).height(46f)
                .get().name = "cryon-patrol-choose-units";
        table.row();
        table.label(() -> {
            Seq<String> names = new Seq<>();
            for(String name : selectedTypes){
                UnitType type = Vars.content.unit(name);
                if(type != null) names.add(type.localizedName);
            }
            return Core.bundle.format("script.stibnite-patrol.selected", names.isEmpty()
                    ? Core.bundle.get("none") : names.toString(", "));
        }).width(280f).wrap();
        table.row();
        table.add(Core.bundle.get("script.stibnite-patrol.description")).width(280f).wrap();
        table.row();
        table.label(() -> Core.bundle.format("script.stibnite-patrol.status", patrols.size, sites.size,
                zoneList.size, alerts.size)).width(280f).wrap();
    }
}
