import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.type.*;import mindustry.world.*;import mindustry.world.blocks.storage.CoreBlock;

/** Real upgrade placement, player spawn, repair/combat safety, autonomous core engineer and save/load. */
public class AravisT3CoreCheck{
 static Fi data;static Building processor;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void ticks(int n){for(int i=0;i<n;i++){Time.delta=1;Time.time++;Vars.state.teams.updateTeamStats();processor.updateTile();}}
 static boolean engineer(Unit u){return u.team==Team.sharded&&u.flag>=7300000000000d&&!u.dead&&u.isAdded();}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();data=new Fi("/tmp/aravis-t3-core-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
  var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");ClassLoader loader=mod.main.getClass().getClassLoader();
  for(Block b:Vars.content.blocks())b.uiIcon=new arc.graphics.g2d.TextureRegion();for(UnitType u:Vars.content.units())u.uiIcon=new arc.graphics.g2d.TextureRegion();loader.loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);loader.loadClass("cryon.Features.PlanetTraits").getMethod("configure").invoke(null);Timer.instance().clear();
  CoreBlock t2=(CoreBlock)Vars.content.block("cryon-core-dominion"),t3=(CoreBlock)Vars.content.block("cryon-core-hegemony");UnitType drone=Vars.content.unit("cryon-aravis-praetor");
  check(t3!=null&&t3.size==5&&t3.size==t2.size+1&&!t3.isFirstTier&&t3.unitType==drone,"Wrong third-tier core definition");
  check(t3.itemCapacity==18000&&t3.unitCapModifier==72&&t3.health>t2.health&&t3.armor>t2.armor,"Core progression invalid");
  check(t3.techNode!=null&&t3.techNode.parent.content==t2&&t3.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Missing Aravis core research");
  check(drone.coreUnitDock&&!drone.isEnemy&&!drone.lowAltitude&&drone.buildSpeed>t2.unitType.buildSpeed&&drone.itemCapacity>t2.unitType.itemCapacity,"Engineering unit progression invalid");
  Item uranium=Vars.content.item("cryon-uranium");check(drone.mineTier>=uranium.hardness&&drone.mineItems.contains(uranium),"New engineer cannot mine uranium");check(drone.supportsEnv(mindustry.world.meta.Env.terrestrial|mindustry.world.meta.Env.scorching),"New engineer lacks Aravis heat adaptation");
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=200;Vars.state.rules.logicUnitControl=true;
  Vars.world.loadGenerator(140,120,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);
  Tile center=Vars.world.tile(55,55);center.setBlock(t2,Team.sharded);check(t3.canReplace(t2),"New core cannot replace Dominion");for(var stack:t3.requirements)center.build.items.add(stack.item,stack.amount*2);check(t3.canPlaceOn(center,Team.sharded,0),"Native upgrade placement rejects T3 core");
  Vars.world.tile(35,35).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(35,35);processor.configured(null,"core-command");ticks(31);check(Groups.unit.count(AravisT3CoreCheck::engineer)==1,"Missing T2 engineer before upgrade");
  center.setBlock(t3,Team.sharded);ticks(650);check(Groups.unit.count(AravisT3CoreCheck::engineer)==1&&Groups.unit.find(AravisT3CoreCheck::engineer).type==drone,"Core-command upgrade duplicated or retained old engineer");
  Vars.player=Player.create();Vars.player.team(Team.sharded);CoreBlock.playerSpawn(center,Vars.player);check(Vars.player.unit().type==drone&&Vars.player.unit().spawnedByCore,"Player did not spawn in T3 engineer");Vars.player.unit().remove();Vars.player.clearUnit();
  Vars.world.tile(75,50).setBlock(Blocks.copperWall,Team.sharded);Vars.world.tile(80,50).setBlock(Blocks.copperWall,Team.crux);Building friend=Vars.world.build(75,50),enemy=Vars.world.build(80,50);friend.health=friend.maxHealth*.5f;enemy.health=1f;
  var bulletType=drone.weapons.first().bullet;Bullet shot=bulletType.create(null,Team.sharded,friend.x,friend.y,0);float hp=friend.health;bulletType.hitTile(shot,friend,friend.x,friend.y,hp,false);check(friend.health>hp,"T3 engineer failed to repair building");enemy.collision(shot);check(enemy.isValid()&&enemy.health==1f,"T3 engineer damages enemy buildings");
  SaveIO.write(data.child("hegemony.msav"));SaveIO.load(data.child("hegemony.msav"));Vars.state.set(State.playing);processor=Vars.world.build(35,35);ticks(61);check(Vars.world.build(55,55).block==t3&&Groups.unit.count(AravisT3CoreCheck::engineer)==1,"Core or one-engineer assignment failed save/load");
  System.out.println("ARAVIS_T3_CORE_PASS: 5x5 native Dominion upgrade, research, storage/cap progression, uranium mining/heat, player spawn, one-per-core engineer migration, allied building healing/enemy building immunity, real save/load");
 }
}
