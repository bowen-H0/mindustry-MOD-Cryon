import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.entities.bullet.ArtilleryBulletType;

/** Packaged uranium ammo, native expiry splash/status, ally safety and seven-shell supply. */
public class AfterglowUraniumCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static class Probe extends ItemTurret.ItemTurretBuild{
  Probe(ItemTurret turret){turret.super();}
  void fire(){shoot(peekAmmo());}
 }
 static void index(){
  Vars.state.teams.updateTeamStats();
  for(Team team:new Team[]{Team.sharded,Team.crux}){
   team.data().tree().clear();for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);
  }
 }
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/afterglow-uranium-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");

  ItemTurret turret=(ItemTurret)Vars.content.block("cryon-afterglow-cannon");
  var uranium=Vars.content.item("cryon-uranium");var ashes=Vars.content.item("cryon-ashes-alloy");
  var rad=Vars.content.statusEffect("cryon-radiated");
  check(turret.ammoTypes.size==4&&turret.ammoTypes.containsKey(uranium)&&turret.ammoTypes.containsKey(Items.pyratite)&&turret.ammoTypes.containsKey(Items.blastCompound),"Missing uranium ammo");
  var old=turret.ammoTypes.get(ashes);
  check(old.damage==40&&old.splashDamage==100&&old.fragBullets==5&&turret.shoot.shots==7,"Original cluster ammo changed");
  var shell=turret.ammoTypes.get(uranium);
  check(shell instanceof ArtilleryBulletType&&shell.damage==40&&shell.splashDamage==450&&shell.damage+shell.splashDamage<=500&&shell.splashDamageRadius==80,"Wrong blast behavior");
  check(shell.status==rad&&shell.statusDuration==600&&rad.damage>0,"Radiation status missing");
  check(shell.hitEffect.getClass().getSimpleName().equals("UraniumShellImpact")&&shell.despawnEffect==Fx.none,"Missing large impact effect or duplicate despawn flash");
  check(shell.despawnHit&&!shell.pierce&&!shell.pierceBuilding&&!shell.collidesAir&&shell.collidesGround,"Wrong detonation/collision behavior");
  check(shell.range>=turret.range&&shell.ammoMultiplier==1&&shell.reloadMultiplier==0.4f,"Range or ammo balance mismatch");
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.state.rules.fire=true;Vars.state.rules.env=mindustry.world.meta.Env.terrestrial|mindustry.world.meta.Env.oxygen;
  Vars.world.loadGenerator(120,110,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
  Vars.state.set(mindustry.core.GameState.State.playing);Time.delta=1;
  turret.buildType=()->new Probe(turret);Vars.world.tile(30,30).setBlock(turret,Team.sharded);Probe gun=(Probe)Vars.world.build(30,30);
  check(gun.acceptItem(null,uranium)&&gun.acceptItem(null,ashes)&&!gun.acceptItem(null,Items.copper),"Ammo acceptance mismatch");
  Unit ground=UnitTypes.reign.spawn(Team.crux,600,500),near=UnitTypes.reign.spawn(Team.crux,630,500),
   far=UnitTypes.reign.spawn(Team.crux,850,500),ally=UnitTypes.reign.spawn(Team.sharded,600,500),air=UnitTypes.eclipse.spawn(Team.crux,600,500);
  index();float health=ground.health,nearHealth=near.health,farHealth=far.health,allyHealth=ally.health,airHealth=air.health;
  Bullet intercepted=shell.create(gun,Team.sharded,600,500,0);intercepted.absorbed=true;
  shell.createSplashDamage(intercepted,600,500);intercepted.remove();
  check(Groups.all.count(e->e instanceof Fire)==0&&ground.health==health,"Absorbed shell still detonated");
  Bullet bullet=shell.create(gun,Team.sharded,600,500,0);shell.despawned(bullet);bullet.remove();
  check(ground.health<health&&near.health<nearHealth,"Expiry did not splash multiple ground enemies");
  check(Groups.all.count(e->e instanceof Fire)>15&&Groups.all.count(e->e instanceof Fire)<40,"Missing or unbounded large-area ground fires");
  // Native statuses become queryable on their status update.
  ground.update();near.update();ally.update();air.update();far.update();
  check(ground.hasEffect(rad)&&near.hasEffect(rad)&&ground.hasEffect(StatusEffects.burning),"Splash did not apply radiation");
  check(!far.hasEffect(rad)&&!ally.hasEffect(rad)&&!air.hasEffect(rad),"Radiation leaked outside target layers/team/radius");
  check(far.health==farHealth&&ally.health==allyHealth&&air.health==airHealth,"Blast damaged distant/allied/air unit");
  Groups.bullet.copy().each(Bullet::remove);gun.handleItem(null,uranium);gun.handleItem(null,uranium);gun.handleItem(null,uranium);gun.handleItem(null,uranium);
  check(gun.totalAmmo==4,"Wrong uranium ammo multiplier");gun.rotation=0;gun.targetPos.set(gun.x+200,gun.y);gun.fire();
  Time.setDeltaProvider(()->1f);for(int i=0;i<8;i++)Time.update();
  check(Groups.bullet.count(b->b.owner==gun&&b.type==shell)==1,"Uranium should fire one heavy warhead instead of seven");
  check(gun.totalAmmo==0,"Volley did not consume four uranium");
  System.out.println("AFTERGLOW_URANIUM_PASS: original ammo preserved, uranium supply/single siege warhead, 450 splash/80 radius and bounded 96-radius ignition, 10s native radiation, expiry explosion, ally/air/range safety, large impact effect");
 }
}
