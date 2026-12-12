package cryon.Script;

import arc.Core;
import arc.Events;
import arc.math.Mathf;
import arc.math.geom.Point2;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import arc.struct.*;
import arc.util.io.*;
import arc.util.serialization.*;
import mindustry.Vars;
import mindustry.entities.Units;
import mindustry.game.EventType.UnitCreateEvent;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.type.UnitType;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Tile;

/** A server-owned initial army quota. Persist successes, never replace casualties or control the units. */
public final class InitialUnitsScript extends MapScript{
    public static final String id="initial-units",configPrefix="initial-units:";
    public static final int maxTotal=1000,maxTypes=64,spawnRadius=32;
    private static final int perUpdate=8,candidateBudget=256;
    private final Seq<Entry> entries=new Seq<>();
    private final Seq<Point2> sites=new Seq<>();
    private boolean started;
    private int checks;

    private static final class Entry{
        final UnitType type;final int count;
        int produced,cursor;float retry;
        Entry(UnitType type,int count){this.type=type;this.count=count;}
    }
    public static boolean selectable(UnitType type){return type!=null&&!type.internal&&type.constructor!=null;}
    private static Seq<Entry> parse(String text){
        if(text==null||text.length()>16384)throw new IllegalArgumentException("Invalid initial-unit roster");
        JsonValue json=new JsonReader().parse(text);
        if(!json.isObject()||json.size>maxTypes)throw new IllegalArgumentException("Invalid initial-unit roster");
        Seq<Entry> result=new Seq<>();ObjectSet<String> seen=new ObjectSet<>();int total=0;
        for(JsonValue value:json){
            UnitType type=Vars.content.unit(value.name);
            if(!selectable(type)||!value.isNumber()||!seen.add(value.name))throw new IllegalArgumentException("Invalid initial-unit type");
            double amount=value.asDouble();
            if(!Double.isFinite(amount)||amount!=Math.rint(amount)||amount<1||amount>maxTotal)throw new IllegalArgumentException("Invalid initial-unit count");
            int count=(int)amount;total+=count;
            if(total>maxTotal)throw new IllegalArgumentException("Initial army exceeds quota");
            result.add(new Entry(type,count));
        }
        result.sort((a,b)->a.type.name.compareTo(b.type.name));return result;
    }
    public static boolean validConfiguration(String text){try{parse(text);return true;}catch(RuntimeException error){return false;}}
    public boolean canConfigure(){return !started||Vars.state.isEditor();}
    public void configure(String text){
        if(!canConfigure())return;
        Seq<Entry> parsed;
        try{parsed=parse(text);}catch(RuntimeException error){return;}
        entries.clear();entries.addAll(parsed);started=false;
    }
    private static String encode(ObjectIntMap<String> counts){
        Seq<String> names=new Seq<>();for(var e:counts)if(e.value>0)names.add(e.key);names.sort();
        JsonValue root=new JsonValue(JsonValue.ValueType.object);
        for(String name:names)root.addChild(name,new JsonValue((long)counts.get(name,0)));
        return root.toJson(JsonWriter.OutputType.json);
    }
    public String selection(){
        ObjectIntMap<String> counts=new ObjectIntMap<>();for(Entry entry:entries)counts.put(entry.type.name,entry.count);return encode(counts);
    }
    public int total(){int total=0;for(Entry e:entries)total+=e.count;return total;}
    public int generated(){int total=0;for(Entry e:entries)total+=e.produced;return total;}
    public boolean started(){return started;}
    public boolean complete(){return !entries.isEmpty()&&generated()==total();}
    @Override protected void init(){
        for(int x=-spawnRadius;x<=spawnRadius;x++)for(int y=-spawnRadius;y<=spawnRadius;y++)
            if(x*x+y*y<=spawnRadius*spawnRadius)sites.add(new Point2(x,y));
        sites.sort(p->(float)(p.x*p.x+p.y*p.y));
    }
    @Override public void update(){
        if(Vars.net.client()||!Vars.state.isGame()||Vars.state.isPaused()||Vars.state.isEditor()
                ||build==null||!build.isValid()||!build.enabled||team()==Team.derelict||complete()||entries.isEmpty())return;
        int spawned=0;checks=candidateBudget;
        for(Entry entry:entries){
            entry.retry=Math.max(0f,entry.retry-delta());
            if(entry.produced>=entry.count||entry.retry>0f||!entry.type.supportsEnv(Vars.state.rules.env))continue;
            Unit probe=null;
            while(entry.produced<entry.count&&spawned<perUpdate&&checks>0){
                if(!Units.canCreate(team(),entry.type))break;
                if(probe==null)probe=entry.type.create(team());
                Tile site=findSite(entry,probe);
                if(site==null)break;
                // UnitType.spawn also creates native segmented-unit children, if applicable.
                entry.type.spawn(team(),site.worldx(),site.worldy(),90f,unit->{
                    unit.spawnedByCore=false;
                    Units.notifyUnitSpawn(unit);
                    Events.fire(new UnitCreateEvent(unit,build));
                });
                entry.produced++;spawned++;started=true;
            }
        }
    }
    private Tile findSite(Entry entry,Unit probe){
        while(entry.cursor<sites.size&&checks-->0){
            Point2 offset=sites.get(entry.cursor++);
            Tile tile=Vars.world.tile(build.tileX()+offset.x,build.tileY()+offset.y);
            if(tile!=null&&clear(probe,tile))return tile;
        }
        if(entry.cursor>=sites.size){entry.cursor=0;entry.retry=60f;}
        return null;
    }
    public static boolean clear(Unit probe,Tile center){
        float radius=probe.hitSize/2f+2f;
        if(probe.type.segmentUnits>1)radius=Math.max(radius,probe.type.segmentSpacing*(probe.type.segmentUnits+1));
        int cells=Math.max(1,Mathf.ceil(radius/Vars.tilesize));boolean flying=probe.isFlying();
        for(int dx=-cells;dx<=cells;dx++)for(int dy=-cells;dy<=cells;dy++){
            if(dx*dx+dy*dy>cells*cells)continue;
            Tile tile=Vars.world.tile(center.x+dx,center.y+dy);
            if(tile==null||!flying&&(tile.solid()||!probe.canPass(tile.x,tile.y)))return false;
        }
        for(Unit unit:Groups.unit){
            if(unit.dead||unit.isFlying()!=flying)continue;
            float spacing=radius+unit.hitSize/2f+2f;
            if(unit.within(center.worldx(),center.worldy(),spacing))return false;
        }
        return true;
    }
    @Override public void write(Writes out){
        out.b(1);out.str(selection());out.bool(started);out.i(entries.size);
        for(Entry entry:entries){out.str(entry.type.name);out.i(entry.produced);}
    }
    @Override public void read(Reads in){
        int version=in.ub();if(version!=1)throw new IllegalArgumentException("Unsupported initial-unit state");
        Seq<Entry> restored=parse(in.str());boolean wasStarted=in.bool();int count=in.i();
        if(count<0||count>maxTypes)throw new IllegalArgumentException("Invalid initial-unit progress");
        for(int i=0;i<count;i++){
            String name=in.str();int produced=in.i();Entry entry=restored.find(e->e.type.name.equals(name));
            if(entry!=null)entry.produced=Mathf.clamp(produced,0,entry.count);
        }
        entries.clear();entries.addAll(restored);started=wasStarted||generated()>0;
    }
    private String status(){
        if(entries.isEmpty())return Core.bundle.get("script.initial-units.empty");
        if(complete())return Core.bundle.format("script.initial-units.done",generated());
        if(Vars.state.isEditor())return Core.bundle.format("script.initial-units.editor",total());
        return Core.bundle.format("script.initial-units.progress",generated(),total());
    }
    @Override public void buildUI(Table table){
        table.row();table.button("@script.initial-units.choose",this::chooseUnits).width(300f).height(46f).name("cryon-initial-units-choose");
        table.row();table.label(this::status).width(300f).wrap();
        table.row();table.add("@script.initial-units.description").width(300f).wrap();
    }
    private static void setCount(String name,int count,TextField field,ObjectIntMap<String> chosen,ObjectMap<String,String> texts,ObjectSet<String> invalid){
        String value=Integer.toString(count);texts.put(name,value);invalid.remove(name);
        if(count==0)chosen.remove(name,0);else chosen.put(name,count);
        field.setText(value);
    }
    private void chooseUnits(){
        BaseDialog dialog=new BaseDialog("@script.initial-units.choose");dialog.name="cryon-initial-unit-picker";
        float width=Math.min(680f,Math.max(300f,Core.scene.getWidth()-60f));
        ObjectIntMap<String> chosen=new ObjectIntMap<>();for(Entry entry:entries)chosen.put(entry.type.name,entry.count);
        ObjectMap<String,String> texts=new ObjectMap<>();ObjectSet<String> invalid=new ObjectSet<>();
        TextField search=dialog.cont.field("",value->{}).width(width).height(46f).name("cryon-initial-unit-search").get();
        search.setMessageText(Core.bundle.get("script.initial-units.search"));dialog.cont.row();
        Table list=new Table().top();
        dialog.cont.pane(list).width(width).height(Math.min(430f,Math.max(160f,Core.scene.getHeight()-280f))).row();
        Runnable rebuild=()->{
            list.clearChildren();String query=search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            Seq<UnitType> types=Vars.content.units().select(InitialUnitsScript::selectable);
            types.sort((a,b)->{int order=a.localizedName.compareTo(b.localizedName);return order==0?a.name.compareTo(b.name):order;});
            for(UnitType type:types){
                if(!type.localizedName.toLowerCase(java.util.Locale.ROOT).contains(query)&&!type.name.toLowerCase(java.util.Locale.ROOT).contains(query))continue;
                list.image(type.uiIcon).size(32f).pad(4f);
                list.add(type.localizedName.isEmpty()?type.name:type.localizedName).width(Math.max(80f,width-220f)).height(42f).wrap().left().pad(4f)
                    .name("cryon-initial-unit-name-"+type.name).tooltip(type.name);
                TextField[] field={null};
                list.button("-",()->setCount(type.name,Math.max(0,chosen.get(type.name,0)-1),field[0],chosen,texts,invalid))
                    .size(34f,42f).disabled(b->!canConfigure()).name("cryon-initial-unit-minus-"+type.name);
                field[0]=list.field(texts.get(type.name,Integer.toString(chosen.get(type.name,0))),value->{
                    texts.put(type.name,value);
                    try{
                        int amount=value.isEmpty()?0:Integer.parseInt(value);
                        if(amount<0||amount>maxTotal)throw new NumberFormatException();
                        invalid.remove(type.name);if(amount==0)chosen.remove(type.name,0);else chosen.put(type.name,amount);
                    }catch(NumberFormatException error){invalid.add(type.name);chosen.remove(type.name,0);}
                }).size(68f,42f).name("cryon-initial-unit-count-"+type.name).get();
                field[0].setFilter((f,c)->Character.isDigit(c));field[0].setDisabled(!canConfigure());
                list.button("+",()->setCount(type.name,Math.min(maxTotal,chosen.get(type.name,0)+1),field[0],chosen,texts,invalid))
                    .size(34f,42f).disabled(b->!canConfigure()).name("cryon-initial-unit-plus-"+type.name);
                list.row();
            }
        };
        search.changed(rebuild);rebuild.run();
        dialog.cont.label(()->{
            int count=0;for(var entry:chosen)count+=entry.value;
            return !canConfigure()?Core.bundle.get("script.initial-units.locked"):
                !invalid.isEmpty()||chosen.size>maxTypes||count>maxTotal?Core.bundle.get("script.initial-units.invalid"):
                Core.bundle.format("script.initial-units.summary",chosen.size,count,maxTypes,maxTotal);
        }).width(width).wrap().height(62f).row();
        dialog.buttons.button("@script.initial-units.clear",()->{chosen.clear();texts.clear();invalid.clear();rebuild.run();})
            .size(140f,52f).disabled(b->!canConfigure()).name("cryon-initial-units-clear");
        dialog.buttons.button("@cancel",dialog::hide).size(140f,52f).name("cryon-initial-units-cancel");
        dialog.buttons.button("@ok",()->{build.configure(configPrefix+encode(chosen));dialog.hide();}).size(140f,52f)
            .disabled(b->{int total=0;for(var entry:chosen)total+=entry.value;return !canConfigure()||!invalid.isEmpty()||chosen.size>maxTypes||total>maxTotal;})
            .name("cryon-initial-units-apply");
        dialog.show();
    }
}
