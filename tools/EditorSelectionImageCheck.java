package mindustry.editor;

import arc.*;import arc.files.Fi;import arc.graphics.*;import arc.mock.*;import arc.util.*;import cryon.Features.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.game.Team;import mindustry.net.Net;

/** PNG dimensions/colors/orientation, visible layers, transforms, exclusion, partial cores and no edits. */
public class EditorSelectionImageCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void equal(Pixmap a,Pixmap b){check(a.width==b.width&&a.height==b.height,"Image size changed");for(int y=0;y<a.height;y++)for(int x=0;x<a.width;x++)check(a.get(x,y)==b.get(x,y),"Pixel differs "+x+","+y);}
 public static void main(String[] args)throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/editor-selection-image-check"));Core.bundle=I18NBundle.createEmptyBundle();Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.init();Vars.logic=new Logic();Vars.editor=new MapEditor();Vars.editor.renderer=new EditorClipboardCheck.NoGraphicsRenderer();Vars.editor.beginEdit(50,40);Vars.state.rules.editor=false;
  Blocks.stone.mapColor.set(Color.valueOf("555577"));Blocks.sand.mapColor.set(Color.valueOf("dabb77"));Blocks.ice.mapColor.set(Color.valueOf("aaddff"));Blocks.water.mapColor.set(Color.valueOf("2255bb"));Blocks.dirt.mapColor.set(Color.valueOf("886644"));Blocks.stoneWall.mapColor.set(Color.valueOf("998899"));Blocks.oreCopper.mapColor.set(Color.valueOf("dd8844"));
  Vars.editor.load(()->{
   Vars.editor.tile(5,6).setFloor(Blocks.sand.asFloor());Vars.editor.tile(12,6).setFloor(Blocks.ice.asFloor());Vars.editor.tile(5,11).setFloor(Blocks.water.asFloor());Vars.editor.tile(12,11).setFloor(Blocks.dirt.asFloor());
   Vars.editor.tile(6,7).setBlock(Blocks.stoneWall);Vars.editor.tile(7,7).setOverlay(Blocks.oreCopper);Vars.editor.tile(8,8).setBlock(Blocks.message,Team.blue);Vars.editor.tile(8,8).build.configured(null,"selection image");Vars.editor.tile(10,9).setBlock(Blocks.coreShard,Team.crux);
  });
  String before=EditorClipboardCheck.signature();EditorClipboard.Options options=new EditorClipboard.Options();Pixmap raw=EditorSelectionImage.create(Vars.editor,5,6,12,11,options);
  check(raw.width==8&&raw.height==6,"Not one pixel per tile");check(raw.get(0,0)==Blocks.water.mapColor.rgba()&&raw.get(7,0)==Blocks.dirt.mapColor.rgba()&&raw.get(0,5)==Blocks.sand.mapColor.rgba()&&raw.get(7,5)==Blocks.ice.mapColor.rgba(),"PNG corner orientation/colors incorrect");
  check(raw.get(1,4)==Blocks.stoneWall.mapColor.rgba(),"Natural wall color missing");check(raw.get(2,4)==Blocks.oreCopper.mapColor.rgba(),"Ore color missing");check(raw.get(3,3)==Team.blue.color.rgba(),"Building team color missing");
  for(int y=8;y<=10;y++)for(int x=9;x<=11;x++)check(raw.get(x-5,11-y)==Team.crux.color.rgba(),"Multiblock footprint color missing");
  Pixmap reversed=EditorSelectionImage.create(Vars.editor,12,11,5,6,options);equal(raw,reversed);reversed.dispose();
  Pixmap decoded=PixmapIO.readPNG(EditorSelectionImage.encode(raw));equal(raw,decoded);decoded.dispose();
  options.blocks=options.terrain=false;Pixmap floor=EditorSelectionImage.create(Vars.editor,5,6,12,11,options);check(floor.get(3,3)!=Team.blue.color.rgba()&&floor.get(1,4)!=Blocks.stoneWall.mapColor.rgba(),"Hidden layer leaked into image");floor.dispose();
  options.floors=false;options.blocks=true;Pixmap building=EditorSelectionImage.create(Vars.editor,5,6,12,11,options);check(building.get(0,0)==0&&building.get(1,4)==0&&building.get(3,3)==Team.blue.color.rgba(),"Hidden floors/terrain are not transparent");building.dispose();
  options.floors=options.terrain=options.blocks=true;EditorClipboard clip=EditorClipboard.copy(Vars.editor,5,6,12,11,options);var plan=clip.plan(Vars.editor,22,20,options);Pixmap preview=EditorSelectionImage.create(plan,22,20);equal(raw,preview);preview.dispose();
  options.angle=90;Pixmap rotated=EditorSelectionImage.create(clip.plan(Vars.editor,22,20,options),22,20);check(rotated.width==6&&rotated.height==8,"Rotated image size incorrect");for(int y=0;y<raw.height;y++)for(int x=0;x<raw.width;x++)check(raw.get(x,y)==rotated.get(y,raw.width-1-x),"PNG rotation does not match selected shape");rotated.dispose();
  options.angle=0;options.flipX=true;Pixmap flipped=EditorSelectionImage.create(clip.plan(Vars.editor,22,20,options),22,20);for(int y=0;y<raw.height;y++)for(int x=0;x<raw.width;x++)check(raw.get(x,y)==flipped.get(raw.width-1-x,y),"PNG horizontal flip incorrect");flipped.dispose();
  options.flipX=false;options.angle=37;Pixmap arbitrary=EditorSelectionImage.create(clip.plan(Vars.editor,22,20,options),22,20);check(arbitrary.get(0,0)==0&&arbitrary.width>raw.width,"Arbitrary-angle background is not transparent");arbitrary.dispose();
  options.angle=0;options.excluded.add(Blocks.message);Pixmap excluded=EditorSelectionImage.create(clip.plan(Vars.editor,22,20,options),22,20);check(excluded.get(3,3)!=Team.blue.color.rgba(),"Excluded building exported");excluded.dispose();
  Pixmap partial=EditorSelectionImage.create(Vars.editor,9,8,9,9,new EditorClipboard.Options());check(partial.width==1&&partial.height==2&&partial.get(0,0)==Team.crux.color.rgba()&&partial.get(0,1)==Team.crux.color.rgba(),"Image export loses partial multiblock tiles");partial.dispose();
  check(EditorClipboardCheck.signature().equals(before),"Image export edited map/configuration/history");new Fi("/tmp/editor-selection-image-check/selection.png").writeBytes(EditorSelectionImage.encode(raw),false);raw.dispose();
  System.out.println("EDITOR_SELECTION_IMAGE_PASS: one pixel per tile, PNG round-trip/orientation, floor/wall/ore/team/full and partial building colors, hidden layers/transparency, preview/90-degree/arbitrary-angle/flip/exclusion, no map mutations");System.exit(0);
 }
}
