import arc.*;
import arc.files.Fi;
import arc.input.KeyCode;
import arc.math.geom.Vec2;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.Table;
import arc.util.*;
import java.lang.reflect.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.editor.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.*;

/** Real desktop modal input, visible layers, draggable raster preview, shortcuts and MRU tools. */
public class EditorClipboardRenderCheck{
    static Fi data;static Class<?> tool,palette;static MapView view;static EditorTool before;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable action){try{action.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
    static Object call(Class<?> type,String name,Class<?>[] types,Object... args)throws Exception{Method m=type.getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(null,args);}
    static Object call(String name,Class<?>[] types,Object... args)throws Exception{return call(tool,name,types,args);}
    static Object field(String name)throws Exception{Field f=tool.getDeclaredField(name);f.setAccessible(true);return f.get(null);}
    static void update()throws Exception{Core.scene.act();Vars.ui.editor.validate();call(palette,"update",new Class<?>[]{});call("update",new Class<?>[]{});}
    static void click(String name){Button b=Vars.ui.editor.find(name);check(b!=null,"Missing button: "+name);b.fireClick();}
    static Vec2 point(int x,int y)throws Exception{
        Method method=MapView.class.getDeclaredMethod("unproject",int.class,int.class);method.setAccessible(true);
        Vec2 local=((Vec2)method.invoke(view,x,y)).cpy();
        float zoom=Reflect.<Float>get(MapView.class,view,"zoom"),scale=zoom*Math.min(view.getWidth(),view.getHeight())/Vars.editor.width();
        return view.localToStageCoordinates(local.add(scale/2f,scale/2f));
    }
    static void input(InputEvent.InputEventType type,int x,int y,KeyCode button)throws Exception{
        Vec2 p=point(x,y);InputEvent event=new InputEvent();event.type=type;event.stageX=p.x;event.stageY=p.y;event.pointer=0;event.keyCode=button;
        Element target=(Element)field("shield");target.fire(event);
    }
    static void drag(int x,int y,int x2,int y2)throws Exception{
        input(InputEvent.InputEventType.touchDown,x,y,KeyCode.mouseLeft);input(InputEvent.InputEventType.touchDragged,x2,y2,KeyCode.mouseLeft);input(InputEvent.InputEventType.touchUp,x2,y2,KeyCode.mouseLeft);
    }
    static void shortcut(KeyCode key)throws Exception{
        var keyboard=Core.input.getKeyboard();keyboard.postUpdate();keyboard.keyDown(KeyCode.controlLeft);keyboard.keyDown(key);
        call("update",new Class<?>[]{});keyboard.keyUp(key);keyboard.keyUp(KeyCode.controlLeft);keyboard.postUpdate();
    }
    static int countMessages(){int count=0;for(Tile t:Vars.world.tiles)if(t.isCenter()&&t.block()==Blocks.message)count++;return count;}
    static int named(Element e,String name){int n=name.equals(e.name)?1:0;if(e instanceof Group g)for(Element c:g.getChildren())n+=named(c,name);return n;}
    static boolean visible(Element e){while(e!=null){if(!e.visible)return false;e=e.parent;}return true;}
    static void capture(String name){for(Element e:Core.scene.root.getChildren())if(e instanceof Dialog d&&d.isShown()){d.clearActions();d.color.a=1f;}Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child(name));}
    static BaseDialog more(){click("cryon-editor-all-tools");BaseDialog d=(BaseDialog)Core.scene.find("cryon-editor-tool-dialog");check(d!=null&&d.isShown(),"More tools did not open");return d;}
    static void test()throws Exception{
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        ClassLoader loader=Vars.mods.locateMod("cryon").main.getClass().getClassLoader();tool=loader.loadClass("cryon.Features.EditorSelectionTool");palette=loader.loadClass("cryon.Features.EditorToolPalette");
        Vars.ui.editor.show();Vars.ui.editor.clearActions();Vars.editor.beginEdit(60,50);view=Vars.ui.editor.getView();
        Vars.editor.load(()->{
            for(int x=10;x<=20;x++)for(int y=10;y<=20;y++)Vars.editor.tile(x,y).setFloor(Blocks.sand.asFloor());
            Vars.editor.tile(11,11).setOverlay(Blocks.oreCopper);Vars.editor.tile(11,13).setBlock(Blocks.stoneWall);
            Vars.editor.tile(12,12).setBlock(Blocks.message,Team.green);Vars.editor.tile(12,12).build.configured(null,"editor clipboard UI");
            Vars.editor.tile(19,12).setBlock(Blocks.conveyor,Team.green,0);
            Vars.editor.tile(16,16).setBlock(Blocks.coreShard,Team.sharded);Vars.editor.tile(16,16).build.items.add(Items.copper,123);
        });
        Timer.schedule(()->guarded(()->{try{select();}catch(Exception e){throw new RuntimeException(e);}}),1f);
    }
    static void select()throws Exception{
        update();Table tools=Vars.ui.editor.find("cryon-editor-tool-palette");check(tools!=null&&tools.getChildren().size==8,"Expected two fixed buttons, five recent tools and More");
        check(tools.getChildren().get(0).name.equals("cryon-editor-fixed-menu")&&tools.getChildren().get(1).name.equals("cryon-editor-fixed-grid"),"Menu/grid not fixed first");
        Element recent=tools.getChildren().get(2);check(Reflect.<Integer>get(arc.scene.ui.layout.Cell.class,tools.getCell(recent),"column")==2&&Reflect.<Integer>get(arc.scene.ui.layout.Cell.class,tools.getCell(recent),"row")==0,"Recent tools do not start in third slot");
        boolean grid=view.isGrid();click("cryon-editor-fixed-grid");check(view.isGrid()!=grid,"Fixed grid button broken");click("cryon-editor-fixed-grid");
        click("cryon-editor-fixed-menu");BaseDialog menu=Reflect.get(MapEditorDialog.class,Vars.ui.editor,"menu");check(menu.isShown(),"Fixed menu button broken");menu.hide(null);
        BaseDialog all=more();for(EditorTool t:EditorTool.all)check(all.find("cryon-editor-tool-choice-"+t.name())!=null,"More omits "+t);
        check(all.find("cryon-editor-tool-choice-clipboard")!=null,"More omits clipboard");capture("clipboard-all-tools.png");all.hide(null);
        capture("clipboard-native-toolbar.png");before=view.getTool();click("cryon-editor-clipboard-tool");update();
        check((boolean)call("isActive",new Class<?>[]{}),"Toolbar clipboard icon failed");
        check(!visible(Vars.ui.editor.find("cryon-editor-team-palette")),"Native tool/sidebar still visible");
        Element blocks=Reflect.get(MapEditorDialog.class,Vars.ui.editor,"blockSelection");check(!visible(blocks),"Build palette still visible");
        float zoom=Reflect.get(MapView.class,view,"zoom"),offset=Reflect.get(MapView.class,view,"offsetx");
        input(InputEvent.InputEventType.touchDown,10,10,KeyCode.mouseMiddle);input(InputEvent.InputEventType.touchUp,10,10,KeyCode.mouseMiddle);
        view.pan(0,0,500,300);view.zoom(100,10000);
        var keyboard=Core.input.getKeyboard();keyboard.keyDown(KeyCode.d);Core.scene.act();keyboard.keyUp(KeyCode.d);keyboard.postUpdate();
        check(Reflect.<Float>get(MapView.class,view,"zoom")==zoom&&Reflect.<Float>get(MapView.class,view,"offsetx")==offset,"Navigation is not frozen");
        drag(10,10,20,20);check((int)field("x1")==10&&(int)field("x2")==20,"Rectangle gesture failed");
        check(countMessages()==1&&Vars.editor.tile(10,10).block()==Blocks.air,"Selecting painted map");
        check(visible(Vars.ui.editor.find("cryon-editor-clipboard-show-buildings")),"Layer controls missing during selection");
        click("cryon-editor-clipboard-show-buildings");click("cryon-editor-clipboard-show-floor");
        check(!Vars.editor.showBuildings&&!Vars.editor.showFloor,"Selection layer switches ignored");
        capture("clipboard-select-modal.png");shortcut(KeyCode.c);update();
        Object filtered=field("clipboard");check((int)filtered.getClass().getMethod("buildingCount").invoke(filtered)==0,"Hidden buildings copied");
        click("cryon-editor-clipboard-show-buildings");click("cryon-editor-clipboard-show-floor");
        check((int)field("clipboard").getClass().getMethod("buildingCount").invoke(field("clipboard"))==3,"Enabling preview layer did not update copied data");
        click("cryon-editor-clipboard-show-terrain");click("cryon-editor-clipboard-show-terrain");
        Table modal=Vars.ui.editor.find("cryon-editor-clipboard-panel");
        CheckBox nativeLayer=Vars.ui.editor.find(e->e instanceof CheckBox box&&!box.isDescendantOf(modal)&&box.getText().toString().equals(Core.bundle.get("editor.showblocks")));
        check(nativeLayer!=null&&nativeLayer.isChecked()==Vars.editor.showBuildings,"Native layer checkbox out of sync");
        check(field("clipboard")!=null&&field("preview")!=null,"Ctrl+C did not enter preview directly");
        check(Vars.ui.editor.find("cryon-editor-clipboard-copy")==null,"Copy controls were not replaced");
        check((int)field("anchorX")==10,"Preview did not start at source position");
        click("cryon-editor-clipboard-flip-x");click("cryon-editor-clipboard-flip-y");click("cryon-editor-clipboard-rotate");
        Slider angle=Vars.ui.editor.find("cryon-editor-clipboard-angle");check(angle!=null,"Angle slider missing");angle.setValue(37.5f);
        int stableX=(int)field("anchorX"),stableY=(int)field("anchorY");
        for(float value:new float[]{90f,12f,359f,105.2f,37.5f})angle.setValue(value);
        check((int)field("anchorX")==stableX&&(int)field("anchorY")==stableY,"Slider changes moved the rotation pivot");
        Object options=field("options");check(options.getClass().getField("angle").getFloat(options)==37.5f,"Detailed angle failed");
        int ax=(int)field("anchorX"),ay=(int)field("anchorY");drag(ax+4,ay+4,ax+25,ay+9);
        check((int)field("anchorX")==ax+21&&(int)field("anchorY")==ay+5,"Preview cannot be dragged");
        check(countMessages()==1,"Dragging ghost applied paste prematurely");
        Object plan=field("preview");check((boolean)plan.getClass().getMethod("valid").invoke(plan),"37.5-degree preview invalid");
        Timer.schedule(()->guarded(()->{try{paste();}catch(Exception e){throw new RuntimeException(e);}}),0.8f);
    }
    static void paste()throws Exception{
        capture("clipboard-dragged-37-5-mirrored.png");shortcut(KeyCode.v);update();
        check(countMessages()==2&&Vars.editor.canUndo(),"Ctrl+V did not apply");
        check(!(boolean)call("isActive",new Class<?>[]{}),"Paste did not exit mode");
        check(visible(Vars.ui.editor.find("cryon-editor-team-palette"))&&view.getTool()==before,"Native editor not restored");
        Vars.editor.undo();check(countMessages()==1,"Undo failed");Vars.editor.redo();check(countMessages()==2,"Redo failed");
        capture("clipboard-applied-restored.png");
        // Native display switches govern what is copied; static terrain remains copyable by itself.
        Vars.editor.showFloor=false;Vars.editor.showBuildings=false;Vars.editor.showTerrain=true;
        click("cryon-editor-clipboard-tool");drag(10,10,20,20);click("cryon-editor-clipboard-copy");
        Object clip=field("clipboard");check((int)clip.getClass().getMethod("buildingCount").invoke(clip)==0,"Hidden buildings captured");
        Object opts=field("options");check(!opts.getClass().getField("floors").getBoolean(opts)&&opts.getClass().getField("terrain").getBoolean(opts),"Visible layer flags ignored");
        Block floorBefore=Vars.editor.tile(35,25).floor();int messagesBefore=countMessages();
        drag(14,14,39,29);click("cryon-editor-clipboard-paste");
        check(Vars.editor.tile(36,28).block()==Blocks.stoneWall,"Static terrain was not copied");
        check(Vars.editor.tile(35,25).floor()==floorBefore&&countMessages()==messagesBefore,"Hidden floor/building leaked into paste");
        check(!(boolean)call("isActive",new Class<?>[]{}),"Paste button did not exit");
        // Cancel leaves no mutations and tool MRU still exposes every native tool via More.
        Vars.editor.showFloor=Vars.editor.showBuildings=true;
        click("cryon-editor-clipboard-tool");drag(3,3,8,8);shortcut(KeyCode.c);click("cryon-editor-clipboard-cancel");check(countMessages()==2,"Cancel changed map");
        exclusion();
        for(EditorTool t:EditorTool.all){BaseDialog d=more();Button b=d.find("cryon-editor-tool-choice-"+t.name());b.fireClick();check(view.getTool()==t,"More failed to choose "+t);update();}
        check(Vars.ui.editor.find("cryon-editor-native-tool-spray")!=null,"Recent tool not promoted");
        BaseDialog d=more();Button b=d.find("cryon-editor-tool-choice-clipboard");b.fireClick();click("cryon-editor-clipboard-cancel");
        Vars.ui.editor.build();update();check(named(Vars.ui.editor,"cryon-editor-tool-palette")==1,"Palette duplicated after rebuild");
        click("cryon-editor-clipboard-tool");Vars.ui.editor.build();update();check(!(boolean)call("isActive",new Class<?>[]{}),"Editor rebuild left modal input locked");
        Core.settings.forceSave();Settings persisted=new Settings();persisted.setDataDirectory(data);persisted.load();
        check(persisted.getString("cryon-editor-recent-tools").equals(Core.settings.getString("cryon-editor-recent-tools")),"Recent tools were not persisted");
        Vars.editor.drawBlock=Blocks.oreLead;view.setTool(EditorTool.pencil);
        Vec2 p=point(50,5);InputEvent ev=new InputEvent();ev.type=InputEvent.InputEventType.touchDown;ev.stageX=p.x;ev.stageY=p.y;ev.pointer=0;ev.keyCode=KeyCode.mouseLeft;view.fire(ev);ev=new InputEvent();ev.type=InputEvent.InputEventType.touchUp;ev.stageX=p.x;ev.stageY=p.y;ev.pointer=0;ev.keyCode=KeyCode.mouseLeft;view.fire(ev);
        check(Vars.editor.tile(50,5).overlay()==Blocks.oreLead,"Native brush broken after modal exit");
        Core.graphics.setWindowSize(900,600);
        Timer.schedule(()->guarded(()->{try{small();}catch(Exception e){throw new RuntimeException(e);}}),1f);
    }
    static void exclusion()throws Exception{
        int beforeMessages=countMessages();
        click("cryon-editor-clipboard-tool");drag(10,10,20,20);shortcut(KeyCode.c);click("cryon-editor-clipboard-exclude");click("cryon-editor-clipboard-cancel");
        check(!(boolean)call("isActive",new Class<?>[]{})&&countMessages()==beforeMessages,"Cancel in exclude mode mutated map or failed to exit");
        click("cryon-editor-clipboard-tool");drag(10,10,20,20);shortcut(KeyCode.c);drag(14,14,29,14);click("cryon-editor-clipboard-exclude");
        int ax=(int)field("anchorX"),ay=(int)field("anchorY");drag(25,10,28,12);
        check((int)field("anchorX")==ax&&(int)field("anchorY")==ay,"Exclusion gesture dragged clipboard");
        Object options=field("options");var excluded=(arc.struct.ObjectSet)options.getClass().getField("excluded").get(options);
        check(excluded.contains(Blocks.sand),"Click did not exclude the whole floor type");
        for(int[] point:new int[][]{{26,13},{26,11},{31,16},{27,12}}){input(InputEvent.InputEventType.touchDown,point[0],point[1],KeyCode.mouseLeft);input(InputEvent.InputEventType.touchUp,point[0],point[1],KeyCode.mouseLeft);}
        check(excluded.contains(Blocks.stoneWall)&&excluded.contains(Blocks.oreCopper)&&excluded.contains(Blocks.coreShard)&&excluded.contains(Blocks.message),"Preview type picking failed");
        click("cryon-editor-clipboard-show-floor");click("cryon-editor-clipboard-show-floor");
        Object plan=field("preview");check(plan.getClass().getMethod("blockAt",int.class,int.class).invoke(plan,25,10)==null,"Layer toggles resurrected an excluded type");
        capture("clipboard-exclusion-active.png");click("cryon-editor-clipboard-exclude");
        check(!(boolean)field("excluding"),"Closing exclusion did not restore movement");drag(29,14,29,29);
        check((int)field("anchorY")==25,"Dragging did not resume after exclusion");
        Vars.editor.load(()->{Vars.editor.tile(25,25).setFloor(Blocks.ice.asFloor());Vars.editor.tile(25,25).setBlock(Blocks.titaniumWall,Team.green);Vars.editor.tile(25,25).setOverlay(Blocks.oreLead);});
        click("cryon-editor-clipboard-paste");
        check(Vars.editor.tile(25,25).floor()==Blocks.ice&&Vars.editor.tile(25,25).block()==Blocks.titaniumWall&&Vars.editor.tile(25,25).overlay()==Blocks.oreLead,"Transparent excluded cell overwrote destination");
        check(Vars.editor.tile(34,27).block()==Blocks.conveyor,"Exclusion discarded unselected type");
        check(!(boolean)call("isActive",new Class<?>[]{}),"Excluded paste did not exit");
    }
    static void small()throws Exception{
        update();click("cryon-editor-clipboard-tool");drag(3,3,8,8);shortcut(KeyCode.c);update();
        Table panel=Vars.ui.editor.find("cryon-editor-clipboard-panel");
        check(panel.y>=0&&panel.getTop()<=Vars.ui.editor.getHeight(),"Modal sidebar clipped on small window");
        Vec2 mapOrigin=view.localToAscendantCoordinates(Vars.ui.editor,new Vec2());
        check(panel.getRight()<=mapOrigin.x,"Modal sidebar covers map after toolbar layout change");
        Element cancel=Vars.ui.editor.find("cryon-editor-clipboard-cancel"),paste=Vars.ui.editor.find("cryon-editor-clipboard-paste");
        Vec2 cancelPoint=cancel.localToStageCoordinates(new Vec2()),pastePoint=paste.localToStageCoordinates(new Vec2());
        check(cancelPoint.y>=0&&pastePoint.y>=0&&pastePoint.y+paste.getHeight()<=Core.scene.getHeight(),"Commit/cancel not pinned inside small viewport");
        capture("clipboard-small-sidebar.png");click("cryon-editor-clipboard-cancel");
        check(visible(Vars.ui.editor.find("cryon-editor-team-palette")),"Small-window cancel did not restore tools");
        Log.info("EDITOR_CLIPBOARD_RENDER_OK: toolbar icon/MRU/More, hidden controls, locked map navigation, rectangle/Ctrl+C, mirrored arbitrary-angle draggable ghost, Ctrl+V/button commit and restore, visible-layer/static-wall copy, cancel, undo/redo and editor rebuild");Core.app.exit();
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{
            for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}
            Core.graphics.setFullscreen(false);
            arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());
            Core.graphics.setWindowSize(1280,900);
            Timer.schedule(()->guarded(()->{try{test();}catch(Exception ex){throw new RuntimeException(ex);}}),1f);
        }),3f));mindustry.desktop.DesktopLauncher.main(args);
    }
}
