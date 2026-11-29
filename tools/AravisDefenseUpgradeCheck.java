import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.entities.abilities.*;import mindustry.entities.bullet.*;import mindustry.game.*;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.type.*;import mindustry.world.*;import mindustry.world.blocks.defense.ForceProjector;import mindustry.world.blocks.units.RepairTower;

/** Packaged shields absorb real hostile rounds; native healing, power and shield-projector recovery. */
public class AravisDefenseUpgradeCheck{
 static Fi data;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<.01f,message+": "+actual);}
 static <T extends Ability>T ability(Unit u,Class<T> type){for(Ability a:u.abilities)if(type.isInstance(a))return type.cast(a);throw new AssertionError("Missing "+type.getSimpleName()+" on "+u.type.name);}
 static void index(){Vars.state.teams.updateTeamStats();for(Team team:new Team[]{Team.sharded,Team.crux}){team.data().tree().clear();for(Unit u:Groups.unit)if(u.team==team)team.data().tree().insert(u);}Groups.bullet.updatePhysics();}
 static void ticks(Building b,int n){for(int i=0;i<n;i++){Time.delta=1;Time.time++;b.updateConsumption();b.updateTile();}}
 static Bullet round(Team team,float x,float y){return new BasicBulletType(0,100).create(null,team,x,y,180);}
 static void field(Unit u,float max){
  var ability=ability(u,ForceFieldAbility.class);near(ability.max,max,"Wrong field capacity");u.shield=max;
  for(int i=0;i<90;i++)ability.update(u);
  Bullet enemy=round(Team.crux,u.x+10,u.y),friendly=round(Team.sharded,u.x+10,u.y);index();float before=u.shield;ability.update(u);
  check(!enemy.isAdded()&&enemy.absorbed&&friendly.isAdded()&&u.shield<before,"Field did not intercept hostile round safely");friendly.remove();
 }
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();data=new Fi("/tmp/aravis-defense-upgrade-check");Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
  Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
  var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");
  for(Block b:Vars.content.blocks())b.uiIcon=new arc.graphics.g2d.TextureRegion();for(UnitType u:Vars.content.units())u.uiIcon=new arc.graphics.g2d.TextureRegion();mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;
  Vars.world.loadGenerator(180,150,tiles->{tiles.fill();for(Tile t:tiles)t.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);Time.delta=1;
  Unit nitrum=Vars.content.unit("cryon-nitrum").spawn(Team.sharded,300,300);field(nitrum,800);
  Unit moly=Vars.content.unit("cryon-aravis-molybdenite").spawn(Team.sharded,500,300);field(moly,6000);
  Unit hematites=Vars.content.unit("cryon-hematites").spawn(Team.sharded,700,300);hematites.rotation=0;hematites.shield=2400;var arc=ability(hematites,ShieldArcAbility.class);
  for(int i=0;i<90;i++)arc.update(hematites);
  Bullet front=round(Team.crux,hematites.x+arc.radius,hematites.y),rear=round(Team.crux,hematites.x-arc.radius,hematites.y);index();arc.update(hematites);
  check(front.absorbed&&!front.isAdded()&&rear.isAdded(),"Facing shield did not distinguish front and rear");rear.remove();
  var overbear=Vars.content.unit("cryon-aravis-overbear");UnitType missile=overbear.weapons.first().bullet.spawnUnit;Unit protectedMissile=missile.spawn(Team.sharded,900,300);field(protectedMissile,180);
  var usurp=Vars.content.unit("cryon-aravis-usurp");check(!usurp.weapons.first().bullet.spawnUnit.abilities.contains(a->a instanceof ForceFieldAbility),"Other missile type was unintentionally shielded");
  var heavy=Vars.content.unit("cryon-aravis-deter").weapons.first().bullet;
  check(heavy.splashDamage==520&&heavy.splashDamageRadius==44&&heavy.lightning==4&&heavy.lightningDamage==32,"Heavy arc shell missing damage upgrade");
  Bullet impact=heavy.create(null,Team.sharded,1000,600,0);int before=Groups.bullet.size();heavy.hit(impact,1000,600);check(Groups.bullet.size()>before,"Heavy impact created no native lightning");impact.remove();Groups.bullet.copy().each(Bullet::remove);
  RepairTower repair=(RepairTower)Vars.content.block("cryon-aravis-advanced-unit-repairer");ForceProjector shield=(ForceProjector)Vars.content.block("cryon-aravis-force-projector");
  check(repair.techNode!=null&&repair.techNode.parent.content.name.equals("cryon-aravis-unit-repairer")&&shield.techNode!=null,"Missing building research");
  check(repair.shownPlanets.contains(Vars.content.planet("cryon-aravis"))&&shield.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Buildings missing from Aravis");
  Vars.world.tile(45,65).setBlock(repair,Team.sharded);var station=(RepairTower.RepairTowerBuild)Vars.world.build(45,65);
  Unit friend=UnitTypes.reign.spawn(Team.sharded,station.x+30,station.y),enemy=UnitTypes.reign.spawn(Team.crux,station.x+30,station.y),far=UnitTypes.reign.spawn(Team.sharded,station.x+210,station.y);friend.health=enemy.health=far.health=100;index();station.power.status=1;station.refresh=6;ticks(station,2);
  check(station.targets.contains(friend)&&!station.targets.contains(enemy)&&!station.targets.contains(far),"Repair team/range filtering failed");float hp=friend.health;ticks(station,1);near(friend.health-hp,2.4f,"Dry healing failed");station.liquids.add(Liquids.water,20);hp=friend.health;ticks(station,1);near(friend.health-hp,3.6f,"Optional water boost failed");station.power.status=0;hp=friend.health;ticks(station,10);near(friend.health,hp,"Unpowered station kept healing");
  Vars.world.tile(95,75).setBlock(shield,Team.sharded);var projector=(ForceProjector.ForceBuild)Vars.world.build(95,75);projector.power.status=1;ticks(projector,240);projector.broken=false;projector.radscl=1;projector.warmup=1;
  Bullet hostile=round(Team.crux,projector.x+20,projector.y),safe=round(Team.sharded,projector.x+20,projector.y);index();projector.deflectBullets();check(hostile.absorbed&&!hostile.isAdded()&&safe.isAdded()&&projector.buildup>0,"Projected field did not intercept hostile projectile");safe.remove();
  projector.buildup=shield.shieldHealth+10;ticks(projector,1);check(projector.broken,"Projector did not break on overload");projector.buildup=1;ticks(projector,5);check(!projector.broken,"Projector did not recover from cooldown");
  SaveIO.write(data.child("defense.msav"));SaveIO.load(data.child("defense.msav"));Vars.state.set(State.playing);check(Vars.world.build(45,65).block==repair&&Vars.world.build(95,75).block==shield,"Defense buildings failed native save/load");
  System.out.println("ARAVIS_DEFENSE_UPGRADE_PASS: facing shield front/back, Nitrum/Molybdenite/missile native interception, unchanged Usurp, heavy impact lightning, Aravis research, repair team/range/power/water, native projector interception/overload/recovery, save/load");
 }
}
