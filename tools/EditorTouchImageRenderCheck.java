import arc.*;import arc.files.Fi;import arc.graphics.*;import arc.input.KeyCode;import arc.math.geom.Vec2;import arc.scene.*;import arc.scene.event.*;import arc.scene.ui.*;import arc.util.*;import java.lang.reflect.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Platform;import mindustry.editor.*;import mindustry.game.*;import mindustry.game.EventType.*;import mindustry.io.MapIO;import mindustry.ui.FileChooser.FileChooserParams;import mindustry.ui.dialogs.BaseDialog;

/** Real Scene touch routing, nonzero first pointers, multitouch/cancel and native PNG save callbacks. */
public class EditorTouchImageRenderCheck{
 static Fi data;static Class<?> tool;static MapView view;static FileChooserParams pending;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void guard(Runnable action){try{action.run();}catch(Throwable t){Log.err(t);System.exit(1);}}
 static Object get(String name)throws Exception{Field f=tool.getDeclaredField(name);f.setAccessible(true);return f.get(null);}
 static Object call(String name,Class<?>[] types,Object...args)throws Exception{Method m=tool.getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(null,args);}
 static void update()throws Exception{Core.scene.act();Vars.ui.editor.validate();call("update",new Class<?>[]{});}
 static Vec2 point(int x,int y)throws Exception{Method m=MapView.class.getDeclaredMethod("unproject",int.class,int.class);m.setAccessible(true);Vec2 local=((Vec2)m.invoke(view,x,y)).cpy();float scale=Reflect.<Float>get(MapView.class,view,"zoom")*Math.min(view.getWidth(),view.getHeight())/Vars.editor.width();return view.localToStageCoordinates(local.add(scale/2,scale/2));}
 static Vec2 toScreen(Vec2 stage){return Core.scene.getViewport().project(stage.cpy());}
 static Vec2 screen(int x,int y)throws Exception{return toScreen(point(x,y));}
 static void down(int x,int y,int pointer,KeyCode button)throws Exception{Vec2 p=screen(x,y);Core.scene.touchDown(Math.round(p.x),Math.round(p.y),pointer,button);}
 static void drag(int x,int y,int pointer)throws Exception{Vec2 p=screen(x,y);Core.scene.touchDragged(Math.round(p.x),Math.round(p.y),pointer);}
 static void up(int x,int y,int pointer,KeyCode button)throws Exception{Vec2 p=screen(x,y);Core.scene.touchUp(Math.round(p.x),Math.round(p.y),pointer,button);}
 static void tap(String name){Core.scene.act();Vars.ui.editor.validate();Core.scene.draw();Button b=Vars.ui.editor.find(name);check(b!=null,"Missing touch action "+name);Vec2 p=toScreen(b.localToStageCoordinates(new Vec2(b.getWidth()/2,b.getHeight()/2)));Core.scene.touchDown(Math.round(p.x),Math.round(p.y),2,KeyCode.mouseLeft);Core.scene.touchUp(Math.round(p.x),Math.round(p.y),2,KeyCode.mouseLeft);}

 static long signature(){long result=1;for(var tile:Vars.world.tiles){result=result*31+tile.floorID();result=result*31+tile.blockID();result=result*31+tile.overlayID();result=result*31+tile.team().id;}return result;}
 static void capture(String name){for(Element e:Core.scene.root.getChildren())if(e instanceof Dialog d&&d.isShown()){d.clearActions();d.color.a=1;}Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child(name));}
 interface Saved{void accept(Pixmap image)throws Exception;}
 static void export(String name,Saved saved)throws Exception{
  Platform previous=Vars.platform;pending=null;
  Vars.platform=new Platform(){@Override public void showFileChooser(FileChooserParams params){pending=params;}};
  try{tap("cryon-editor-clipboard-save-image");}finally{Vars.platform=previous;}
  check(pending!=null&&!pending.open&&pending.extensions.length==1&&pending.extensions[0].equals("png"),"Native PNG save chooser was not used");Fi out=data.child(name);pending.handleChooseResult(out);Timer.schedule(()->guard(()->{try{check(out.exists(),"Native save handler did not write file");saved.accept(PixmapIO.readPNG(out));}catch(Exception e){throw new RuntimeException(e);}}),1f);
 }
 static void run()throws Exception{
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");tool=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Features.EditorSelectionTool");
  Vars.ui.editor.show();Vars.ui.editor.clearActions();Vars.editor.beginEdit(60,50);view=Vars.ui.editor.getView();
  Vars.editor.load(()->{for(int x=24;x<=34;x++)for(int y=20;y<=27;y++)Vars.editor.tile(x,y).setFloor(Blocks.sand.asFloor());Vars.editor.tile(24,27).setFloor(Blocks.ice.asFloor());Vars.editor.tile(28,24).setBlock(Blocks.stoneWall);Vars.editor.tile(27,25).setOverlay(Blocks.oreCopper);Vars.editor.tile(26,23).setBlock(Blocks.message,Team.blue);Vars.editor.tile(31,25).setBlock(Blocks.coreShard,Team.crux);});
  Timer.schedule(()->guard(()->{try{select();}catch(Exception e){throw new RuntimeException(e);}}),1f);
 }
 static void select()throws Exception{
  update();tap("cryon-editor-clipboard-tool");update();check((boolean)call("isActive",new Class<?>[]{}),"Touch toolbar did not enter selection");
  long before=signature();float zoom=Reflect.get(MapView.class,view,"zoom"),ox=Reflect.get(MapView.class,view,"offsetx"),oy=Reflect.get(MapView.class,view,"offsety");
  down(24,20,3,KeyCode.unknown);check((int)get("activePointer")==3,"Nonzero desktop touch pointer not captured");
  down(45,40,0,KeyCode.mouseLeft);drag(50,42,0);up(50,42,0,KeyCode.mouseLeft);check((int)get("x2")==24&&(boolean)get("dragging"),"Second finger stole or ended selection");
  drag(34,27,3);up(34,27,3,KeyCode.unknown);check((int)get("x1")==24&&(int)get("y1")==20&&(int)get("x2")==34&&(int)get("y2")==27&&(int)get("activePointer")==-1,"Touch rectangle coordinates incorrect: "+get("x1")+","+get("y1")+" -> "+get("x2")+","+get("y2")+" pointer="+get("activePointer"));
  view.pan(0,0,500,400);view.zoom(200,1000);update();check(Reflect.<Float>get(MapView.class,view,"zoom")==zoom&&Reflect.<Float>get(MapView.class,view,"offsetx")==ox&&Reflect.<Float>get(MapView.class,view,"offsety")==oy,"Touch navigation was not frozen");check(signature()==before,"Selection painted the map");capture("touch-selection.png");
  export("touch-selection-map.png",raw->{
   check(raw.width==11&&raw.height==8,"PNG resolution is not 1 pixel per tile");check(raw.get(0,0)==Blocks.ice.mapColor.rgba(),"Saved image is upside down or uses texture pixels");check(raw.get(2,4)==Team.blue.color.rgba(),"Building team color missing in saved PNG");raw.dispose();check((boolean)call("isActive",new Class<?>[]{})&&signature()==before,"Export exited modal or changed map");afterRaw(before);
  });
 }
 static void afterRaw(long before)throws Exception{
  // A save dialog owns Escape; it must not cancel the underlying clipboard.
  BaseDialog dialog=new BaseDialog("Save image");dialog.show();var keyboard=Core.input.getKeyboard();keyboard.keyDown(KeyCode.escape);call("update",new Class<?>[]{});keyboard.keyUp(KeyCode.escape);keyboard.postUpdate();check((boolean)call("isActive",new Class<?>[]{}),"Saving dialog Escape canceled clipboard");dialog.hide(null);update();
  tap("cryon-editor-clipboard-copy");check(get("preview")!=null,"Touch Copy did not create preview");update();
  down(28,24,4,null);drag(43,34,4);up(43,34,4,null);check((int)get("anchorX")==39&&(int)get("anchorY")==30,"Touch preview drag failed");
  down(43,34,5,KeyCode.unknown);int ax=(int)get("anchorX"),ay=(int)get("anchorY");Core.scene.cancelTouchFocus((Element)get("shield"));check(!(boolean)get("dragging")&&(int)get("activePointer")==-1,"Canceled touch stayed captured");check((int)get("anchorX")==ax&&(int)get("anchorY")==ay,"Canceled touch jumped preview off map");
  tap("cryon-editor-clipboard-exclude");update();down(43,34,1,KeyCode.unknown);up(43,34,1,KeyCode.unknown);Object opts=get("options");check(((arc.struct.ObjectSet)opts.getClass().getField("excluded").get(opts)).contains(Blocks.stoneWall),"Touch exclusion failed");tap("cryon-editor-clipboard-exclude");
  tap("cryon-editor-clipboard-flip-x");tap("cryon-editor-clipboard-rotate");update();
  export("touch-preview-rotated.png",transformed->{check(transformed.width==8&&transformed.height==11,"Transformed preview PNG dimensions incorrect");transformed.dispose();afterRotated(before,opts);});
 }
 static void afterRotated(long before,Object opts)throws Exception{
  Slider slider=Vars.ui.editor.find("cryon-editor-clipboard-angle");slider.setValue(37f);update();check(Math.abs(opts.getClass().getField("angle").getFloat(opts)-37)<0.1f,"Fine rotation slider failed");capture("touch-preview.png");
  export("touch-preview-37.png",arbitrary->{check(arbitrary.width>8&&arbitrary.height>8,"Arbitrary-angle PNG did not export current preview");arbitrary.dispose();finish(before);});
 }
 static void finish(long before)throws Exception{
  check(signature()==before,"Preview transforms or exports changed map");tap("cryon-editor-clipboard-paste");check(!(boolean)call("isActive",new Class<?>[]{}),"Touch Paste did not exit selection");check(signature()!=before,"Touch Paste did not apply preview");Vars.editor.flushOp();Vars.editor.undo();check(signature()==before,"Native undo did not restore touch paste");
  call("beginSelect",new Class<?>[]{});down(25,22,7,KeyCode.unknown);drag(29,25,7);tap("cryon-editor-clipboard-cancel");check(!(boolean)call("isActive",new Class<?>[]{})&&(int)get("activePointer")==-1,"Touch cancel retained capture");
  call("beginSelect",new Class<?>[]{});down(25,22,1,KeyCode.unknown);drag(26,23,1);up(26,23,1,KeyCode.unknown);tap("cryon-editor-clipboard-copy");down(26,23,6,KeyCode.mouseLeft);drag(30,27,6);up(30,27,6,KeyCode.mouseLeft);tap("cryon-editor-clipboard-cancel");check(signature()==before,"Cancel changed map");
  Log.info("EDITOR_TOUCH_IMAGE_RENDER_PASS: real Scene touch input on desktop, arbitrary primary pointer/unknown/null buttons, ignored second finger, canceled touch recovery, touch-only copy/drag/exclusion/flip/rotate/slider/paste/cancel, native PNG chooser/colors/preview, saving dialog isolation and undo");Core.app.exit();
 }
 public static void main(String[] args){
  data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo"));repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guard(()->{for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1280,900);try{run();}catch(Exception ex){throw new RuntimeException(ex);}}),3f));mindustry.desktop.DesktopLauncher.main(args);
 }
}
