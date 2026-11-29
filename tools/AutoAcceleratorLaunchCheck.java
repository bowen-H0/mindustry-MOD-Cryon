import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.world.*;import mindustry.world.blocks.campaign.Accelerator;import mindustry.world.blocks.campaign.Accelerator.AcceleratorBuild;import mindustry.world.blocks.power.PowerGraph;

/** Native construction and power gates, same-team control, duplicate guards, persistence and no travel. */
public class AutoAcceleratorLaunchCheck{
 static Fi data;static Accelerator accelerator;static Building processor,second;static AcceleratorBuild target,friend;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void step(){Time.delta=1;Time.time++;processor.updateTile();if(second!=null)second.updateTile();}
 static void fill(AcceleratorBuild b){for(var stack:accelerator.launchBlock.requirements)b.items.set(stack.item,stack.amount);b.progress=1;b.power.status=1;b.updateConsumption();}
 static PowerGraph storage(AcceleratorBuild b,int x,int y){for(int i=0;i<30;i++){Vars.world.tile(x+(i%10)*3,y+(i/10)*3).setBlock(Blocks.batteryLarge,b.team);b.power.graph.addGraph(Vars.world.build(x+(i%10)*3,y+(i/10)*3).power.graph);}PowerGraph graph=b.power.graph;graph.chargeBatteries(graph.getTotalBatteryCapacity());return graph;}

 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();data=new Fi("/tmp/auto-accelerator-launch-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
  var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Content errors");mod.main.getClass().getClassLoader().loadClass("cryon.Script.AutoAcceleratorLaunchScript").getMethod("install").invoke(null);
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.teams.get(Team.malis).cheat=false;Vars.state.rules.defaultTeam=Team.sharded;
  Vars.world.loadGenerator(160,130,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);
  accelerator=(Accelerator)Vars.content.block("cryon-intergalactic-accelerator");
  Vars.world.tile(30,30).setBlock(accelerator,Team.malis);target=(AcceleratorBuild)Vars.world.build(30,30);fill(target);PowerGraph graph=storage(target,39,30);check(graph.getBatteryStored()>=accelerator.powerBufferRequirement,"Fixture has insufficient battery capacity");
  Vars.world.tile(80,30).setBlock(accelerator,Team.sharded);friend=(AcceleratorBuild)Vars.world.build(80,30);fill(friend);storage(friend,89,30);
  Vars.world.tile(20,15).setBlock(Vars.content.block("cryon-java-processor"),Team.malis);processor=Vars.world.build(20,15);processor.configured(null,"auto-accelerator-launch");check(processor.config().equals("auto-accelerator-launch"),"Missing script registration");
  Vars.state.rules.editor=true;step();check(!target.launching,"Editor launched");Vars.state.rules.editor=false;Vars.state.set(State.paused);step();check(!target.launching,"Paused game launched");Vars.state.set(State.playing);processor.enabled=false;step();check(!target.launching,"Disabled processor launched");processor.enabled=true;
  Net net=Vars.net;Vars.net=new Net(null){@Override public boolean client(){return true;}};step();check(!target.launching,"Client consumed launch");Vars.net=net;
  target.enabled=false;step();check(!target.launching,"Disabled accelerator launched");target.enabled=true;
  target.progress=0.99f;step();check(!target.launching,"Unfinished core launched");target.progress=1;
  var first=accelerator.launchBlock.requirements[0];target.items.remove(first.item,1);target.updateConsumption();step();check(!target.launching,"Missing core resource launched");fill(target);
  graph.useBatteries(graph.getBatteryStored()-accelerator.powerBufferRequirement+1);step();check(!target.launching,"Insufficient stored power launched");graph.chargeBatteries(2);
  Vars.world.tile(22,15).setBlock(Vars.content.block("cryon-java-processor"),Team.malis);second=Vars.world.build(22,15);second.configured(null,"auto-accelerator-launch");
  target.items.add(Items.lead,100);float stored=graph.getBatteryStored();var rules=Vars.state.rules;var sector=rules.sector;
  step();check(target.launching&&target.progress==0&&target.items.empty(),"Ready enemy accelerator did not launch immediately with native resource/cargo consumption");check(!friend.launching&&friend.items.total()>0,"Script affected another team");check(Math.abs(graph.getBatteryStored()-(stored-accelerator.powerBufferRequirement))<0.1f,"Power consumed incorrectly or twice");check(Vars.state.rules==rules&&Vars.state.rules.sector==sector,"Launch changed map/sector");
  float remaining=graph.getBatteryStored();step();check(graph.getBatteryStored()==remaining,"Repeated processor tick consumed again");
  SaveIO.write(data.child("launch.msav"));SaveIO.load(data.child("launch.msav"));Vars.state.set(State.playing);processor=Vars.world.build(20,15);second=Vars.world.build(22,15);target=(AcceleratorBuild)Vars.world.build(30,30);step();check(target.launching&&target.items.empty(),"Saved launch failed to resume without payment");
  for(int i=0;i<(int)target.launchDuration()+2;i++)step();check(!target.launching,"Launch never completed");check(target.progress<1&&target.items.empty(),"Launch generated resources or rebuilt a core for free");
  // A new ready core can depart after the first cutscene; the script is not single-use.
  fill(target);graph=target.power.graph;storage(target,39,30);step();check(target.launching,"Second ready launch failed");
  processor.configured(null,"");check(!target.launching,"Switching scripts leaves accelerator stuck launching");
  System.out.println("AUTO_ACCELERATOR_LAUNCH_PASS: ready-immediate same-team launch, editor/pause/client/disabled guards, core/material/battery gates, cargo/native power consumption once with two processors, save/load resume, no map travel, repeat launch and cleanup");
 }
}
