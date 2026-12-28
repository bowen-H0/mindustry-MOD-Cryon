import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.lang.reflect.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.ctype.ContentType;
import mindustry.entities.abilities.Ability;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.type.*;

/** Actual packaged content and original map, isolated from all player saves. */
public final class DesolatePlainCheck{
    static Class<?> directorType;
    static Object director;
    static Building processor;
    static boolean fixture;
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    static int number(String field) throws Exception{ return directorType.getField(field).getInt(director); }
    static boolean bool(String field) throws Exception{ return directorType.getField(field).getBoolean(director); }
    static void tick() throws Exception{ Time.delta = 1f; processor.getClass().getMethod("updateTile").invoke(processor); }
    static void advance(int ticks) throws Exception{ for(int i = 0; i < ticks; i++) tick(); }
    static int fleetCount(){ return Groups.unit.count(u -> u.flag >= 840100d && u.flag < 840121d); }
    static void locate() throws Exception{
        processor = Groups.build.find(b -> {
            try{ return directorType.isInstance(b.getClass().getField("script").get(b)); }
            catch(Exception ignored){ return false; }
        });
        check(processor != null, "sector processor not installed");
        director = processor.getClass().getField("script").get(processor);
    }
    static Unit spawn(UnitType type, Team team, float x, float y){
        Unit unit = type.create(team); unit.set(x, y); unit.add(); return unit;
    }
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team : new Team[]{Team.sharded, Team.crux, Team.green}){
            team.data().tree().clear();
            for(Unit unit : Groups.unit) if(unit.team == team) team.data().tree().insert(unit);
        }
    }
    public static void main(String[] args) throws Exception{
        fixture = java.util.Arrays.asList(args).contains("--fixture");
        try{ run(); System.exit(0); }
        catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Fi data = new Fi(Files.createTempDirectory("cryon-desolate-check-").toFile());
        Core.settings.setDataDirectory(data);
        Core.bundle = I18NBundle.createBundle(new Fi("bundles/bundle"));
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlanuch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Core.settings.setJson(mindustry.io.JsonIO.json);
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        var mod = Vars.mods.locateMod("cryon");
        check(mod != null && !mod.hasContentErrors(), "packaged content errors");
        ClassLoader loader = mod.main.getClass().getClassLoader();
        directorType = loader.loadClass("cryon.Script.DesolatePlainScript");
        directorType.getMethod("install").invoke(null);
        Vars.logic = new Logic(); Vars.logic.reset();
        if(fixture){
            Vars.world.loadGenerator(300, 300, tiles -> {
                tiles.fill();
                for(var tile : tiles) tile.setFloor(Blocks.stone.asFloor());
                tiles.get(30, 30).setBlock(Blocks.coreShard, Team.sharded);
                tiles.get(150, 270).setOverlay(Blocks.spawn);
            });
            Vars.state.rules.spawns = arc.struct.Seq.with(new SpawnGroup(UnitTypes.flare),
                new SpawnGroup(Vars.content.unit("cryon-eon")));
        }else{
            SaveIO.load(new Fi("maps/cryon-desolate-plain.msav"));
        }
        SaveIO.write(data.child("baseline.msav"));
        SectorPreset preset = Vars.content.getByName(ContentType.sector, "cryon-desolate-plain");
        check(preset != null, "missing sector preset");
        Vars.state.rules.sector = preset.sector;
        Vars.state.rules.winWave = 100;
        Vars.state.set(mindustry.core.GameState.State.playing);
        int buildingsBefore = Groups.build.size();
        Events.fire(new PlayEvent());
        Events.fire(new WorldLoadEvent());
        Events.fire(new SaveLoadEvent(false));
        check(Groups.build.size() == buildingsBefore && Vars.state.rules.winWave == 100
            && !Vars.state.rules.tags.containsKey("cryon-desolate-director"), "unconfigured map was automatically modified");
        mindustry.world.Tile place = null;
        for(var tile : Vars.world.tiles){
            if(tile.block() == Blocks.air && tile.overlay() != Blocks.spawn && !tile.floor().isDeep()){ place = tile; break; }
        }
        check(place != null, "no empty test tile");
        place.setBlock(Vars.content.block("cryon-java-processor"), Vars.state.rules.waveTeam);
        place.build.getClass().getMethod("setScript", String.class).invoke(place.build, "desolate_plain");
        locate();
        Building first = processor;
        Events.fire(new PlayEvent()); locate();
        check(first == processor && Groups.build.size() == buildingsBefore + 1, "manual processor duplicated");
        check(Vars.state.rules.winWave == 0, "fleet victory gate absent");
        check(!Vars.state.rules.spawns.contains(g -> g.type.name.matches("cryon-(roche|threshold|eon)")), "boss still in waves");
        check(!Vars.state.rules.spawns.contains(g -> g.end > 98), "ordinary waves continue past final battle");
        for(Unit unit : Groups.unit.copy()) unit.remove();
        Vars.state.wave = 20; tick();
        check(!bool("cleansingStarted"), "nuclear cleansing started before wave 20 ended");
        Unit blocker = spawn(UnitTypes.flare, Team.crux, 200, 200);
        Vars.state.wave = 21; tick();
        check(!bool("cleansingStarted"), "wave 20 enemies still alive");
        Vars.state.wave = 22; tick();
        check(!bool("cleansingStarted") && !bool("running"), "nuclear cleansing remains enabled");
        check((int)directorType.getMethod("launchSalvo").invoke(director) == 0, "nuclear salvo can still launch");
        // Simulate an older save with an already committed strike and an enabled schedule.
        var strikeType = loader.loadClass("cryon.Script.NukeStrikeScript");
        Object strike = strikeType.getConstructor().newInstance();
        strikeType.getMethod("attach", processor.getClass()).invoke(strike, processor);
        strikeType.getField("phase").setInt(strike, 3);
        ((arc.struct.Seq)directorType.getField("strikes").get(director)).add(strike);
        directorType.getField("running").setBoolean(director, true);
        directorType.getField("cleansingStarted").setBoolean(director, true);
        Fi oldNuclear = data.child("old-nuclear.msav");
        SaveIO.write(oldNuclear); SaveIO.load(oldNuclear); locate();
        check(!bool("running") && !bool("cleansingStarted")
            && ((arc.struct.Seq)directorType.getField("strikes").get(director)).isEmpty(), "old nuclear save remains armed");
        Vars.state.wave = 100; tick();
        check(number("phase") == 0, "cinematic started before regular enemies cleared");
        for(Unit unit : Groups.unit.copy()) if(unit.team == Team.crux) unit.remove();
        tick();
        check(number("phase") == 1 && !Vars.state.rules.waveTimer, "cinematic did not start");
        advance(14);
        check(fleetCount() == 21 && Groups.unit.count(u -> u.type.name.equals("cryon-eon")) == 1, "wrong flagship count");
        for(String name : new String[]{"hydra", "eternal", "syrinx", "lagrange", "veritas"}){
            check(Groups.unit.count(u -> u.type.name.equals("cryon-" + name)) == 4, "wrong T5 escort count: " + name);
        }
        check(!Groups.unit.contains(u -> u.type.name.matches("cryon-(roche|threshold|eon-true)")), "old fleet/stronger Eon remains");
        float offset = (float)directorType.getMethod("entryOffset").invoke(director);
        check(offset > 0f, "fleet has no approach movement");
        advance(195);
        check((float)directorType.getMethod("entryOffset").invoke(director) < offset, "fleet did not advance toward formation");
        for(int i = 0; i < 21; i++){
            Unit unit = (Unit)directorType.getMethod("fleetUnit", int.class).invoke(director, i);
            arc.math.geom.Vec2 position = (arc.math.geom.Vec2)directorType.getMethod("entryPosition", int.class).invoke(director, i);
            check(unit.dst(position) < 0.1f, "formation displaced");
            check(unit.x > 0 && unit.y > 0 && unit.x < Vars.world.unitWidth() && unit.y < Vars.world.unitHeight(), "fleet outside map");
        }
        Fi save = data.child("intro.msav");
        SaveIO.write(save); SaveIO.load(save); locate();
        check(number("phase") == 1 && fleetCount() == 21 && !bool("cleansingStarted"), "cinematic save state lost");
        advance(150);
        check(number("phase") == 2 && fleetCount() == 21, "cinematic duplicated or failed to release fleet");
        for(int i = 0; i < 21; i++){
            Unit unit = (Unit)directorType.getMethod("fleetUnit", int.class).invoke(director, i);
            arc.math.geom.Vec2 target = (arc.math.geom.Vec2)directorType.getMethod("formation", int.class).invoke(director, i);
            check(unit.dst(target) < 0.1f, "fleet did not settle at its final position");
        }
        for(Unit unit : Groups.unit.copy()) if(unit.team == Team.crux) unit.remove();
        // Custom-map win gate follows the same final clear without touching campaign progression.
        Vars.state.rules.sector = null;
        tick();
        check(number("phase") == 3 && Vars.state.rules.winWave == 100 && !bool("running"), "victory/nuclear shutdown failed");
        SaveIO.write(save); SaveIO.load(save); locate();
        check(number("phase") == 3 && Vars.state.rules.winWave == 100, "completed save became locked");

        // Replace an in-progress legacy eight-ship roster exactly once after loading.
        Vars.state.rules.tags.remove("cryon-desolate-fleet-roster-2");
        directorType.getField("phase").setInt(director, 2);
        directorType.getField("spawnedMask").setInt(director, 255);
        Unit legacy = spawn(Vars.content.unit("cryon-roche"), Team.crux, 800, 800); legacy.flag = 840100d;
        Unit legacyEon = spawn(Vars.content.unit("cryon-eon"), Team.crux, 900, 800); legacyEon.flag = 840106d;
        SaveIO.write(save); SaveIO.load(save); locate(); tick();
        check(number("phase") == 1 && fleetCount() == 0, "legacy fleet was not reset safely");
        advance(14);
        check(fleetCount() == 21 && Groups.unit.count(u -> u.type.name.equals("cryon-eon")) == 1,
            "legacy fleet migration produced duplicates or the wrong boss count");

        // Isolate drain from the pulse and verify actual enemy damage, friendly health and healing.
        for(Unit unit : Groups.unit.copy()) unit.remove();
        Vars.state.rules.tags.put("cryon-allied-teams", Integer.toString(Team.green.id));
        Unit roche = spawn(Vars.content.unit("cryon-roche"), Team.sharded, 1000, 1000);
        Unit friend = spawn(UnitTypes.toxopid, Team.sharded, 1001, 1000);
        Unit ally = spawn(UnitTypes.toxopid, Team.green, 1002, 1000);
        Unit enemy = spawn(UnitTypes.toxopid, Team.crux, 1010, 1000);
        Ability ability = java.util.Arrays.stream(roche.abilities)
            .filter(a -> a.getClass().getSimpleName().equals("RocheFieldAbility")).findFirst().orElseThrow();
        ability.getClass().getField("reload").setFloat(ability, Float.MAX_VALUE);
        ability.getClass().getField("drainReload").setFloat(ability, 1f);
        roche.health = roche.maxHealth / 2f;
        index();
        float before = roche.health, friendBefore = friend.health, allyBefore = ally.health, enemyBefore = enemy.health;
        Time.delta = 1f; ability.update(roche);
        check(friend.health == friendBefore && ally.health == allyBefore, "drain attacked same-team/allied units");
        check(enemy.health < enemyBefore && roche.health > before, "drain did not damage enemy and heal Roche");
        check(Math.abs((roche.health - before) - (enemyBefore - enemy.health)) < 0.1f, "healing differs from actual damage");
        enemy.remove(); index(); before = roche.health;
        ability.update(roche);
        check(roche.health == before && friend.health == friendBefore && ally.health == allyBefore, "no-enemy drain used an ally");
        System.out.println("DESOLATE_CHECK_PASS: unconfigured map unchanged, manual processor, wave boundaries, nuclear removal/legacy strike cleanup, one-Eon/20-T5 formation, cinematic save/load, legacy fleet migration, victory/save recovery, enemy-only drain and allied safety");
    }
}
