import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import java.util.Arrays;import mindustry.*;import mindustry.core.Logic;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.maps.generators.FileMapGenerator;import mindustry.world.blocks.storage.CoreBlock;

/** Verifies canonical campaign maps, optionally comparing newly imported authoring files. */
public class AravisAuthoredMapsCheck{
 static final String[][] maps={{"Ridge.msav","cryon-ridge.msav","cryon-ridge"},{"Dunes.msav","cryon-dunes.msav","cryon-dunes"},{"Checkpoint.msav","cryon-checkpoint.msav","cryon-checkpoint"},{"ashes.msav","cryon-ashes.msav","cryon-ashes"},{"Aegis E.msav","cryon-aravis-aegis.msav","cryon-aravis-aegis"},{"terminus A.msav","cryon-terminus.msav","cryon-terminus"}};
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static long terrain(){long hash=1;for(var t:Vars.world.tiles){hash=hash*31+t.floor().name.hashCode();hash=hash*31+t.block().name.hashCode();hash=hash*31+t.overlay().name.hashCode();hash=hash*31+t.team().id;hash=hash*31+(t.build==null?0:t.build.rotation);}return hash;}
 public static void main(String[] args){try{test(args.length>0&&args[0].equals("packaged"));System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test(boolean packaged)throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Fi data=new Fi("/tmp/aravis-authored-maps-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");Vars.logic=new Logic();
  for(String[] entry:maps){
   Fi imported=new Fi("maps/"+entry[0]);Fi canonical=new Fi("maps/"+entry[1]);
   check(canonical.exists(),"Missing canonical map: "+entry[1]);
   if(imported.exists())check(Arrays.equals(imported.readBytes(),canonical.readBytes()),"Imported map not synchronized: "+entry[0]);
   Fi source=canonical;check(SaveIO.isSaveValid(source),"Invalid authored map: "+entry[0]);SaveIO.load(source);int width=Vars.world.width(),height=Vars.world.height();long hash=terrain();int cores=Groups.build.count(b->b instanceof CoreBlock.CoreBuild);
   check(cores>0,"Map has no cores: "+entry[0]);
   if(packaged){
    var preset=Vars.content.sector(entry[2]);check(preset!=null&&preset.generator instanceof FileMapGenerator,"Missing sector map binding: "+entry[2]);FileMapGenerator generator=(FileMapGenerator)preset.generator;
    check(generator.map.file.name().equals(entry[1]),"Sector reads wrong map file: "+entry[2]);check(Arrays.equals(source.readBytes(),generator.map.file.readBytes()),"Packaged map differs from user source: "+entry[0]);
    SaveIO.load(generator.map.file);check(width==Vars.world.width()&&height==Vars.world.height()&&hash==terrain(),"Campaign terrain/buildings differ from source: "+entry[2]);
   }
   System.out.println("MAP_OK: "+source.name()+" -> "+entry[2]+", "+width+"x"+height+", cores="+cores);
  }
  System.out.println(packaged?"ARAVIS_AUTHORED_MAPS_PASS: six exact canonical files packaged and bound to correct sectors, native load/terrain/building verification":"ARAVIS_AUTHORED_MAPS_SOURCE_PASS: six user maps load successfully, source files untouched");
 }
}
