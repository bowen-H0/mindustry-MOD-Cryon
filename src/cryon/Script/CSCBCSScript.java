package cryon.Script;

import arc.Core;
import arc.Events;
import arc.graphics.Color;
import arc.math.Mathf;
import arc.math.geom.Point2;
import arc.math.geom.Vec2;
import arc.scene.ui.TextField;
import arc.scene.ui.TextArea;
import arc.scene.ui.layout.Table;
import arc.struct.*;
import arc.util.Strings;
import arc.util.io.*;
import arc.util.serialization.Json;
import cryon.Features.MapAlliances;
import cryon.Features.ExtinctionStrike;
import cryon.Features.ReinforcementArrival;
import cryon.Features.ReinforcementCaps;
import cryon.Type.SpaceJumpAbility;
import cryon.UI.RadioDialogue;
import mindustry.content.Fx;
import mindustry.content.StatusEffects;
import mindustry.entities.Units;
import mindustry.game.EventType.UnitCreateEvent;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.type.UnitType;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

import static mindustry.Vars.*;

/** Configurable encounter director plus the existing, elected core command/maintenance service. */
public class CSCBCSScript extends CoreCommandScript{
    public static final String id = "cscbcs", configPrefix = "cscbcs:";
    public static final int enemy = -1, player = -2, inherit = -3;
    private static final int perUpdate = 6, candidateBudget = 256;
    private static final String[] triggerTypes = {"time", "wave", "cores", "core-health", "units-at-most", "units-at-least", "tag", "event"};
    private static final String[] triggerLabels = {"经过时间 ≥ 秒", "波次 ≥", "核心数量 ≤", "最低核心血量 ≤ %", "单位数量 ≤", "单位数量 ≥", "地图标签为 true", "指定事件完成次数 ≥"};
    private static final Seq<Point2> sites = new Seq<>();
    private static mindustry.game.Rules cachedRules;
    private static float cachedTime = Float.NaN;
    private static CSCBCSScript cachedDirector;
    private Config settings = new Config();
    private final ObjectMap<String, Progress> progress = new ObjectMap<>();
    private float elapsed, extinctionRemaining = -1f;
    private int extinctionNotice = Integer.MAX_VALUE;
    private boolean blockadeNotified, extinct, alliancesApplied;
    private float noticeScan;
    private int candidates;
    private final Seq<Speech> speeches = new Seq<>();

    public static class Config{
        public Seq<Window> blockades = new Seq<>();
        public boolean extinction;
        public float extinctionSeconds = 600f;
        public int extinctionTeam = enemy;
        public int[] enemyAllies = {};
        public int nextEventId = 1;
        public Seq<Reinforcement> reinforcements = new Seq<>();
    }
    public static class Window{
        public float start = 0f, end = 300f;
    }
    public static class Condition{
        public String type = "time", key = "";
        public float value = 60f;
        public int team = enemy;
    }
    public static class Roster{
        public String unit = "dagger";
        public int count = 1, team = inherit;
        public Roster(){}
        public Roster(String unit, int count){ this.unit = unit; this.count = count; }
    }
    public static class Reinforcement{
        public String id = "event-1", name = "增援", kind = "standard";
        public int team = enemy, x = -1, y = -1, repeat = 1;
        public float delay = 20f, interval = 120f;
        public boolean all = true, ignoreUnitCap;
        public Seq<Condition> conditions = Seq.with(new Condition());
        public Seq<Roster> units = Seq.with(new Roster());
        public Seq<SpeechLine> dialogue = new Seq<>();
    }
    public static class SpeechLine{
        public String text = "", speaker = "", unit = "";
        public boolean warning, followEventTeam = true, encrypted;
        public int team = enemy;
        public float hold = 1f;
    }
    private static class Speech{
        String event;
        int line, page;
        float elapsed;
        boolean sent;
        Speech(){}
        Speech(String event, int line){ this.event = event; this.line = line; }
    }
    private static class Progress{
        int completed, cursor;
        float nextAt, countdown;
        boolean pending, warned;
        final ObjectIntMap<String> produced = new ObjectIntMap<>();
    }

    private static Json codec(){
        Json json = new Json();
        json.setTypeName(null);
        json.setUsePrototypes(false);
        json.setElementType(Config.class, "blockades", Window.class);
        json.setElementType(Config.class, "reinforcements", Reinforcement.class);
        json.setElementType(Reinforcement.class, "conditions", Condition.class);
        json.setElementType(Reinforcement.class, "units", Roster.class);
        json.setElementType(Reinforcement.class, "dialogue", SpeechLine.class);
        return json;
    }
    private static void finite(float value, float min, float max){
        if(!Float.isFinite(value) || value < min || value > max) throw new IllegalArgumentException("数值超出范围");
    }
    private static boolean validTeam(int id){ return id == enemy || id == player || id > 0 && id < 256; }
    private static Config parse(String source){
        if(source == null || source.length() > 32768 || source.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 60000)
            throw new IllegalArgumentException("配置过长");
        Config config = codec().fromJson(Config.class, source);
        if(config == null || config.blockades == null || config.reinforcements == null || config.enemyAllies == null
                || config.blockades.size > 32 || config.reinforcements.size > 48 || config.enemyAllies.length > 32
                || !validTeam(config.extinctionTeam) || config.nextEventId < 1 || config.nextEventId > 1000000)
            throw new IllegalArgumentException("配置无效");
        finite(config.extinctionSeconds, 30f, 86400f);
        for(Window window : config.blockades){
            finite(window.start, 0f, 604800f); finite(window.end, window.start + 1f, 604801f);
        }
        for(int ally : config.enemyAllies) if(ally <= 0 || ally >= 256) throw new IllegalArgumentException("敌盟队伍无效");
        ObjectSet<String> ids = new ObjectSet<>();
        for(Reinforcement event : config.reinforcements){
            if(event.id == null || event.id.isEmpty() || event.id.length() > 48 || !ids.add(event.id)
                    || event.name == null || event.name.length() > 80 || !validTeam(event.team)
                    || !Seq.with("standard", "blitz", "major").contains(event.kind)
                    || event.conditions == null || event.conditions.isEmpty() || event.conditions.size > 16
                    || event.units == null || event.units.isEmpty() || event.units.size > 32
                    || event.dialogue == null || event.dialogue.size > 8
                    || event.repeat < 1 || event.repeat > 100 || event.x < -1 || event.y < -1
                    || event.x > 32767 || event.y > 32767) throw new IllegalArgumentException("增援事件配置无效");
            finite(event.delay, 0f, 86400f); finite(event.interval, 1f, 86400f);
            int total = 0; ObjectSet<String> types = new ObjectSet<>();
            for(Roster entry : event.units){
                UnitType type = content.unit(entry.unit);
                if(!InitialUnitsScript.selectable(type) || entry.team != inherit && !validTeam(entry.team)
                        || entry.count < 1 || entry.count > 1000)
                    throw new IllegalArgumentException("增援单位配置无效");
                if(!types.add(rosterKey(event, entry))) throw new IllegalArgumentException("同一单位、同一阵营请合并数量");
                total += entry.count;
            }
            if(total > 1000) throw new IllegalArgumentException("每次增援最多1000个单位");
            for(SpeechLine line : event.dialogue){
                if(line.text == null || line.text.trim().isEmpty() || line.text.length() > 2048
                        || line.speaker == null || line.speaker.length() > 120 || line.unit == null
                        || !line.unit.isEmpty() && !InitialUnitsScript.selectable(content.unit(line.unit))
                        || !validTeam(line.team)) throw new IllegalArgumentException("增援对话配置无效");
                finite(line.hold, 0f, 60f);
            }
            for(Condition condition : event.conditions){
                if(condition.type == null || !Seq.with(triggerTypes).contains(condition.type)
                        || condition.key == null || condition.key.length() > 128 || !validTeam(condition.team))
                    throw new IllegalArgumentException("触发条件无效");
                finite(condition.value, 0f, 1000000f);
                if(condition.type.equals("core-health")) finite(condition.value, 0f, 100f);
                if((condition.type.equals("tag") || condition.type.equals("event")) && condition.key.isEmpty())
                    throw new IllegalArgumentException("请填写标签或事件编号");
            }
        }
        return config;
    }
    public static boolean validConfiguration(String source){
        try{ parse(source); return true; }catch(RuntimeException error){ return false; }
    }
    public String configuration(){ return codec().toJson(settings); }
    public void configure(String source){
        Config next = parse(source);
        for(int ally : settings.enemyAllies){
            if(!contains(next.enemyAllies, ally)) MapAlliances.setEnemyAlly(state.rules, Team.get(ally), false);
        }
        settings = next; alliancesApplied = false;
        if(state.isEditor()){
            for(int ally : settings.enemyAllies) MapAlliances.setEnemyAlly(state.rules, Team.get(ally), true);
        }
        cachedTime = Float.NaN;
        if(!settings.extinction && extinctionRemaining >= 0f){
            extinctionRemaining = -1f;
            if(!state.isEditor()) announce("灭绝解除。");
        }
        Seq<String> obsolete = new Seq<>();
        for(String key : progress.keys()) if(!settings.reinforcements.contains(e -> e.id.equals(key))) obsolete.add(key);
        for(String key : obsolete) progress.remove(key);
        for(Reinforcement event : settings.reinforcements){
            Progress run = progress.get(event.id);
            if(run == null) continue;
            Seq<String> unused = new Seq<>();
            for(String key : run.produced.keys()) if(!event.units.contains(entry -> rosterKey(event, entry).equals(key))) unused.add(key);
            for(String key : unused) run.produced.remove(key, 0);
        }
    }
    private static boolean contains(int[] array, int item){ for(int value : array) if(value == item) return true; return false; }

    @Override protected void init(){ cachedTime = Float.NaN; }

    public static CSCBCSScript current(){
        if(state == null) return null;
        if(cachedRules == state.rules && cachedTime == arc.util.Time.time
                && (cachedDirector == null || cachedDirector.build != null && cachedDirector.build.isValid()
                    && cachedDirector.build.enabled && cachedDirector.build.script == cachedDirector
                    && cachedDirector.build.scriptRunning())) return cachedDirector;
        cachedRules = state.rules; cachedTime = arc.util.Time.time; cachedDirector = null;
        for(Building other : Groups.build){
            if(other instanceof cryon.Type.JavaProcessor.JavaProcessorBuild processor && processor.enabled && processor.scriptRunning()
                    && processor.isValid() && processor.script instanceof CSCBCSScript script
                    && (cachedDirector == null || processor.pos() < cachedDirector.build.pos())) cachedDirector = script;
        }
        return cachedDirector;
    }
    public boolean directorActive(){ return current() == this; }
    public boolean blockadeActive(){
        if(!state.isCampaign()) return false;
        for(Window window : settings.blockades) if(elapsed >= window.start && elapsed < window.end) return true;
        return false;
    }
    private float blockadeRemaining(){
        float end = elapsed;
        for(Window window : settings.blockades) if(elapsed >= window.start && elapsed < window.end) end = Math.max(end, window.end);
        boolean extended;
        do{
            extended = false;
            for(Window window : settings.blockades) if(window.start <= end && window.end > end){
                end = window.end; extended = true;
            }
        }while(extended);
        return Math.max(0f, end - elapsed);
    }
    private static Team resolve(int team){ return team == enemy ? state.rules.waveTeam : team == player ? state.rules.defaultTeam : Team.get(team); }
    private static Team rosterTeam(Reinforcement event, Roster entry){ return resolve(entry.team == inherit ? event.team : entry.team); }
    private static String rosterKey(Reinforcement event, Roster entry){ return entry.unit + "@" + rosterTeam(event, entry).id; }
    private int coreCount(int id){
        Team anchor = resolve(id); int result = 0;
        for(var data : MapAlliances.activeTeams()) if(MapAlliances.allied(anchor, data.team)) result += data.cores.size;
        return result;
    }
    private boolean condition(Condition condition){
        Team anchor = resolve(condition.team);
        switch(condition.type){
            case "time": return elapsed >= condition.value;
            case "wave": return state.wave >= condition.value;
            case "cores": return coreCount(condition.team) <= condition.value;
            case "core-health":
                for(var data : MapAlliances.activeTeams()) if(MapAlliances.allied(anchor, data.team))
                    for(CoreBuild core : data.cores) if(core.healthf() * 100f <= condition.value) return true;
                return false;
            case "units-at-most": return Groups.unit.count(u -> !u.dead && MapAlliances.allied(anchor, u.team)) <= condition.value;
            case "units-at-least": return Groups.unit.count(u -> !u.dead && MapAlliances.allied(anchor, u.team)) >= condition.value;
            case "tag": return state.rules.tags.getBool(condition.key);
            case "event":
                Progress other = progress.get(condition.key);
                return other != null && other.completed >= condition.value;
            default: return false;
        }
    }
    private boolean triggered(Reinforcement event){
        for(Condition condition : event.conditions){
            boolean match = condition(condition);
            if(event.all && !match) return false;
            if(!event.all && match) return true;
        }
        return event.all;
    }
    private void announce(String message){
        String text = "[accent]指挥[]：" + message;
        if(net.server()){ Call.infoToast(text, 7f); Call.sendMessage(text); }
        if(!headless && ui != null){ ui.showInfoToast(text, 7f); if(!net.server()) ui.chatfrag.addMessage(text); }
    }

    @Override public void update(){
        super.update();
        if(net.client() || !state.isGame() || state.isEditor() || state.isPaused() || state.gameOver || !directorActive() || extinct) return;
        float seconds = delta() / 60f;
        elapsed += seconds;
        updateSpeech(seconds);
        if(!alliancesApplied){
            for(int ally : settings.enemyAllies) MapAlliances.setEnemyAlly(state.rules, Team.get(ally), true);
            alliancesApplied = true;
            if(net.server()) Call.setRules(state.rules);
        }
        boolean blocked = blockadeActive();
        if(blocked != blockadeNotified){
            blockadeNotified = blocked;
            announce(blocked ? "轨道封锁，剩余" + Mathf.ceil(blockadeRemaining()) + "秒。" : "轨道封锁解除。");
        }
        if(settings.extinction){
            int cores = coreCount(settings.extinctionTeam);
            if(extinctionRemaining < 0f && cores == 1){
                extinctionRemaining = settings.extinctionSeconds;
                extinctionNotice = Integer.MAX_VALUE;
                announce("灭绝倒计时" + Math.round(extinctionRemaining) + "秒，摧毁最后核心可解除。");
            }
            if(extinctionRemaining >= 0f){
                if(cores == 0){
                    extinctionRemaining = -1f;
                    announce("最后核心已摧毁，灭绝解除。");
                }else{
                    extinctionRemaining = Math.max(0f, extinctionRemaining - seconds);
                    int remaining = Mathf.ceil(extinctionRemaining);
                    int bucket = remaining > 60 ? Mathf.ceil(remaining / 60f) + 20
                            : remaining > 10 ? Mathf.ceil(remaining / 10f) + 10 : remaining;
                    if(bucket != extinctionNotice){
                        if(extinctionNotice != Integer.MAX_VALUE) announce("灭绝倒计时：" + remaining + "秒。");
                        extinctionNotice = bucket;
                    }
                    if(extinctionRemaining <= 0f){ detonate(); return; }
                }
            }
        }
        int budget = perUpdate; candidates = candidateBudget;
        for(Reinforcement event : settings.reinforcements){
            Progress run = progress.get(event.id, Progress::new);
            if(run.completed >= event.repeat) continue;
            if(!run.pending && elapsed >= run.nextAt && triggered(event)){
                run.pending = true; run.countdown = event.delay; run.cursor = 0; run.produced.clear(); run.warned = false;
                announce(reinforcementLabel(event) + "将在" + Math.round(event.delay) + "秒后抵达。");
                queueSpeech(event, true);
            }
            if(!run.pending) continue;
            run.countdown = Math.max(0f, run.countdown - seconds);
            if(run.countdown > 0f) continue;
            int before = produced(run);
            budget -= spawn(event, run, budget);
            if(complete(event, run)){
                run.completed++; run.pending = false; run.nextAt = elapsed + event.interval;
                announce(reinforcementLabel(event) + "已抵达。");
                queueSpeech(event, false);
            }else if(before == produced(run) && !run.warned && budget > 0 && candidates > 0){
                run.warned = true;
                announce(reinforcementLabel(event) + "暂缓。");
            }
        }
        noticeScan += seconds;
        if(noticeScan >= 1f){
            noticeScan = 0f;
            if(extinctionRemaining >= 0f || blocked){
                String status = (blocked ? "轨道封锁 " + Mathf.ceil(blockadeRemaining()) + " 秒  " : "")
                        + (extinctionRemaining >= 0f ? "灭绝倒计时 " + Mathf.ceil(extinctionRemaining) + " 秒" : "");
                if(net.server()) Call.infoPopup("指挥：" + status, 1.2f, arc.util.Align.top, 70, 0, 0, 0);
                if(!headless && ui != null) ui.showInfoPopup("指挥：" + status, "cryon-cscbcs", 1.2f, arc.util.Align.top, 70, 0, 0, 0);
            }
        }
    }
    private static String kindName(String kind){ return kind.equals("blitz") ? "闪击增援" : kind.equals("major") ? "大型舰队增援" : "常规增援"; }
    private String reinforcementLabel(Reinforcement event){
        boolean friendly = false, hostile = false;
        for(Roster entry : event.units){
            if(MapAlliances.allied(rosterTeam(event, entry), state.rules.defaultTeam)) friendly = true;
            else hostile = true;
        }
        return (friendly && hostile ? "" : friendly ? "我方" : "敌方")
                + (event.kind.equals("blitz") ? "闪击增援" : event.kind.equals("major") ? "舰队增援" : "增援");
    }
    private void queueSpeech(Reinforcement event, boolean warning){
        for(int i = 0; i < event.dialogue.size; i++){
            if(event.dialogue.get(i).warning == warning && speeches.size < 512) speeches.add(new Speech(event.id, i));
        }
    }
    private void updateSpeech(float seconds){
        while(!speeches.isEmpty()){
            Speech speech = speeches.first();
            Reinforcement event = settings.reinforcements.find(e -> e.id.equals(speech.event));
            if(event == null || speech.line < 0 || speech.line >= event.dialogue.size){ speeches.remove(0); continue; }
            SpeechLine line = event.dialogue.get(speech.line);
            Seq<String> pages = RadioDialogue.splitSentences(line.text);
            if(speech.page >= pages.size){ speeches.remove(0); continue; }
            String text = pages.get(speech.page);
            float hold = speech.page == pages.size - 1 ? line.hold : 0f;
            float duration = RadioDialogue.pageDuration(text, hold);
            if(!speech.sent){
                Team team = resolve(line.followEventTeam ? event.team : line.team);
                UnitType portrait = line.unit.isEmpty() ? null : content.unit(line.unit);
                String speaker = line.speaker.isEmpty() ? portrait == null ? team.localized() : portrait.localizedName : line.speaker;
                String key = line.speaker.isEmpty() && portrait != null ? "unit." + portrait.name + ".name" : "";
                RadioDialogue.broadcastPage(team, speaker, text, line.encrypted ? RadioDialogue.Mode.encrypted : RadioDialogue.Mode.normal,
                        hold, speech.elapsed, "", key, duration, portrait);
                speech.sent = true;
            }
            speech.elapsed += seconds;
            if(speech.elapsed >= duration){ speech.page++; speech.elapsed = 0f; speech.sent = false; }
            return;
        }
    }
    private static int produced(Progress run){ int total = 0; for(var entry : run.produced) total += entry.value; return total; }
    private static boolean complete(Reinforcement event, Progress run){
        for(Roster entry : event.units) if(run.produced.get(rosterKey(event, entry), 0) < entry.count) return false;
        return true;
    }
    private Tile origin(Reinforcement event, Team team){
        if(event.x >= 0 && event.y >= 0) return world.tile(event.x, event.y);
        CoreBuild core = team.core();
        if(core != null) return core.tile;
        CoreBuild allied = null;
        for(var data : MapAlliances.activeTeams()) if(MapAlliances.allied(team, data.team)){
            for(CoreBuild candidate : data.cores) if(allied == null || candidate.dst2(build) < allied.dst2(build)) allied = candidate;
        }
        if(allied != null) return allied.tile;
        Tile spawn = spawner.getFirstSpawn();
        return spawn != null ? spawn : build.tile;
    }
    private static void prepareSites(){
        if(!sites.isEmpty()) return;
        for(int x = -48; x <= 48; x++) for(int y = -48; y <= 48; y++)
            if(x * x + y * y <= 48 * 48) sites.add(new Point2(x, y));
        sites.sort(p -> (float)(p.x * p.x + p.y * p.y));
    }
    private int spawn(Reinforcement event, Progress run, int budget){
        if(budget <= 0 || candidates <= 0) return 0;
        prepareSites();
        int total = 0;
        for(Roster entry : event.units){
            Team team = rosterTeam(event, entry); Tile origin = origin(event, team);
            if(origin == null) continue;
            String key = rosterKey(event, entry);
            UnitType type = content.unit(entry.unit);
            if(type == null || !type.supportsEnv(state.rules.env)) continue;
            // Extra hostile factions (e.g. Norma) need no core or production capacity to arrive.
            boolean bypassCap = event.ignoreUnitCap || !MapAlliances.allied(team, state.rules.defaultTeam);
            Unit probe = null;
            while(run.produced.get(key, 0) < entry.count && total < budget && candidates > 0){
                if(!bypassCap && !Units.canCreate(team, type)) break;
                if(probe == null) probe = type.create(team);
                Tile found = null;
                int scanned = 0;
                while(scanned++ < sites.size && candidates-- > 0){
                    Point2 offset = sites.get(Mathf.mod(run.cursor, sites.size));
                    run.cursor = Mathf.mod(run.cursor + 1, sites.size);
                    Tile candidate = world.tile(origin.x + offset.x, origin.y + offset.y);
                    if(candidate != null && InitialUnitsScript.clear(probe, candidate)){ found = candidate; break; }
                }
                if(found == null) break;
                Unit unit = ReinforcementCaps.spawn(type, team, found.worldx(), found.worldy(), bypassCap);
                if(unit == null || unit.dead || !unit.isAdded()) break;
                Units.notifyUnitSpawn(unit); Events.fire(new UnitCreateEvent(unit, build));
                if(event.kind.equals("blitz")) unit.apply(StatusEffects.overclock, 1200f);
                if(event.kind.equals("major")){
                    unit.apply(StatusEffects.boss, Float.MAX_VALUE);
                    for(var ability : unit.abilities) if(ability instanceof SpaceJumpAbility jump) jump.finish(unit, unit.x, unit.y, unit.rotation);
                }
                if(unit.isCommandable() && !MapAlliances.allied(team, state.rules.defaultTeam) && state.rules.defaultTeam.core() != null){
                    unit.command().commandPosition(new Vec2(state.rules.defaultTeam.core().x, state.rules.defaultTeam.core().y));
                }
                ReinforcementArrival.broadcast(unit);
                run.produced.increment(key, 0, 1); total++;
            }
        }
        return total;
    }
    private void detonate(){
        extinct = true;
        announce("灭绝启动。");
        ExtinctionStrike.launch();
    }

    @Override public void write(Writes out){
        super.write(out);
        out.b(3); out.str(configuration()); out.f(elapsed); out.f(extinctionRemaining);
        out.i(extinctionNotice); out.bool(blockadeNotified); out.bool(extinct); out.i(progress.size);
        for(var entry : progress){
            Progress run = entry.value;
            out.str(entry.key); out.i(run.completed); out.i(run.cursor); out.f(run.nextAt); out.f(run.countdown);
            out.bool(run.pending); out.bool(run.warned); out.i(run.produced.size);
            for(var unit : run.produced){ out.str(unit.key); out.i(unit.value); }
        }
        out.i(speeches.size);
        for(Speech speech : speeches){ out.str(speech.event); out.i(speech.line); out.i(speech.page); out.f(speech.elapsed); }
    }
    @Override public void read(Reads in){
        super.read(in);
        int version = in.ub();
        if(version < 1 || version > 3) throw new IllegalArgumentException("Unsupported CSCBCS state");
        settings = parse(in.str()); elapsed = in.f(); extinctionRemaining = in.f(); extinctionNotice = in.i();
        if(!net.client()) for(int ally : settings.enemyAllies) MapAlliances.setEnemyAlly(state.rules, Team.get(ally), true);
        ReinforcementCaps.prepareRestore();
        // Legacy saves predate the admission ledger but may already contain over-cap armies.
        for(Reinforcement event : settings.reinforcements) for(Roster entry : event.units){
            Team team = rosterTeam(event, entry);
            if(event.ignoreUnitCap || !MapAlliances.allied(team, state.rules.defaultTeam)) ReinforcementCaps.protectRestore(team);
        }
        blockadeNotified = in.bool(); extinct = in.bool();
        int count = in.i(); if(count < 0 || count > 48) throw new IllegalArgumentException("Invalid event progress");
        progress.clear();
        for(int i = 0; i < count; i++){
            String name = in.str(); Progress run = new Progress();
            run.completed = in.i(); run.cursor = in.i(); run.nextAt = in.f(); run.countdown = in.f();
            run.pending = in.bool(); run.warned = in.bool(); int units = in.i();
            if(units < 0 || units > 32) throw new IllegalArgumentException("Invalid roster progress");
            Reinforcement event = settings.reinforcements.find(e -> e.id.equals(name));
            for(int u = 0; u < units; u++){
                String key = in.str(); int produced = in.i();
                if(version < 3 && event != null) key += "@" + resolve(event.team).id;
                run.produced.put(key, produced);
            }
            progress.put(name, run);
        }
        speeches.clear();
        if(version >= 2){
            int queued = in.i();
            if(queued < 0 || queued > 512) throw new IllegalArgumentException("Invalid dialogue queue");
            for(int i = 0; i < queued; i++){
                Speech speech = new Speech(in.str(), in.i());
                speech.page = in.i(); speech.elapsed = in.f();
                if(speech.page < 0 || !Float.isFinite(speech.elapsed) || speech.elapsed < 0f)
                    throw new IllegalArgumentException("Invalid dialogue progress");
                speeches.add(speech);
            }
        }
        alliancesApplied = false;
    }

    @Override public void buildUI(Table table){
        super.buildUI(table);
        table.row(); table.button("配置 CSCBCS", this::showSettings).width(300f).height(46f);
        table.row(); table.label(() -> "运行 " + Strings.fixed(elapsed, 1) + " 秒 · 增援事件 " + settings.reinforcements.size
                + (blockadeActive() ? " · 轨道封锁中" : "")
                + (extinctionRemaining >= 0f ? " · 灭绝 " + Mathf.ceil(extinctionRemaining) + " 秒" : "")).width(300f).wrap();
    }

    // Configuration dialogs edit a detached draft. Only Apply sends one validated network config.
    private void showSettings(){
        Config draft = parse(configuration());
        BaseDialog dialog = new BaseDialog("CSCBCS · 战场指挥与事件");
        Table list = new Table().top();
        Seq<TextField> fields = new Seq<>();
        Runnable[] rebuild = {null};
        rebuild[0] = () -> {
            list.clearChildren(); fields.clear();
            list.add("继承核心指挥与维护。时间均以脚本开始运行后的游戏秒数计算。\n全图仅由位置最靠前的启用 CSCBCS 执行事件，其他处理器仍可指挥自己的队伍。").width(640f).wrap().colspan(4).row();
            list.check("开启灭绝：监视队伍只剩最后核心时启动全图核爆倒计时", draft.extinction, value -> draft.extinction = value).colspan(4).left().row();
            list.add("灭绝等待（秒）"); number(list, draft.extinctionSeconds, 30, 86400, value -> draft.extinctionSeconds = value, fields);
            list.button(teamLabel(draft.extinctionTeam), () -> chooseTeam(value -> { draft.extinctionTeam = value; rebuild[0].run(); })).colspan(2).row();
            list.add("轨道封锁时段（仅战役）：停止物资接收及单位发射/接收，保留待运货物。").width(640f).wrap().colspan(4).padTop(12f).row();
            for(Window window : draft.blockades.copy()){
                list.add("开始 / 结束 秒");
                number(list, window.start, 0, 604800, value -> window.start = value, fields);
                number(list, window.end, 1, 604801, value -> window.end = value, fields);
                list.button("删除", () -> { draft.blockades.remove(window, true); rebuild[0].run(); }).row();
            }
            list.button("添加封锁时段", () -> { if(draft.blockades.size < 32) draft.blockades.add(new Window()); rebuild[0].run(); }).colspan(4).row();
            list.add("敌人的盟友（与主敌队互不攻击，与玩家联盟互斥）").colspan(4).padTop(12f).row();
            list.button("选择敌盟队伍", () -> chooseEnemyAllies(draft)).colspan(4).row();
            list.add("双方增援事件：每个事件可组合条件、预告、重复次数及自定义编队。").width(640f).wrap().colspan(4).padTop(12f).row();
            for(Reinforcement event : draft.reinforcements.copy()){
                list.button(event.name + " · " + teamLabel(event.team) + " · " + kindName(event.kind), () -> editEvent(event)).colspan(3).growX();
                list.button("删除", () -> { draft.reinforcements.remove(event, true); rebuild[0].run(); }).row();
            }
            list.button("添加敌方增援", () -> { addEvent(draft, enemy); rebuild[0].run(); }).colspan(2);
            list.button("添加玩家增援", () -> { addEvent(draft, player); rebuild[0].run(); }).colspan(2).row();
        };
        rebuild[0].run(); dialog.cont.pane(list).grow();
        dialog.buttons.button("取消", dialog::hide);
        dialog.buttons.button("应用", () -> {
            if(fields.contains(field -> !field.isValid())){ ui.showInfo("请修正无效数值。"); return; }
            try{
                String source = codec().toJson(draft); parse(source);
                build.configure(configPrefix + source); dialog.hide();
            }catch(RuntimeException error){ ui.showInfo("配置无效：" + error.getMessage()); }
        });
        dialog.show();
    }
    private static String teamLabel(int id){ return id == inherit ? "跟随批次" : id == enemy ? "主敌队" : id == player ? "玩家队伍" : Team.get(id).localized(); }
    private static void chooseTeam(arc.func.Intc selected){
        chooseTeam(selected, false);
    }
    private static void chooseTeam(arc.func.Intc selected, boolean allowInherit){
        BaseDialog dialog = new BaseDialog("选择队伍");
        dialog.cont.pane(list -> {
            if(allowInherit) list.button("跟随批次", () -> { selected.get(inherit); dialog.hide(); }).width(300f).row();
            for(int id : new int[]{enemy, player}){
                list.button(teamLabel(id), () -> { selected.get(id); dialog.hide(); }).width(300f).row();
            }
            Seq<Team> teams = new Seq<>();
            for(Team team : Team.baseTeams) if(team != Team.derelict) teams.addUnique(team);
            for(var data : state.teams.getActive()) if(data.team != Team.derelict) teams.addUnique(data.team);
            if(state.isEditor() && editor != null) for(var tile : editor.tiles())
                if(tile.team() != Team.derelict) teams.addUnique(tile.team());
            for(Team team : teams) list.button(team.localized(), () -> { selected.get(team.id); dialog.hide(); }).width(300f).row();
        }).grow(); dialog.addCloseButton(); dialog.show();
    }
    private static void number(Table table, float initial, float min, float max, arc.func.Floatc changed, Seq<TextField> fields){
        TextField field = table.field(Strings.fixed(initial, initial == (int)initial ? 0 : 1), value -> {
            try{ float parsed = Float.parseFloat(value); if(Float.isFinite(parsed) && parsed >= min && parsed <= max) changed.get(parsed); }
            catch(NumberFormatException ignored){}
        }).width(110f).get();
        field.setValidator(value -> {
            try{ float parsed = Float.parseFloat(value); return Float.isFinite(parsed) && parsed >= min && parsed <= max; }
            catch(NumberFormatException ignored){ return false; }
        }); fields.add(field);
    }
    private static void addEvent(Config draft, int team){
        if(draft.reinforcements.size >= 48) return;
        Reinforcement event = new Reinforcement();
        while(true){ String id = "event-" + draft.nextEventId++; if(!draft.reinforcements.contains(e -> e.id.equals(id))){ event.id = id; break; } }
        event.name = "增援 " + (draft.reinforcements.size + 1); event.team = team; draft.reinforcements.add(event);
    }
    private static void chooseEnemyAllies(Config draft){
        BaseDialog dialog = new BaseDialog("敌人的盟友");
        IntSet chosen = new IntSet(); for(int id : draft.enemyAllies) chosen.add(id);
        dialog.cont.pane(list -> {
            Seq<Team> teams = new Seq<>();
            for(Team team : Team.baseTeams) teams.addUnique(team);
            for(var data : state.teams.getActive()) teams.addUnique(data.team);
            if(state.isEditor() && editor != null) for(var tile : editor.tiles()) teams.addUnique(tile.team());
            for(int id : draft.enemyAllies) teams.addUnique(Team.get(id));
            for(Team team : teams){
                if(team == Team.derelict || team == state.rules.defaultTeam || team == state.rules.waveTeam
                        || cryon.Features.DisasterFactions.contains(team)) continue;
                list.check(team.localized(), chosen.contains(team.id), value -> { if(value) chosen.add(team.id); else chosen.remove(team.id); }).width(300f).left().row();
            }
        }).grow();
        dialog.buttons.button("完成", () -> {
            arc.struct.IntSeq allies = new arc.struct.IntSeq();
            for(int team = 1; team < 256; team++) if(chosen.contains(team)) allies.add(team);
            allies.sort(); draft.enemyAllies = allies.toArray(); dialog.hide();
        }); dialog.show();
    }
    private void editEvent(Reinforcement event){
        BaseDialog dialog = new BaseDialog("增援事件 · " + event.id);
        Table list = new Table(); Seq<TextField> fields = new Seq<>(); Runnable[] rebuild = {null};
        rebuild[0] = () -> {
            list.clearChildren(); fields.clear();
            list.add("名称"); list.field(event.name, value -> event.name = value).width(320f).colspan(3).row();
            list.add("队伍"); list.button(teamLabel(event.team), () -> chooseTeam(value -> { event.team = value; rebuild[0].run(); })).colspan(3).row();
            for(String kind : new String[]{"standard", "blitz", "major"}) list.button(kindName(kind), () -> {
                event.kind = kind; event.units.clear();
                if(kind.equals("major")) event.units.addAll(new Roster("cryon-roche", 4), new Roster("cryon-threshold", 2), new Roster("cryon-eon", 2));
                else if(kind.equals("blitz")) event.units.addAll(new Roster("flare", 8), new Roster("zenith", 2));
                else event.units.addAll(new Roster("dagger", 8), new Roster("mace", 3));
                rebuild[0].run();
            }).width(155f);
            list.row(); list.add("当前：" + kindName(event.kind) + "。大型舰队使用最终战场同型编队；闪击单位获得20秒超频。").width(570f).wrap().colspan(4).row();
            list.add("预告（秒）"); number(list, event.delay, 0, 86400, value -> event.delay = value, fields);
            list.add("重复次数"); number(list, event.repeat, 1, 100, value -> event.repeat = (int)value, fields); list.row();
            list.add("到达后再等待（秒）"); number(list, event.interval, 1, 86400, value -> event.interval = value, fields);
            list.check("我方增援忽略单位上限", event.ignoreUnitCap, value -> event.ignoreUnitCap = value).colspan(2).row();
            list.add("敌方脚本增援不受核心容量限制；普通工厂仍遵循原有单位上限。").width(570f).wrap().colspan(4).row();
            list.add("出生点格坐标 X/Y（-1自动）").colspan(2);
            number(list, event.x, -1, 32767, value -> event.x = (int)value, fields);
            number(list, event.y, -1, 32767, value -> event.y = (int)value, fields); list.row();
            list.check("必须满足全部条件（取消则满足任意条件）", event.all, value -> event.all = value).colspan(4).left().padTop(10f).row();
            list.add("核心与单位数量条件包含该队盟友；坐标单位为格，出生点附近需有足够空间。").width(570f).wrap().colspan(4).row();
            for(Condition condition : event.conditions.copy()){
                int current = java.util.Arrays.asList(triggerTypes).indexOf(condition.type);
                list.button(triggerLabels[current], () -> {
                    condition.type = triggerTypes[(current + 1) % triggerTypes.length];
                    if(condition.type.equals("tag")) condition.key = "cryon-trigger";
                    if(condition.type.equals("event")) condition.key = "event-1";
                    rebuild[0].run();
                }).width(200f);
                number(list, condition.value, 0, 1000000, value -> condition.value = value, fields);
                list.button(teamLabel(condition.team), () -> chooseTeam(value -> { condition.team = value; rebuild[0].run(); }));
                list.button("删除", () -> { event.conditions.remove(condition, true); rebuild[0].run(); }).row();
                if(condition.type.equals("tag") || condition.type.equals("event")){
                    list.add("标签 / 事件编号"); list.field(condition.key, value -> condition.key = value).colspan(3).growX().row();
                }
            }
            list.button("添加触发条件", () -> { if(event.conditions.size < 16) event.conditions.add(new Condition()); rebuild[0].run(); }).colspan(4).row();
            list.add("编队").colspan(4).padTop(10f).row();
            list.add("每行可单独选择阵营，同种单位也可分行配置。怕冷单位自动获得抗寒。").width(570f).wrap().colspan(4).row();
            for(Roster entry : event.units.copy()){
                UnitType type = content.unit(entry.unit);
                list.button(type == null ? "选择单位" : type.localizedName, () -> chooseUnit(value -> { entry.unit = value.name; rebuild[0].run(); })).width(200f);
                list.button(teamLabel(entry.team), () -> chooseTeam(value -> { entry.team = value; rebuild[0].run(); }, true)).width(150f);
                number(list, entry.count, 1, 1000, value -> entry.count = (int)value, fields);
                list.button("删除", () -> { event.units.remove(entry, true); rebuild[0].run(); }).row();
            }
            list.button("添加单位类型", () -> chooseUnit(type -> { if(event.units.size < 32) event.units.add(new Roster(type.name, 1)); rebuild[0].run(); })).colspan(4).row();
            list.add("增援对话（按顺序播放，可选阵营或单位角色）").colspan(4).padTop(12f).row();
            for(SpeechLine line : event.dialogue.copy()){
                UnitType speaker = content.unit(line.unit);
                String title = line.unit.isEmpty() ? "阵营发言" : speaker == null ? "单位发言" : speaker.localizedName;
                list.button((line.warning ? "预告时 · " : "抵达时 · ") + title, () -> editSpeech(event, line))
                        .update(button -> {
                            UnitType current = content.unit(line.unit);
                            button.setText((line.warning ? "预告时 · " : "抵达时 · ")
                                    + (current == null ? "阵营发言" : current.localizedName));
                        }).colspan(3).growX();
                list.button("删除", () -> { event.dialogue.remove(line, true); rebuild[0].run(); }).row();
            }
            list.button("添加对话", () -> {
                if(event.dialogue.size < 8){
                    SpeechLine line = new SpeechLine(); line.text = "增援已抵达。";
                    event.dialogue.add(line); editSpeech(event, line); rebuild[0].run();
                }
            }).colspan(4).row();
        };
        rebuild[0].run(); dialog.cont.pane(list).grow();
        dialog.buttons.button("完成", () -> { if(fields.contains(field -> !field.isValid())) ui.showInfo("请修正无效数值。"); else dialog.hide(); });
        dialog.show();
    }
    private void editSpeech(Reinforcement event, SpeechLine line){
        BaseDialog dialog = new BaseDialog("增援对话");
        Table list = new Table(); Seq<TextField> fields = new Seq<>(); Runnable[] rebuild = {null};
        rebuild[0] = () -> {
            list.clearChildren(); fields.clear();
            list.check("增援预告时播放（取消则在抵达时播放）", line.warning, value -> line.warning = value).colspan(2).left().row();
            list.add("对话阵营");
            list.button(line.followEventTeam ? "跟随批次" : teamLabel(line.team), () -> chooseTeam(value -> {
                line.followEventTeam = value == inherit;
                if(value != inherit) line.team = value;
                rebuild[0].run();
            }, true)).row();
            UnitType unit = content.unit(line.unit);
            list.add("发言角色"); list.add(unit == null ? "阵营" : unit.localizedName).row();
            list.button("阵营角色", () -> { line.unit = ""; rebuild[0].run(); });
            list.button("选择单位角色", () -> chooseUnit(value -> { line.unit = value.name; rebuild[0].run(); })).row();
            if(unit != null) list.image(unit.uiIcon).size(64f).colspan(2).row();
            list.add("自定义称呼（可留空）");
            list.field(line.speaker, value -> line.speaker = value).width(320f).row();
            list.add("台词").colspan(2).left().row();
            TextArea text = new TextArea(line.text);
            text.changed(() -> line.text = text.getText());
            list.add(text).width(560f).height(160f).colspan(2).row();
            list.add("额外停留（秒）"); number(list, line.hold, 0, 60, value -> line.hold = value, fields); list.row();
            list.check("加密频道外观", line.encrypted, value -> line.encrypted = value).colspan(2).left().row();
        };
        rebuild[0].run(); dialog.cont.pane(list).grow();
        dialog.buttons.button("完成", () -> {
            if(line.text.trim().isEmpty() || line.text.length() > 2048 || line.speaker.length() > 120
                    || fields.contains(field -> !field.isValid())) ui.showInfo("请填写有效台词和称呼。");
            else dialog.hide();
        }); dialog.show();
    }
    private static void chooseUnit(arc.func.Cons<UnitType> selected){
        BaseDialog dialog = new BaseDialog("选择增援单位");
        Table list = new Table(); TextField search = dialog.cont.field("", value -> {}).width(550f).get(); dialog.cont.row();
        Runnable rebuild = () -> {
            list.clearChildren(); String query = search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            for(UnitType type : content.units()){
                if(!InitialUnitsScript.selectable(type) || !type.name.toLowerCase(java.util.Locale.ROOT).contains(query)
                        && !type.localizedName.toLowerCase(java.util.Locale.ROOT).contains(query)) continue;
                list.image(type.uiIcon).size(30f);
                list.button(type.localizedName, () -> { selected.get(type); dialog.hide(); }).width(500f).height(42f).row();
            }
        };
        search.changed(rebuild); rebuild.run(); dialog.cont.pane(list).grow(); dialog.addCloseButton(); dialog.show();
    }
}
