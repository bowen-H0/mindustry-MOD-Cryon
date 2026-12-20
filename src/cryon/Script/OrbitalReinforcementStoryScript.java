package cryon.Script;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import arc.util.Align;
import arc.util.Time;
import arc.util.io.*;
import cryon.Features.*;
import cryon.Type.JavaProcessor.JavaProcessorBuild;
import cryon.UI.RadioDialogue;
import mindustry.content.*;
import mindustry.entities.Damage;
import mindustry.entities.Effect;
import mindustry.game.EventType.UnitCreateEvent;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.graphics.Layer;
import mindustry.world.Tile;
import mindustry.world.blocks.payloads.UnitPayload;

import static mindustry.Vars.*;

/** One map-wide node objective, small orbital bombardment and a loaded seven-ship reinforcement. */
public final class OrbitalReinforcementStoryScript extends MapScript{
    public static final String id = "orbital-reinforcement-story";
    private static final String prefix = "cryon-orbital-story-";
    private static final int fullFleet = 127;
    private static final float waitTicks = 120f * 60f, fallTicks = 90f;
    private static final String briefing = "敌方已在该区域部署战略级武器，并建立了严密的防御体系。情报显示，敌方天基电力节点正在为区域封锁系统提供能源。该系统严重阻碍了我方轨道舰队进入战区。首要任务：摧毁天基电力节点，解除轨道封锁。";
    private static final String relief = "大批轨道增援正在向战区部署，预计很快抵达。";
    private static final Color bombColor = Color.valueOf("e2bd81");
    private static OrbitalReinforcementStoryScript cached;
    private static Object cachedRules;
    private static float cachedAt = Float.NaN;
    private boolean nodesSeen;
    private float nodeScan, bombTimer = 90f, hudTimer;
    private final Seq<FallingBomb> bombs = new Seq<>();
    private static final class FallingBomb{
        float x, y, remaining;
        boolean shown;
        FallingBomb(float x, float y, float remaining){this.x=x;this.y=y;this.remaining=remaining;}
    }
    private static final Effect falling = new Effect(fallTicks, 1200f, e -> {
        float t = Mathf.clamp((e.time + e.rotation) / fallTicks);
        if(t >= 1f) return;
        float lift = (1f-t)*(1f-t)*420f;
        float px = e.x + lift*.28f, py = e.y + lift;
        Draw.z(Layer.flyingUnit + 1f);
        Draw.color(bombColor, Color.white, .35f);
        Lines.stroke(2f);
        Lines.line(px, py, px + 11f, py + 38f);
        Draw.rect(Core.atlas.white(), px, py, 4f, 11f, -16f);
        Draw.color(bombColor, .30f);
        Lines.stroke(1f); Lines.circle(e.x, e.y, 12f);
        Draw.reset();
    });

    @Override protected void init(){cachedAt=Float.NaN;}
    public static OrbitalReinforcementStoryScript current(){
        if(state == null) return null;
        if(cachedRules == state.rules && cachedAt == Time.time && (cached == null
                || cached.build.isValid() && cached.build.enabled && cached.build.script == cached && cached.build.scriptRunning())) return cached;
        cachedRules=state.rules;cachedAt=Time.time;cached=null;
        for(Building other : Groups.build){
            if(other instanceof JavaProcessorBuild processor && processor.enabled && processor.isValid()
                    && processor.scriptRunning() && processor.script instanceof OrbitalReinforcementStoryScript script
                    && (cached == null || processor.pos() < cached.build.pos())) cached=script;
        }
        return cached;
    }
    private boolean flagged(String key){return state.rules.tags.getBool(prefix+key);}
    private int delivered(){return arc.util.Strings.parseInt(state.rules.tags.get(prefix+"fleet", "0"),0);}
    public boolean locked(){return !flagged("unlocked") && !flagged("complete");}
    private boolean enemy(Team team){return team != Team.derelict && !MapAlliances.allied(team, state.rules.defaultTeam);}
    public float remaining(){
        double start;
        try{start=Double.parseDouble(state.rules.tags.get(prefix+"unlock-tick",Double.toString(state.tick)));}
        catch(NumberFormatException ignored){start=state.tick;}
        return (float)Math.max(0d,waitTicks-Math.max(0d,state.tick-start));
    }
    private void sync(){if(net.server()) Call.setRules(state.rules);}
    private void dialogue(String text){RadioDialogue.broadcastPage(state.rules.defaultTeam,"指挥",text,RadioDialogue.Mode.normal,1f,0f);}

    private int countEnemyNodes(){
        int count=0;
        // Groups.build is an update group, not the complete map building list.
        // Static and sleeping power nodes must be read from their actual center tiles.
        for(Tile tile:world.tiles){
            Building other=tile.build;
            if(other!=null && other.tile==tile && other.isValid() && enemy(other.team)
                    && other.block.name.equals("cryon-orbital-power-node")) count++;
        }
        return count;
    }

    private void status(String text){
        if(net.server()) Call.infoPopup(text,1.2f,Align.top,70,0,0,0);
        if(!headless && ui!=null) ui.showInfoPopup(text,"cryon-orbital-story",1.2f,Align.top,70,0,0,0);
    }

    @Override public void update(){
        if(net.client() || !state.isGame() || state.isEditor() || state.isPaused() || state.gameOver || current()!=this) return;
        tickBombs();
        if(flagged("complete")) return;
        hudTimer-=Time.delta;
        if(locked()){
            if(!flagged("briefed")){
                state.rules.tags.put(prefix+"briefed","true");dialogue(briefing);sync();
            }
            nodeScan-=Time.delta;
            if(nodeScan>0f) return;
            nodeScan=15f;
            int nodes=countEnemyNodes();
            if(nodes>0){
                nodesSeen=true;state.rules.tags.put(prefix+"nodes-seen","true");
                if(hudTimer<=0f){
                    hudTimer=60f;
                    status("指挥：摧毁天基电力节点，剩余"+nodes+"座");
                }
                return;
            }
            // Reconcile old stuck saves too: no remaining enemy nodes means the blockade is over.
            state.rules.tags.put(prefix+"unlocked","true");
            state.rules.tags.put(prefix+"unlock-tick",Double.toString(state.tick));
            dialogue(relief);sync();
        }
        float remaining=remaining();
        if(hudTimer<=0f){
            hudTimer=60f;
            String text=remaining>0f ? "指挥：轨道增援抵达倒计时 "+Mathf.ceil(remaining/60f)+"秒" : "指挥：轨道增援正在抵达";
            status(text);
        }
        if(remaining>0f){
            bombTimer-=Time.delta;
            if(bombTimer<=0f){
                bombTimer=Mathf.random(150f,270f);
                float x=Mathf.random(0f,Math.max(0f,world.unitWidth()-tilesize));
                float y=Mathf.random(0f,Math.max(0f,world.unitHeight()-tilesize));
                bombs.add(new FallingBomb(x,y,fallTicks));
            }
        }else deliverFleet();
    }

    private void tickBombs(){
        for(int i=bombs.size-1;i>=0;i--){
            FallingBomb bomb=bombs.get(i);
            if(!bomb.shown){
                float age=Mathf.clamp(fallTicks-bomb.remaining,0f,fallTicks);
                falling.at(bomb.x,bomb.y,age,bombColor);
                if(net.server()) Call.effect(falling,bomb.x,bomb.y,age,bombColor);
                bomb.shown=true;
            }
            bomb.remaining-=Time.delta;
            if(bomb.remaining<=0f){
                // Small allied orbital munitions: radius 3 tiles, 120 base damage, no friendly fire.
                Damage.damage(state.rules.defaultTeam,bomb.x,bomb.y,24f,120f,true,true);
                Fx.explosion.at(bomb.x,bomb.y);
                if(net.server()) Call.effect(Fx.explosion,bomb.x,bomb.y,0f,Color.white);
                bombs.remove(i);
            }
        }
    }

    private void deliverFleet(){
        Team team=state.rules.defaultTeam;
        Building core=team.core();
        float cx=core==null?build.x:core.x,cy=core==null?build.y:core.y;
        int mask=delivered();
        for(int slot=0;slot<7;slot++){
            if((mask & (1<<slot))!=0) continue;
            var type=slot<5?UnitTypes.quell:UnitTypes.disrupt;
            Vec2 position=landing(cx,cy,slot,type.hitSize);
            if(position==null) continue;
            Unit unit=ReinforcementCaps.spawn(type,team,position.x,position.y,true);
            if(unit==null || unit.dead || !unit.isAdded()) continue;
            unit.rotation=90f;
            if(unit instanceof Payloadc carrier){
                var cargo=slot<5?UnitTypes.cleroi:UnitTypes.conquer;
                for(int n=0;n<(slot<5?128:1);n++){
                    Unit passenger=cargo.create(team);
                    passenger.set(unit.x,unit.y);passenger.rotation=unit.rotation;
                    ReinforcementArrival.protectCold(passenger);
                    UnitPayload payload=new UnitPayload(passenger);
                    if(!carrier.canPickupPayload(payload)) break;
                    carrier.addPayload(payload);
                    // Native pickup retains the passenger in the team's count while carried.
                    team.data().updateCount(cargo,1);
                }
            }
            mask|=1<<slot;
            state.rules.tags.put(prefix+"fleet",Integer.toString(mask));
            ReinforcementArrival.broadcast(unit);
            arc.Events.fire(new UnitCreateEvent(unit,build));
        }
        if(mask==fullFleet){
            state.rules.tags.put(prefix+"complete","true");
            dialogue("轨道增援已抵达战区。");sync();
        }
    }

    private Vec2 landing(float cx,float cy,int slot,float size){
        float angle=slot*360f/7f;
        for(int ring=0;ring<12;ring++){
            float distance=90f+ring*40f;
            float px=cx+Mathf.cosDeg(angle+ring*17f)*distance;
            float py=cy+Mathf.sinDeg(angle+ring*17f)*distance;
            if(px<size || py<size || px>world.unitWidth()-size || py>world.unitHeight()-size) continue;
            boolean occupied=false;
            for(Unit existing:Groups.unit){
                if(!existing.dead && existing.within(px,py,(size+existing.hitSize)*.55f)){occupied=true;break;}
            }
            if(!occupied) return new Vec2(px,py);
        }
        return null;
    }

    @Override public void buildUI(Table table){
        table.add(Core.bundle.get("script.orbital-reinforcement-story.description")).width(430f).wrap().left().row();
    }
    @Override public void write(Writes out){
        out.b(1);out.bool(nodesSeen);out.f(bombTimer);out.i(bombs.size);
        for(FallingBomb bomb:bombs){out.f(bomb.x);out.f(bomb.y);out.f(bomb.remaining);}
    }
    @Override public void read(Reads in){
        in.b();nodesSeen=in.bool();bombTimer=in.f();int count=in.i();bombs.clear();
        if(count<0 || count>128) throw new IllegalArgumentException("Invalid orbital bomb count");
        for(int i=0;i<count;i++) bombs.add(new FallingBomb(in.f(),in.f(),in.f()));
        cachedAt=Float.NaN;
    }
}
