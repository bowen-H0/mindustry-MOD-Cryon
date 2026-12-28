package cryon.Script;

import arc.Core;
import arc.math.Mathf;
import arc.scene.ui.layout.Table;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import java.io.*;
import cryon.Features.MapAlliances;
import cryon.Type.JavaProcessor.JavaProcessorBuild;
import cryon.UI.RadioDialogue;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import static mindustry.Vars.*;

/** Persistent node blockade followed by a one-core objective and marked nuclear strikes. */
public final class OrbitalReinforcementStoryScript extends MapScript{
    // Keep the ID so existing map processors use the revised story.
    public static final String id="orbital-reinforcement-story";
    private static final String prefix="cryon-orbital-story-";
    private static OrbitalReinforcementStoryScript cached;
    private static Object cachedRules;
    private static float cachedAt=Float.NaN;
    private float scan;
    public final Seq<NukeStrikeScript> strikes=new Seq<>();
    private boolean targetsLoaded;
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
    public boolean locked(){return !flagged("unlocked") && !flagged("complete");}
    private boolean enemy(Team team){return team!=Team.derelict && !MapAlliances.allied(team,state.rules.defaultTeam);}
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


    private int countEnemyCores(){
        int count=0;
        for(Tile tile:world.tiles){
            Building other=tile.build;
            if(other!=null && other.tile==tile && other.isValid() && other.block instanceof CoreBlock && enemy(other.team)) count++;
        }
        return count;
    }

    /** One actual marked tile per connected patch; never aim between separate markings. */
    public IntSeq markedTargets(){
        IntSeq targets=new IntSeq();
        IntSet visited=new IntSet();
        for(Tile tile:world.tiles){
            if(!marked(tile) || !visited.add(tile.pos())) continue;
            Seq<Tile> patch=new Seq<>();patch.add(tile);
            float sx=0f,sy=0f;
            for(int i=0;i<patch.size;i++){
                Tile next=patch.get(i);sx+=next.x;sy+=next.y;
                for(int d=0;d<4;d++){
                    Tile near=next.nearby(d);
                    if(marked(near) && visited.add(near.pos())) patch.add(near);
                }
            }
            float cx=sx/patch.size,cy=sy/patch.size;
            Tile target=patch.first();
            for(Tile candidate:patch) if(Mathf.dst2(candidate.x,candidate.y,cx,cy)<Mathf.dst2(target.x,target.y,cx,cy)) target=candidate;
            targets.add(target.pos());
        }
        return targets;
    }
    private boolean marked(Tile tile){return tile!=null && (tile.floor().name.equals("cryon-blast-marking-floor") || tile.overlay().name.equals("cryon-blast-marking-floor"));}
    private NukeStrikeScript newStrike(int pos,float remaining){
        Tile tile=world.tile(pos);
        NukeStrikeScript strike=new NukeStrikeScript();strike.attach(build);
        strike.showStation=false;strike.simpleWarning=true;strike.power=3f;strike.friendlyFire=true;
        strike.tx=tile.worldx();strike.ty=tile.worldy();strike.blastRadius=NukeStrikeScript.radiusFor(strike.power);
        strike.remaining=strike.totalTicks=Math.max(0f,remaining);strike.phase=NukeStrikeScript.LOCK;
        return strike;
    }
    private void loadTargets(){
        if(targetsLoaded || !flagged("strike-started") || flagged("strike-finished")) return;
        targetsLoaded=true;
        double start=Double.parseDouble(state.rules.tags.get(prefix+"strike-tick",Double.toString(state.tick)));
        for(String pos:state.rules.tags.get(prefix+"targets","").split(",")){
            if(pos.isEmpty()) continue;
            int packed=Strings.parseInt(pos,-1);
            if(world.tile(packed)!=null) strikes.add(newStrike(packed,(float)(180d-Math.max(0d,state.tick-start))));
        }
    }
    @Override public void update(){
        if(!state.isGame() || state.isEditor() || state.isPaused() || current()!=this) return;
        loadTargets();
        for(NukeStrikeScript strike:strikes) strike.update();
        if(!net.client() && flagged("strike-started") && !flagged("strike-finished") && !strikes.isEmpty()
                && !strikes.contains(strike -> strike.phase!=NukeStrikeScript.DONE)){
            state.rules.tags.put(prefix+"strike-finished","true");sync();
        }
        if(net.client() || flagged("strike-started")) return;
        scan-=Time.delta;if(scan>0f) return;scan=15f;
        if(!flagged("briefed-v2")){
            state.rules.tags.put(prefix+"briefed-v2","true");
            dialogue("敌方在峡谷中构筑了严密防线。你可以选择正面强攻，也可以争取核打击支援：摧毁一座敌方核心后，我方将向爆破标记区域投放小型核弹，协助突破防线。天基电力节点维持着区域封锁，摧毁它们即可解除封锁。没有舰队增援，请提前撤离爆破标记区域。");sync();
        }
        int cores=countEnemyCores();
        int initial=Math.max(2,Strings.parseInt(state.rules.tags.get(prefix+"initial-cores","2"),2));
        if(cores>initial) initial=cores;
        state.rules.tags.put(prefix+"initial-cores",Integer.toString(initial));
        if(locked() && countEnemyNodes()==0){
            state.rules.tags.put(prefix+"unlocked","true");
            dialogue("轨道封锁已解除。摧毁任意一座敌方核心即可获得核打击支援，注意避开爆破标记区域。");sync();
        }
        if(initial-cores<1) return;
        IntSeq targets=markedTargets();
        if(targets.isEmpty()) return; // Keep waiting if the map has no marked landing point.
        StringBuilder positions=new StringBuilder();
        for(int i=0;i<targets.size;i++){
            if(i>0) positions.append(',');positions.append(targets.get(i));
        }
        state.rules.tags.put(prefix+"targets",positions.toString());
        state.rules.tags.put(prefix+"strike-tick",Double.toString(state.tick));
        state.rules.tags.put(prefix+"strike-started","true");
        dialogue("一座敌方核心已摧毁。核打击支援已就绪，小型核弹即将落向爆破标记区域，立即撤离！");
        loadTargets();sync();
    }
    @Override public void buildUI(Table table){table.add(Core.bundle.get("script.orbital-reinforcement-story.description")).width(430f).wrap().left().row();}
    @Override public void write(Writes out){
        out.b(2);out.i(strikes.size);
        for(NukeStrikeScript strike:strikes){
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            strike.write(new Writes(new DataOutputStream(bytes)));out.i(bytes.size());out.b(bytes.toByteArray());
        }
    }
    @Override public void read(Reads in){
        int version=in.b();strikes.clear();
        if(version==1){
            in.bool();in.f();int count=in.i();
            if(count<0 || count>128) throw new IllegalArgumentException("Invalid old orbital bomb count");
            for(int i=0;i<count;i++){in.f();in.f();in.f();}
        }else if(version==2){
            int count=in.i();if(count<0 || count>world.width()*world.height()) throw new IllegalArgumentException("Invalid marked strike count");
            for(int i=0;i<count;i++){
                int length=in.i();if(length<0 || length>4096) throw new IllegalArgumentException("Invalid marked strike data");
                NukeStrikeScript strike=new NukeStrikeScript();strike.attach(build);strike.showStation=false;strike.simpleWarning=true;strike.friendlyFire=true;
                strike.read(new Reads(new DataInputStream(new ByteArrayInputStream(in.b(length)))));strikes.add(strike);
            }
            targetsLoaded=count>0;
        }else throw new IllegalArgumentException("Unknown orbital story version");
        cachedAt=Float.NaN;
    }
}
