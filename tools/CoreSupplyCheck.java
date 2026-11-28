import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.world.*;import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

/** Native cross-planet core inventory, shared storage, authority/authoring guards and save/load. */
public class CoreSupplyCheck{
 static Fi data;static Building processor;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static CoreBuild core(int x,int y){return (CoreBuild)Vars.world.build(x,y);}
 static void ticks(int count){for(int i=0;i<count;i++){Time.delta=1f;Time.time++;processor.updateTile();}}
 static void filled(CoreBuild core){for(var item:Vars.content.items())if(!item.hidden)check(core.items.get(item)>=core.storageCapacity,"Missing/underfilled "+item.name);}
 static void world(){
  Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;
  Vars.world.loadGenerator(120,100,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
  Vars.state.set(State.playing);Vars.world.tile(30,30).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(30,30);processor.configured(null,"core-supply");
 }
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();data=new Fi("/tmp/core-supply-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();

  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  Vars.logic=new Logic();world();
  Vars.world.tile(50,50).setBlock(Blocks.coreShard,Team.sharded);CoreBuild first=core(50,50);
  Vars.world.tile(95,50).setBlock(Blocks.coreShard,Team.crux);CoreBuild enemy=core(95,50);
  Vars.world.tile(75,75).setBlock(Blocks.coreShard,Team.green);CoreBuild ally=core(75,75);
  Vars.state.rules.planet=Vars.content.planet("cryon-aravis");Vars.state.rules.coreIncinerates=true;
  first.items.clear();enemy.items.clear();ally.items.clear();
  Vars.state.rules.editor=true;ticks(61);check(first.items.total()==0,"Editor supplied items");Vars.state.rules.editor=false;
  Vars.state.set(State.paused);ticks(61);check(first.items.total()==0,"Paused world supplied items");Vars.state.set(State.playing);
  processor.enabled=false;ticks(61);check(first.items.total()==0,"Disabled processor supplied items");processor.enabled=true;
  Net previous=Vars.net;Vars.net=new Net(null){@Override public boolean client(){return true;}};ticks(61);check(first.items.total()==0,"Client independently supplied items");Vars.net=previous;
  ticks(1);filled(first);check(first.items.get(Items.beryllium)==first.storageCapacity,"Other-planet Erekir item not supplied");
  check(first.items.get(Vars.content.item("cryon-uranium"))==first.storageCapacity,"Aravis uranium missing");
  check(first.items.get(Vars.content.item("cryon-rhenium"))==first.storageCapacity,"Porphyra resource missing");
  for(var item:Vars.content.items())if(item.hidden)check(first.items.get(item)==0,"Internal placeholder supplied");
  check(enemy.items.total()==0&&ally.items.total()==0,"Supplied another team's core");
  check(first.items.get(Items.copper)<100000,"Incineration capacity used as storage capacity");
  first.items.remove(Items.copper,37);ticks(58);check(first.items.get(Items.copper)==first.storageCapacity-37,"Refill interval ignored");ticks(2);filled(first);
  first.items.set(Items.lead,first.storageCapacity+11);ticks(61);check(first.items.get(Items.lead)==first.storageCapacity+11,"Supply deleted surplus items");
  int base=first.storageCapacity;Vars.world.tile(53,50).setBlock(Blocks.vault,Team.sharded);first.onProximityUpdate();
  check(first.storageCapacity>base,"Native linked storage capacity did not increase");ticks(61);filled(first);
  check(Vars.world.build(53,50).items==first.items,"Linked vault lost shared inventory");
  Vars.world.tile(75,50).setBlock(Blocks.coreFoundation,Team.sharded);first.onProximityUpdate();CoreBuild second=core(75,50);second.onProximityUpdate();ticks(61);filled(first);filled(second);
  SaveIO.write(data.child("supply.msav"));SaveIO.load(data.child("supply.msav"));Vars.state.set(State.playing);processor=Vars.world.build(30,30);first=core(50,50);first.items.remove(Items.beryllium,100);ticks(1);filled(first);
  processor.configured(null,"");first.items.remove(Items.copper,25);int stopped=first.items.get(Items.copper);ticks(120);check(first.items.get(Items.copper)==stopped,"Removed script kept supplying");
  // Changing processor ownership follows its own team rather than defaultTeam.
  processor.changeTeam(Team.green);processor.configured(null,"core-supply");ticks(1);filled(core(75,75));check(core(95,50).items.total()==0,"Enemy core received supplies");
  world();ticks(1);Vars.world.tile(50,50).setBlock(Blocks.coreShard,Team.sharded);ticks(61);filled(core(50,50));
  System.out.println("CORE_SUPPLY_PASS: all real resources including other planets, native/linked/shared capacity, no placeholder items, same-team ownership, 1s refill, incineration cap, no surplus loss, editor/pause/disable/client guards, actual save/load and later-built cores");
 }
}
