package mindustry.editor;

import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.math.geom.Point2;
import arc.util.*;
import cryon.Features.EditorClipboard;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.GameState.State;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.*;
import mindustry.net.Net;
import mindustry.world.*;

/** Real editor tiles, serialized building state and native undo stack; only GL caches are omitted. */
public class EditorClipboardCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static class NoGraphicsRenderer extends EditorRenderer{
        @Override public void resize(int w,int h){}
        @Override void updateStatic(int x,int y){}
        @Override void updateBlock(Tile tile){}
        @Override void updateBlock(int x,int y){}
    }
    static String signature(){
        StringBuilder out=new StringBuilder();
        for(Tile tile:Vars.world.tiles){
            out.append(tile.floorID()).append(',').append(tile.overlayID()).append(',').append(tile.blockID()).append(',')
                .append(tile.data).append(',').append(tile.floorData).append(',').append(tile.overlayData).append(',').append(tile.extraData).append(';');
            if(tile.build!=null&&tile.isCenter()){
                out.append(tile.build.team.id).append('/').append(tile.build.rotation).append('/').append(tile.build.enabled)
                    .append('/').append(tile.build.health).append('/').append(tile.build.items==null?0:tile.build.items.total()).append('/');
                Object config=tile.build.config();out.append(config instanceof Point2[] points?java.util.Arrays.toString(points):config).append('|');
            }
        }
        return out.toString();
    }
    static void empty(MapEditor editor){editor.beginEdit(90,80);Vars.state.rules.editor=false;}
    public static void main(String[] args){try{test();System.exit(0);}catch(Throwable error){error.printStackTrace();System.exit(1);}}
    static void test()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/editor-clipboard-check"));Core.bundle=I18NBundle.createEmptyBundle();
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.init();Vars.logic=new Logic();
        Vars.editor=new MapEditor();Vars.editor.renderer=new NoGraphicsRenderer();MapEditor editor=Vars.editor;empty(editor);
        editor.load(()->{
            for(int x=5;x<=14;x++)for(int y=5;y<=14;y++){
                Tile tile=editor.tile(x,y);tile.setFloor((x%2==0?Blocks.sand:Blocks.ice).asFloor());
                if(y%3==0)tile.setOverlay(Blocks.oreCopper);
                tile.data=(byte)(x+y);tile.floorData=7;tile.overlayData=3;tile.extraData=x*100+y;
            }
            editor.tile(6,6).setBlock(Blocks.stoneWall);
            editor.tile(8,8).setBlock(Blocks.message,Team.green);
            editor.tile(8,8).build.configured(null,"clipboard config");
            editor.tile(10,8).setBlock(Blocks.conveyor,Team.green,0);
            editor.tile(10,12).setBlock(Blocks.coreShard,Team.sharded);
            editor.tile(10,12).build.items.add(Items.copper,321);editor.tile(10,12).build.enabled=false;
            editor.tile(7,11).setBlock(Blocks.powerNode,Team.sharded);
            editor.tile(7,13).setBlock(Blocks.powerNode,Team.sharded);
            editor.tile(7,11).build.configured(null,new Point2[]{new Point2(0,2)});
        });
        String original=signature();EditorClipboard clip=EditorClipboard.copy(editor,5,5,14,14);
        check(clip.width==10&&clip.height==10&&clip.buildingCount()==5&&clip.partialBuildings==0,"Source capture missed buildings");
        check(signature().equals(original),"Copy changed source map");
        EditorClipboard.Options options=new EditorClipboard.Options();
        var plan=clip.plan(editor,30,20,options);check(plan.valid(),"Untransformed plan invalid: "+plan.error);
        clip.paste(editor,30,20,options);
        check(editor.tile(35,27).build.block==Blocks.coreShard&&editor.tile(35,27).build.items.get(Items.copper)==321&&!editor.tile(35,27).build.enabled,"Multiblock/inventory/enabled state lost");
        check(editor.tile(33,23).build.config().equals("clipboard config"),"Configuration lost");
        check(editor.tile(35,23).build.rotation==0&&editor.tile(35,23).team()==Team.green,"Direction/team lost");
        check(editor.tile(31,21).block()==Blocks.stoneWall&&editor.tile(31,21).overlay()==Blocks.oreCopper,"Wall or ore lost");
        check(editor.tile(30,20).data==0&&editor.tile(30,20).floorData==7&&editor.tile(30,20).extraData==0,"Tile metadata lost");
        Point2[] links=(Point2[])editor.tile(32,26).build.config();check(links.length==1&&links[0].equals(new Point2(0,2)),"Power links not relocated");
        String pasted=signature();editor.undo();check(signature().equals(original),"Single undo did not restore full map");
        editor.redo();check(signature().equals(pasted),"Redo did not restore full pasted state");
        editor.undo();
        options.angle=90f;clip.paste(editor,30,20,options);
        check(editor.tile(36,25).build.rotation==1,"90-degree building direction incorrect");
        check(editor.tile(32,25).build.block==Blocks.coreShard,"90-degree multiblock anchor incorrect");
        editor.undo();check(signature().equals(original),"Rotated paste undo changed source");
        options.angle=0f;options.flipX=true;clip.paste(editor,30,20,options);
        check(editor.tile(34,23).build.rotation==2,"Horizontal flip direction incorrect");
        editor.undo();check(signature().equals(original),"Mirror undo changed source");
        options.flipX=false;options.flipY=true;options.angle=90f;
        check(clip.plan(editor,30,20,options).valid(),"Combined mirror/rotation invalid");
        clip.paste(editor,30,20,options);editor.undo();check(signature().equals(original),"Combined transform undo incorrect");
        EditorClipboard partial=EditorClipboard.copy(editor,10,12,10,12);
        check(partial.partialBuildings==1&&partial.buildingCount()==0,"Partial multiblock was copied");
        options.flipY=false;options.angle=37.5f;options.blocks=false;
        plan=clip.plan(editor,30,20,options);check(plan.valid()&&plan.width>10&&plan.height>10,"Arbitrary angle terrain rotation invalid");
        clip.paste(editor,30,20,options);editor.undo();check(signature().equals(original),"Arbitrary angle terrain undo incorrect");
        options.blocks=true;options.angle=0f;
        var invalid=clip.plan(editor,85,75,options);check(!invalid.valid()&&invalid.error.equals("bounds"),"Out-of-map placement accepted");
        try{clip.paste(editor,85,75,options);throw new AssertionError("Invalid paste succeeded");}catch(IllegalArgumentException expected){}
        check(signature().equals(original),"Invalid paste partially changed map");
        // Overwritten buildings, data and configs must return together in one undo step.
        editor.load(()->{editor.tile(33,23).setBlock(Blocks.message,Team.crux);editor.tile(33,23).build.configured(null,"original destination");});
        String destination=signature();clip.paste(editor,30,20,options);editor.undo();check(signature().equals(destination),"Overwrite undo lost destination configuration/team");
        editor.redo();check(editor.tile(33,23).build.config().equals("clipboard config"),"Overwrite redo lost source configuration");
        // Rotated overlapping buildings use deterministic overwrite, with the same survivor in preview and paste.
        editor.load(()->{editor.tile(60,10).setBlock(Blocks.coreShard,Team.sharded);editor.tile(63,10).setBlock(Blocks.coreShard,Team.sharded);});
        EditorClipboard packed=EditorClipboard.copy(editor,59,9,64,11);options.angle=45f;
        var overlapPlan=packed.plan(editor,60,40,options);
        check(overlapPlan.valid()&&overlapPlan.buildings.size==1,"Overlapping transformed buildings were not resolved");
        String overlapBefore=signature();packed.paste(editor,60,40,options);
        var survivor=overlapPlan.buildings.first();check(editor.tile(survivor.x,survivor.y).block()==survivor.block,"Overlap preview/paste differ");
        String overlapAfter=signature();editor.undo();check(signature().equals(overlapBefore),"Overlap undo failed");
        editor.redo();check(signature().equals(overlapAfter),"Overlap redo failed");editor.undo();
        // A one-tile paste may overwrite part of an existing core; remove it whole, then restore it whole on undo.
        EditorClipboard wall=EditorClipboard.copy(editor,6,6,6,6);EditorClipboard.Options overwrite=new EditorClipboard.Options();
        String coreBefore=signature();check(wall.plan(editor,59,9,overwrite).valid(),"Partial destination overlap blocked");
        wall.paste(editor,59,9,overwrite);check(editor.tile(59,9).block()==Blocks.stoneWall&&editor.tile(60,10).block()==Blocks.air,"Destination multiblock overwrite failed");
        String coreAfter=signature();editor.undo();check(signature().equals(coreBefore),"Overwrite did not restore full destination core");
        editor.redo();check(signature().equals(coreAfter),"Overwrite redo differs");editor.undo();
        // Capture only native visible layers, and never resurrect a hidden layer through later options.
        EditorClipboard.Options floorOnly=new EditorClipboard.Options();floorOnly.terrain=false;floorOnly.blocks=false;
        EditorClipboard floors=EditorClipboard.copy(editor,5,5,14,14,floorOnly);
        check(floors.buildingCount()==0,"Hidden buildings were captured");
        editor.load(()->{editor.tile(40,40).setBlock(Blocks.message,Team.crux);editor.tile(40,40).build.configured(null,"hidden target");editor.tile(40,40).data=42;});
        floors.paste(editor,40,40,new EditorClipboard.Options());
        check(editor.tile(40,40).block()==Blocks.message&&editor.tile(40,40).build.config().equals("hidden target")&&editor.tile(40,40).data==42,"Floor-only paste changed hidden building/data");
        check(editor.tile(41,41).block()==Blocks.air,"Hidden natural walls leaked into floor-only copy");
        editor.undo();
        EditorClipboard.Options terrainOnly=new EditorClipboard.Options();terrainOnly.floors=false;terrainOnly.blocks=false;
        EditorClipboard terrain=EditorClipboard.copy(editor,5,5,14,14,terrainOnly);
        check(terrain.buildingCount()==0,"Terrain copy captured hidden buildings");
        Block oldFloor=editor.tile(46,46).floor();terrain.paste(editor,45,45,terrainOnly);
        check(editor.tile(46,46).block()==Blocks.stoneWall&&editor.tile(46,46).floor()==oldFloor,"Static wall copy failed or changed hidden floor");
        editor.undo();
        terrainOnly.angle=37.5f;
        var shape=terrain.plan(editor,45,45,terrainOnly);check(shape.valid(),"Arbitrary static shape rejected");
        terrain.paste(editor,45,45,terrainOnly);
        for(var c:shape.cells)if(c.source.wall==Blocks.stoneWall)check(editor.tile(c.x,c.y).block()==Blocks.stoneWall,"Rasterized static wall preview differs from applied shape");
        editor.undo();terrainOnly.angle=0f;
        // Explicit incoming terrain may overwrite an occupied tile; blank hidden layers remain untouched.
        check(terrain.plan(editor,39,39,terrainOnly).valid(),"Occupied destination blocked overwrite");
        String occupiedBefore=signature();terrain.paste(editor,39,39,terrainOnly);
        check(editor.tile(40,40).block()==Blocks.stoneWall,"Occupied destination was not overwritten");editor.undo();
        check(signature().equals(occupiedBefore),"Occupied overwrite undo lost state");
        terrain.paste(editor,40,40,terrainOnly);check(editor.tile(40,40).block()==Blocks.message,"Visible-layer air erased hidden target");editor.undo();
        // Empty layers and excluded types are transparent, including floors, ores, static walls and whole buildings.
        EditorClipboard.Options cut=new EditorClipboard.Options();
        cut.excluded.add(Blocks.sand);cut.excluded.add(Blocks.stoneWall);cut.excluded.add(Blocks.coreShard);cut.excluded.add(Blocks.oreCopper);
        EditorClipboard cutClip=EditorClipboard.copy(editor,5,5,14,14,cut);
        var cutPlan=cutClip.plan(editor,65,55,cut);check(cutPlan.valid(),"Excluded plan invalid");
        check(cutPlan.buildings.find(p->p.block==Blocks.coreShard)==null,"Excluded multiblock still in preview");
        editor.load(()->{
            editor.tile(65,55).setBlock(Blocks.message,Team.crux);editor.tile(65,55).build.configured(null,"keep through air");
            editor.tile(65,55).data=49;editor.tile(65,55).setOverlay(Blocks.oreLead);
            editor.tile(66,56).setFloor(Blocks.ice.asFloor());editor.tile(66,56).setBlock(Blocks.titaniumWall,Team.green);
            editor.tile(70,62).setBlock(Blocks.titaniumWall,Team.green);
        });
        String cutBefore=signature();cutClip.paste(editor,65,55,cut);
        check(editor.tile(65,55).block()==Blocks.message&&editor.tile(65,55).data==49&&editor.tile(65,55).build.config().equals("keep through air"),"Air erased destination block/state");
        check(editor.tile(65,55).overlay()==Blocks.oreLead,"Empty overlay erased destination ore");
        check(editor.tile(66,56).floor()==Blocks.ice&&editor.tile(66,56).block()==Blocks.titaniumWall,"Excluded static wall or floor overwrote destination");
        check(editor.tile(70,62).block()==Blocks.titaniumWall,"Excluded core footprint still overwrote destination");
        check(editor.tile(68,58).block()==Blocks.message,"Non-excluded building failed to paste");
        String cutAfter=signature();editor.undo();check(signature().equals(cutBefore),"Exclusion undo lost state");editor.redo();check(signature().equals(cutAfter),"Exclusion redo lost state");
        // Picking uses transformed copied data, with buildings above ores above floors.
        var picked=clip.plan(editor,30,20,new EditorClipboard.Options());
        check(picked.blockAt(35,27)==Blocks.coreShard&&picked.blockAt(31,21)==Blocks.stoneWall,"Preview picking missed whole building or wall");
        check(picked.blockAt(30,21)==Blocks.oreCopper&&picked.blockAt(30,20)==Blocks.ice,"Preview layer picking order incorrect");
        cut.angle=37.5f;cut.flipX=true;
        var rotatedCut=cutClip.plan(editor,65,55,cut);check(rotatedCut.valid(),"Rotated exclusion invalid");
        for(var c:rotatedCut.cells)check(!rotatedCut.copiesFloor(c)||c.source.floor!=Blocks.sand,"Rotation resurrected excluded floor");
        editor.load(()->{editor.tile(80,5).setFloor(Blocks.empty.asFloor());editor.tile(80,5).setAir();editor.tile(80,5).setOverlay(Blocks.air);
            editor.tile(80,50).setFloor(Blocks.ice.asFloor());editor.tile(80,50).setBlock(Blocks.message,Team.green);editor.tile(80,50).build.configured(null,"empty floor destination");});
        EditorClipboard blank=EditorClipboard.copy(editor,80,5,80,5);String blankBefore=signature();
        blank.paste(editor,80,50,new EditorClipboard.Options());check(signature().equals(blankBefore),"EmptyFloor erased destination");
        // Map serialization must preserve the copied native building data.
        editor.tags.put("name","clipboard verification");Fi map=new Fi("/tmp/editor-clipboard-check/map.msav");MapIO.writeMap(map,editor.createMap(map));
        editor.beginEdit(MapIO.createMap(map,true));
        check(editor.tile(33,23).build.config().equals("clipboard config"),"Saved pasted configuration was lost");
        Vars.state.set(State.playing);
        try{clip.plan(editor,5,5,options);throw new AssertionError("Clipboard active during playtest");}catch(IllegalStateException expected){}
        System.out.println("EDITOR_CLIPBOARD_CHECK_OK: floors/ores/walls/data, multiblocks/inventory/config/team, links, flip/90/arbitrary angles, atomic bounds rejection/overlap overwrite, transparent air/type exclusions/picking, native undo/redo, map save and gameplay guard");
    }
}
