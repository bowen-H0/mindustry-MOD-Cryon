package cryon.Features;

import arc.math.Mathf;
import arc.math.geom.Point2;
import arc.struct.*;
import arc.util.Reflect;
import arc.util.io.*;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.editor.DrawOperation;
import mindustry.editor.MapEditor;
import mindustry.entities.units.BuildPlan;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.io.TypeIO;
import mindustry.world.*;
import java.io.*;

/** Lossless editor clipboard and atomic grid transforms. No changes occur while previewing. */
public final class EditorClipboard{
    public static final int maxCells = 262144;
    public final int width, height, partialBuildings;
    private final Cell[] cells;
    private final Seq<Part> parts;
    private boolean copiedFloors=true,copiedTerrain=true,copiedBlocks=true;

    private EditorClipboard(int width,int height,Cell[] cells,Seq<Part> parts,int partial){
        this.width=width;this.height=height;this.cells=cells;this.parts=parts;partialBuildings=partial;
    }
    private static void checkEditor(MapEditor editor){
        if(editor==null || Vars.state.isGame() || editor.isLoading() || Vars.world.isGenerating())
            throw new IllegalStateException("Clipboard is available only in the map editor");
    }
    public static EditorClipboard copy(MapEditor editor,int x1,int y1,int x2,int y2){
        return copy(editor,x1,y1,x2,y2,new Options());
    }
    public static EditorClipboard copy(MapEditor editor,int x1,int y1,int x2,int y2,Options layers){
        checkEditor(editor);
        int left=Math.max(0,Math.min(x1,x2)),bottom=Math.max(0,Math.min(y1,y2));
        int right=Math.min(editor.width()-1,Math.max(x1,x2)),top=Math.min(editor.height()-1,Math.max(y1,y2));
        int w=right-left+1,h=top-bottom+1;
        if(w<=0 || h<=0 || (long)w*h>maxCells) throw new IllegalArgumentException("Invalid clipboard size");
        Cell[] data=new Cell[w*h];Seq<Part> parts=new Seq<>();IntSet visited=new IntSet();int partial=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            Tile tile=editor.tile(left+x,bottom+y);data[x+y*w]=new Cell(tile);
            if(!visible(tile.block(),layers.terrain,layers.blocks))continue;
            if(tile.block()!=Blocks.air && (tile.build!=null || tile.block().size>1)){
                Tile center=tile.build==null?tile:tile.build.tile;
                if(!visited.add(center.pos()))continue;
                int low=-(center.block().size-1)/2,high=center.block().size/2;
                if(center.x+low<left || center.y+low<bottom || center.x+high>right || center.y+high>top){partial++;continue;}
                Part part=new Part(center);part.x-=left;part.y-=bottom;parts.add(part);
            }
        }
        EditorClipboard result=new EditorClipboard(w,h,data,parts,partial);
        result.copiedFloors=layers.floors;result.copiedTerrain=layers.terrain;result.copiedBlocks=layers.blocks;
        return result;
    }
    public int buildingCount(){return parts.size;}

    public static final class Options{
        public float angle;
        public boolean flipX,flipY,floors=true,terrain=true,blocks=true;
        public final ObjectSet<Block> excluded=new ObjectSet<>();
    }
    private static final class Transform{
        final float cos,sin,minX,minY;
        final boolean flipX,flipY;
        final int width,height;
        Transform(EditorClipboard clip,Options options){
            if(!Float.isFinite(options.angle))throw new IllegalArgumentException("Invalid angle");
            float angle=options.angle%360f;cos=Mathf.cosDeg(angle);sin=Mathf.sinDeg(angle);
            flipX=options.flipX;flipY=options.flipY;
            float w=Math.abs(clip.width*cos)+Math.abs(clip.height*sin);
            float h=Math.abs(clip.width*sin)+Math.abs(clip.height*cos);
            minX=-w/2f;minY=-h/2f;width=(int)Math.ceil(w-0.0001f);height=(int)Math.ceil(h-0.0001f);
        }
        float tx(float x,float y){return (flipX?-x:x)*cos-(flipY?-y:y)*sin;}
        float ty(float x,float y){return (flipX?-x:x)*sin+(flipY?-y:y)*cos;}
        int rotation(int original){
            float x=Mathf.cosDeg(original*90f),y=Mathf.sinDeg(original*90f);
            return Math.floorMod(Math.round(Mathf.angleExact(tx(x,y),ty(x,y))/90f),4);
        }
    }
    public static final class PasteCell{
        public final int x,y;
        public final Cell source;
        PasteCell(int x,int y,Cell source){this.x=x;this.y=y;this.source=source;}
    }
    public static final class Placement{
        public int x,y,rotation;
        public Block block;
        private Part source;
        public Team team(){ return source.team; }
    }
    public static final class Plan{
        public final Seq<PasteCell> cells=new Seq<>();
        public final Seq<Placement> buildings=new Seq<>();
        public final IntSet footprint=new IntSet();
        public String error;
        public int width,height;
        public boolean floors,terrain,blocks;
        private final ObjectSet<Block> excluded=new ObjectSet<>();
        public boolean wallVisible(Block block){return block!=Blocks.air&&!excluded.contains(block)&&visible(block,terrain,blocks);}
        public boolean copiesFloor(PasteCell cell){return floors&&cell.source.floor!=Blocks.air&&cell.source.floor!=Blocks.empty&&!excluded.contains(cell.source.floor);}
        public boolean copiesOverlay(PasteCell cell){return floors&&cell.source.overlay!=Blocks.air&&!excluded.contains(cell.source.overlay);}
        private boolean writesBlock(PasteCell cell){return footprint.contains(Point2.pack(cell.x,cell.y))||wallVisible(cell.source.wall);}
        public boolean hasContent(PasteCell cell){return copiesFloor(cell)||copiesOverlay(cell)||writesBlock(cell);}
        /** Pick the topmost visible copied layer, never the destination map underneath transparent cells. */
        public Block blockAt(int x,int y){
            for(Placement p:buildings){int low=-(p.block.size-1)/2,high=p.block.size/2;
                if(x>=p.x+low&&x<=p.x+high&&y>=p.y+low&&y<=p.y+high)return p.block;
            }
            for(PasteCell c:cells)if(c.x==x&&c.y==y){
                if(wallVisible(c.source.wall))return c.source.wall;
                if(copiesOverlay(c))return c.source.overlay;
                if(copiesFloor(c))return c.source.floor;
            }
            return null;
        }
        private Transform transform;
        public boolean valid(){return error==null;}
    }
    public Plan plan(MapEditor editor,int anchorX,int anchorY,Options options){
        checkEditor(editor);
        Plan plan=new Plan();plan.transform=new Transform(this,options);Transform tr=plan.transform;
        plan.width=tr.width;plan.height=tr.height;plan.floors=options.floors&&copiedFloors;plan.terrain=options.terrain&&copiedTerrain;
        plan.blocks=options.blocks&&copiedBlocks;plan.excluded.addAll(options.excluded);
        IntMap<PasteCell> mask=new IntMap<>();
        for(int y=0;y<tr.height;y++)for(int x=0;x<tr.width;x++){
            float px=tr.minX+x+0.5f,py=tr.minY+y+0.5f;
            float sx=(tr.flipX?-1f:1f)*(px*tr.cos+py*tr.sin)+width/2f;
            float sy=(tr.flipY?-1f:1f)*(-px*tr.sin+py*tr.cos)+height/2f;
            int ix=(int)Math.floor(sx+0.00001f),iy=(int)Math.floor(sy+0.00001f);
            if(ix<0 || iy<0 || ix>=width || iy>=height)continue;
            PasteCell cell=new PasteCell(anchorX+x,anchorY+y,cells[ix+iy*width]);
            plan.cells.add(cell);mask.put(Point2.pack(cell.x,cell.y),cell);
        }
        IntMap<Placement> owners=new IntMap<>();ObjectSet<Placement> discarded=new ObjectSet<>();
        for(Part part:parts){
            if(!plan.wallVisible(part.block))continue;
            float offset=part.block.offset/Vars.tilesize;
            float px=part.x+0.5f+offset-width/2f,py=part.y+0.5f+offset-height/2f;
            Placement placed=new Placement();placed.source=part;placed.block=part.block;
            placed.x=anchorX+Math.round(tr.tx(px,py)-tr.minX-0.5f-offset);
            placed.y=anchorY+Math.round(tr.ty(px,py)-tr.minY-0.5f-offset);
            placed.rotation=tr.rotation(part.rotation);plan.buildings.add(placed);
            int low=-(part.block.size-1)/2,high=part.block.size/2;
            // Native buildings must remain whole. Later source buildings replace earlier overlapping ones.
            for(int dy=low;dy<=high;dy++)for(int dx=low;dx<=high;dx++){
                Placement old=owners.get(Point2.pack(placed.x+dx,placed.y+dy));
                if(old==null||!discarded.add(old))continue;
                int oldLow=-(old.block.size-1)/2,oldHigh=old.block.size/2;
                for(int oy=oldLow;oy<=oldHigh;oy++)for(int ox=oldLow;ox<=oldHigh;ox++)owners.remove(Point2.pack(old.x+ox,old.y+oy));
            }
            for(int dy=low;dy<=high;dy++)for(int dx=low;dx<=high;dx++)owners.put(Point2.pack(placed.x+dx,placed.y+dy),placed);
        }
        plan.buildings.removeAll(discarded::contains);
        for(Placement placed:plan.buildings){
            int low=-(placed.block.size-1)/2,high=placed.block.size/2;
            for(int dy=low;dy<=high;dy++)for(int dx=low;dx<=high;dx++){
                int x=placed.x+dx,y=placed.y+dy,key=Point2.pack(x,y);plan.footprint.add(key);
                if(!mask.containsKey(key)){
                    int sx=Mathf.clamp(placed.source.x+dx,0,width-1),sy=Mathf.clamp(placed.source.y+dy,0,height-1);
                    PasteCell extra=new PasteCell(x,y,cells[sx+sy*width]);plan.cells.add(extra);mask.put(key,extra);
                }
            }
        }
        if(!plan.floors&&!plan.terrain&&!plan.blocks)plan.error="layers";
        for(PasteCell cell:plan.cells){
            if(plan.hasContent(cell)&&Vars.world.tile(cell.x,cell.y)==null)plan.error="bounds";
        }
        return plan;
    }

    public void paste(MapEditor editor,int anchorX,int anchorY,Options options){
        Plan plan=plan(editor,anchorX,anchorY,options);
        if(!plan.valid())throw new IllegalArgumentException(plan.error);
        IntSet affected=new IntSet();
        for(PasteCell cell:plan.cells)if(plan.hasContent(cell))
            affected.add(Point2.pack(cell.x,cell.y));
        if(affected.isEmpty())return;
        Snapshot before=Snapshot.capture(editor,affected);
        editor.flushOp();
        boolean ruleEditor=Vars.state.rules.editor;Vars.state.rules.editor=true;
        try{
            load(editor,()->apply(editor,plan));
            for(int key:affected.iterator().toArray().toArray())refresh(editor,editor.tile(Point2.x(key),Point2.y(key)));
            Snapshot after=Snapshot.capture(editor,affected);
            Reflect.set(MapEditor.class,editor,"currentOp",new PasteOperation(editor,before,after));
            editor.flushOp();
        }catch(RuntimeException|Error error){before.restore(editor);throw error;}
        finally{Vars.state.rules.editor=ruleEditor;}
    }
    private void apply(MapEditor editor,Plan plan){
        if(plan.blocks||plan.terrain){
            IntSet erased=new IntSet();
            for(PasteCell cell:plan.cells){
                int key=Point2.pack(cell.x,cell.y);
                if(!plan.writesBlock(cell))continue;
                Tile tile=editor.tile(cell.x,cell.y);
                if(tile.build!=null){if(erased.add(tile.build.pos()))tile.build.tile.setAir();}
                else tile.setAir();
            }
        }
        if(plan.floors)for(PasteCell cell:plan.cells){
            if(!plan.copiesFloor(cell)&&!plan.copiesOverlay(cell))continue;
            Tile tile=editor.tile(cell.x,cell.y);Block overlay=tile.overlay();byte overlayData=tile.overlayData;
            if(plan.copiesFloor(cell))tile.setFloor(cell.source.floor.asFloor());
            tile.setOverlay(plan.copiesOverlay(cell)?cell.source.overlay:overlay);
            if(!plan.copiesOverlay(cell))tile.overlayData=overlayData;
        }
        if(plan.blocks||plan.terrain){
            for(PasteCell cell:plan.cells)if(cell.source.wall!=Blocks.air&&plan.wallVisible(cell.source.wall)&&!plan.footprint.contains(Point2.pack(cell.x,cell.y)))
                editor.tile(cell.x,cell.y).setBlock(cell.source.wall);
            for(Placement placed:plan.buildings)placed.source.place(editor,placed.x,placed.y,placed.rotation);
            IntMap<Placement> moved=new IntMap<>();
            for(Placement placed:plan.buildings)moved.put(Point2.pack(placed.source.x,placed.source.y),placed);
            for(Placement placed:plan.buildings){
                Building build=editor.tile(placed.x,placed.y).build;
                if(build==null)continue;
                Object config=cloneConfig(placed.source.config);
                config=BuildPlan.pointConfig(placed.block,config,p->{
                    Placement target=moved.get(Point2.pack(placed.source.x+p.x,placed.source.y+p.y));
                    if(target!=null)p.set(target.x-placed.x,target.y-placed.y);
                    else{int x=p.x,y=p.y;p.set(Math.round(plan.transform.tx(x,y)),Math.round(plan.transform.ty(x,y)));}
                });
                if(build.power!=null)build.power.links.clear();
                if(config!=null)build.configured(null,config);
            }
        }
        for(PasteCell cell:plan.cells){
            if(!plan.hasContent(cell))continue;
            Tile tile=editor.tile(cell.x,cell.y);
            if(plan.copiesFloor(cell))tile.floorData=cell.source.floorData;
            if(plan.copiesOverlay(cell))tile.overlayData=cell.source.overlayData;
            if(plan.writesBlock(cell)){tile.data=cell.source.data;tile.extraData=cell.source.extraData;}
        }
        for(PasteCell cell:plan.cells)if(plan.hasContent(cell))refresh(editor,editor.tile(cell.x,cell.y));
    }
    private static boolean visible(Block block,boolean terrain,boolean buildings){return block.isStatic()?terrain:buildings;}
    public static final class Cell{
        public final Block floor,overlay,wall;
        final byte data,floorData,overlayData;final int extraData;
        Cell(Tile tile){
            floor=tile.floor();overlay=tile.overlay();wall=tile.build==null&&tile.block().size==1?tile.block():Blocks.air;
            data=tile.data;floorData=tile.floorData;overlayData=tile.overlayData;extraData=tile.extraData;
        }
        void floor(Tile tile){tile.setFloor(floor.asFloor());tile.setOverlay(overlay);}
        void data(Tile tile){tile.data=data;tile.floorData=floorData;tile.overlayData=overlayData;tile.extraData=extraData;}
    }
    private static final class Part{
        int x,y,rotation;final Block block;final Team team;final Object config;final byte[] state;final byte revision;
        Part(Tile tile){
            x=tile.x;y=tile.y;block=tile.block();team=tile.team();rotation=tile.build==null?0:tile.build.rotation;
            config=tile.build==null?null:cloneConfig(tile.build.config());
            revision=tile.build==null?0:tile.build.version();state=tile.build==null?null:serialize(tile.build);
        }
        void place(MapEditor editor,int px,int py,int rot){
            Tile tile=editor.tile(px,py);tile.setBlock(block,team,rot);
            if(state!=null&&tile.build!=null){
                tile.build.readAll(new Reads(new DataInputStream(new ByteArrayInputStream(state))),revision);
                tile.build.rotation=rot;tile.build.team=team;
            }
        }
    }
    private static final java.lang.reflect.Method refreshFloor,refreshBlock;
    static{
        try{
            refreshFloor=mindustry.editor.EditorRenderer.class.getDeclaredMethod("updateStatic",int.class,int.class);
            refreshBlock=mindustry.editor.EditorRenderer.class.getDeclaredMethod("updateBlock",Tile.class);
            refreshFloor.setAccessible(true);refreshBlock.setAccessible(true);
        }catch(ReflectiveOperationException error){throw new ExceptionInInitializerError(error);}
    }
    private static void refresh(MapEditor editor,Tile tile){
        if(Vars.headless)return;
        try{refreshFloor.invoke(editor.renderer,(int)tile.x,(int)tile.y);refreshBlock.invoke(editor.renderer,tile);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Cannot refresh editor preview",error);}
    }
    private static byte[] serialize(Building build){
        ByteArrayOutputStream output=new ByteArrayOutputStream();build.writeAll(new Writes(new DataOutputStream(output)));return output.toByteArray();
    }
    private static Object cloneConfig(Object config){
        if(config==null)return null;
        ByteArrayOutputStream output=new ByteArrayOutputStream();TypeIO.writeObject(new Writes(new DataOutputStream(output)),config);
        return TypeIO.readObject(new Reads(new DataInputStream(new ByteArrayInputStream(output.toByteArray()))));
    }
    private static void load(MapEditor editor,Runnable action){
        RuntimeException[] failure={null};Error[] fatal={null};
        editor.load(()->{try{action.run();}catch(RuntimeException error){failure[0]=error;}catch(Error error){fatal[0]=error;}});
        if(failure[0]!=null)throw failure[0];if(fatal[0]!=null)throw fatal[0];
    }
    private static final class Snapshot{
        final IntMap<Cell> cells=new IntMap<>();final Seq<Part> parts=new Seq<>();
        static Snapshot capture(MapEditor editor,IntSet affected){
            IntSeq extra=new IntSeq();
            for(int key:affected.iterator().toArray().toArray()){
                Tile tile=Vars.world.tile(Point2.x(key),Point2.y(key));
                if(tile.build!=null)tile.build.tile.getLinkedTiles(link->extra.add(link.pos()));
            }
            for(int i=0;i<extra.size;i++)affected.add(extra.get(i));
            Snapshot snapshot=new Snapshot();IntSet visited=new IntSet();
            for(int key:affected.iterator().toArray().toArray()){
                Tile tile=editor.tile(Point2.x(key),Point2.y(key));snapshot.cells.put(key,new Cell(tile));
                if(tile.build!=null&&visited.add(tile.build.pos()))snapshot.parts.add(new Part(tile.build.tile));
            }
            return snapshot;
        }
        void restore(MapEditor editor){
            load(editor,()->{
                IntSet cleared=new IntSet();
                for(var entry:cells){
                    int key=entry.key;
                    Tile tile=editor.tile(Point2.x(key),Point2.y(key));
                    if(tile.build!=null){if(cleared.add(tile.build.pos()))tile.build.tile.setAir();}else tile.setAir();
                }
                for(var entry:cells){Tile tile=editor.tile(Point2.x(entry.key),Point2.y(entry.key));entry.value.floor(tile);}
                for(var entry:cells)if(entry.value.wall!=Blocks.air)editor.tile(Point2.x(entry.key),Point2.y(entry.key)).setBlock(entry.value.wall);
                for(Part part:parts)part.place(editor,part.x,part.y,part.rotation);
                for(var entry:cells){
                    Tile tile=editor.tile(Point2.x(entry.key),Point2.y(entry.key));entry.value.data(tile);
                    refresh(editor,tile);
                }
            });
        }
    }
    private static final class PasteOperation extends DrawOperation{
        final MapEditor editor;final Snapshot before,after;
        PasteOperation(MapEditor editor,Snapshot before,Snapshot after){this.editor=editor;this.before=before;this.after=after;}
        @Override public boolean isEmpty(){return false;}
        @Override public int size(){return before.cells.size;}
        @Override public void undo(){before.restore(editor);}
        @Override public void redo(){after.restore(editor);}
    }
}
