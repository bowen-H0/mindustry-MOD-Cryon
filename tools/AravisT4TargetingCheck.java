import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.game.*;import mindustry.gen.*;import mindustry.net.Net;import mindustry.ai.types.GroundAI;

/** Native target acquisition, air collision, mixed-layer splash and air-capable lightning. */
public class AravisT4TargetingCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void index(){Vars.state.teams.updateTeamStats();for(Team t:new Team[]{Team.sharded,Team.crux}){t.data().tree().clear();for(Unit u:Groups.unit)if(u.team==t)t.data().tree().insert(u);}Groups.bullet.updatePhysics();}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/aravis-t4-targeting-check"));Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
  Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;
  Vars.world.loadGenerator(120,110,tiles->{tiles.fill();for(var t:tiles)t.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);Time.delta=1;
  for(String name:new String[]{"hematites","aravis-deter"}){
   Groups.unit.copy().each(Unit::remove);Groups.bullet.copy().each(Bullet::remove);
   var type=Vars.content.unit("cryon-"+name);check(type.targetAir&&type.targetGround,"Unit cannot target both layers: "+name);
   Unit owner=type.spawn(Team.sharded,400,400);owner.controller(new GroundAI());
   Unit air=UnitTypes.eclipse.spawn(Team.crux,500,400);index();
   check(((GroundAI)owner.controller()).findTarget(owner.x,owner.y,owner.range(),true,true)==air,"AI cannot acquire aircraft: "+name);
   Unit ground=UnitTypes.reign.spawn(Team.crux,510,400),friend=UnitTypes.reign.spawn(Team.sharded,510,400);index();
   var shell=type.weapons.first().bullet;check(shell.collides&&shell.collidesAir&&shell.collidesGround,"Projectile collision layers incorrect");
   Bullet round=shell.create(owner,Team.sharded,air.x,air.y,0);check(round.collides(air)&&round.collides(ground)&&!round.collides(friend),"Native collision filtering failed");
   float airHp=air.health,groundHp=ground.health,friendHp=friend.health;round.collision(air,air.x,air.y);
   check(air.health<airHp&&ground.health<groundHp,"Air impact did not damage aircraft and nearby ground target: "+name);
   check(friend.health==friendHp,"Air impact damaged friendly ground unit");
   if(name.equals("aravis-deter"))check(Groups.bullet.contains(b->b.type==Bullets.damageLightning&&b.type.collidesAir&&b.type.collidesGround),"Artillery arcs still use ground-only lightning");
   Groups.bullet.copy().each(Bullet::remove);air.remove();ground.remove();index();
   Unit singleGround=UnitTypes.reign.spawn(Team.crux,500,400);index();
   check(((GroundAI)owner.controller()).findTarget(owner.x,owner.y,owner.range(),true,true)==singleGround,"Ground targeting regressed: "+name);
  }
  check(!Vars.content.unit("cryon-aravis-usurp").targetAir,"T3 unintentionally gained AA");
  System.out.println("ARAVIS_T4_TARGETING_PASS: Hematites/Deter native air acquisition, ground acquisition, air/ground collisions, air impact mixed-layer splash, friendly safety and air-capable lightning; other tiers unchanged");
 }
}
