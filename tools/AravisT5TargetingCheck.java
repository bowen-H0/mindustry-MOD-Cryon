import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.gen.*;import mindustry.net.Net;import mindustry.ai.types.GroundAI;import mindustry.ai.types.MissileAI;

/** Real air contact/death warhead, mixed-layer blast and homing fragments; native T5 pellet interception. */
public class AravisT5TargetingCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void index(){Vars.state.teams.updateTeamStats();for(Team t:new Team[]{Team.sharded,Team.crux,Team.green}){t.data().tree().clear();for(Unit u:Groups.unit)if(u.team==t)t.data().tree().insert(u);}Groups.bullet.updatePhysics();}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/aravis-t5-targeting-check"));Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
  Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;
  Vars.world.loadGenerator(160,120,tiles->{tiles.fill();for(var t:tiles)t.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);Time.delta=1;
  Unit mech=Vars.content.unit("cryon-aravis-molybdenite").spawn(Team.sharded,400,400);mech.controller(new GroundAI());Unit air=UnitTypes.eclipse.spawn(Team.crux,500,400);index();
  check(mech.type.targetAir&&mech.type.targetGround&&((GroundAI)mech.controller()).findTarget(mech.x,mech.y,mech.range(),true,true)==air,"Mech cannot acquire aircraft");
  var pellet=mech.type.weapons.first().bullet;Bullet shot=pellet.create(mech,Team.sharded,air.x,air.y,0);check(shot.collides(air)&&!pellet.pierce&&!pellet.pierceBuilding,"Pellet air collision or no-pierce behavior wrong");float hp=air.health;shot.collision(air,air.x,air.y);check(air.health<hp,"Dragon Breath failed to damage aircraft");Groups.bullet.copy().each(Bullet::remove);mech.remove();air.remove();
  Unit tank=Vars.content.unit("cryon-aravis-overbear").spawn(Team.sharded,400,400);tank.controller(new GroundAI());
  air=UnitTypes.eclipse.spawn(Team.crux,650,400);Unit ground=UnitTypes.reign.spawn(Team.crux,655,400),friendly=UnitTypes.eclipse.spawn(Team.sharded,500,300);index();
  check(tank.type.targetAir&&tank.type.targetGround&&((GroundAI)tank.controller()).findTarget(tank.x,tank.y,tank.range(),true,true)!=null,"Tank cannot acquire targets");
  for(var gun:tank.type.weapons)check(gun.bullet.collidesAir&&gun.bullet.collidesGround,"T5 main/aux weapon lacks dual-purpose targeting");
  var launch=tank.type.weapons.first().bullet;var missileType=launch.spawnUnit;var warhead=missileType.weapons.first().bullet;check(missileType.targetAir&&missileType.targetGround&&warhead.collidesAir&&warhead.fragBullet.collidesAir,"Missile chain is ground-only");
  tank.aimX=air.x;tank.aimY=air.y;launch.create(tank,Team.sharded,tank.x,tank.y,0);Unit missile=Groups.unit.find(u->u.type==missileType);check(missile!=null&&missile.controller() instanceof MissileAI,"Native missile/shooter creation regressed");((TimedKillc)missile).time(11);
  missile.set(friendly.x,friendly.y);index();((MissileAI)missile.controller()).updateMovement();check(!missile.dead&&missile.isAdded(),"Missile detonated against friendly aircraft");
  Unit ally=UnitTypes.eclipse.spawn(Team.green,800,400);Vars.state.rules.tags.put("cryon-allied-teams",Integer.toString(Team.green.id));missile.set(ally);index();((MissileAI)missile.controller()).updateMovement();check(!missile.dead,"Missile detonated against allied aircraft");
  missile.set(air);index();float airHp=air.health,groundHp=ground.health,friendHp=friendly.health;((MissileAI)missile.controller()).updateMovement();check(missile.dead||!missile.isAdded(),"Missile passed through hostile aircraft without detonating");
  Bullet blast=Groups.bullet.find(b->b.type==warhead);check(blast!=null,"Air contact did not create warhead");blast.update();check(air.health<airHp&&ground.health<groundHp,"Air detonation missed air or ground splash target");check(friendly.health==friendHp,"Warhead damaged friendly aircraft");
  check(Groups.bullet.count(b->b.type==warhead.fragBullet)==20,"Airburst did not release all 20 homing fragments");
  Bullet fragment=Groups.bullet.find(b->b.type==warhead.fragBullet);check(fragment.collides(air)&&fragment.collides(ground)&&!fragment.collides(friendly),"Homing fragment collision layers incorrect");float after=air.health;fragment.collision(air,air.x,air.y);check(air.health<after,"Fragment failed to hit aircraft");
  check(!Vars.content.unit("cryon-aravis-usurp").targetAir,"T3 targeting unintentionally changed");
  System.out.println("ARAVIS_T5_TARGETING_PASS: mech acquisition/native air pellet hit/no-pierce; tank main and auxiliary AA; guided shielded missile actual air-contact detonation, friendly/allied safety, mixed-layer blast, 20 air-capable homing fragments, T3 unchanged");
 }
}
