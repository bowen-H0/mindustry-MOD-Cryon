import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.game.*;import mindustry.gen.*;import mindustry.net.Net;import mindustry.world.*;import mindustry.world.blocks.defense.turrets.*;import mindustry.entities.bullet.*;

/** Packaged supply/target layers/range and stronger late ammunition for all seven older turrets. */
public class AravisAmmoProgressionCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
 static float power(BulletType b){return (b.collides?b.damage:0)+b.splashDamage+(b.fragBullet==null?0:b.fragBullets*(b.fragBullet.damage+b.fragBullet.splashDamage));}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/aravis-ammo-check"));Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
  Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
  check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;
  Vars.world.loadGenerator(120,110,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});Vars.state.set(mindustry.core.GameState.State.playing);
  String[][] roster={
   {"fusillade","copper","steel","hard-steel","ashes-alloy"},
   {"chisel","copper","hard-steel","ashes-alloy","uranium"},
   {"saxum","nickel","hard-steel","uranium"},
   {"fractura","nickel","hard-steel","ashes-alloy","uranium"},
   {"volans","ferrum","steel","hard-steel","uranium"},
   {"aravis-skyguard","ferrum","steel","hard-steel","uranium"},
   {"arche","coal","ashes-alloy","uranium"}};
  int added=0;
  for(String[] entry:roster){
   ItemTurret turret=(ItemTurret)Vars.content.block("cryon-"+entry[0]);
   Vars.world.tile(30,30).setBlock(turret,Team.sharded);var gun=(ItemTurret.ItemTurretBuild)Vars.world.build(30,30);
   var base=turret.ammoTypes.get(entry[1].equals("coal")?Items.coal:entry[1].equals("copper")?Items.copper:Vars.content.item("cryon-"+entry[1]));
   check(base!=null&&turret.ammoTypes.size==entry.length+1&&turret.ammoTypes.containsKey(Items.pyratite)&&turret.ammoTypes.containsKey(Items.blastCompound),"Missing or unexpected ammo for "+entry[0]);
   for(int i=2;i<entry.length;i++){
    var item=Vars.content.item("cryon-"+entry[i]);BulletType ammo=turret.ammoTypes.get(item);
    check(ammo!=null&&gun.acceptItem(null,item),"Ammo rejected by "+entry[0]+": "+entry[i]);
    check(power(ammo)>power(base),"Advanced ammo not stronger: "+entry[0]+"/"+entry[i]);
    check(ammo.range+1f>=turret.range+ammo.rangeChange,"Ammo cannot reach upgraded range: "+entry[0]+"/"+entry[i]);
    if(!turret.targetAir)check(!ammo.collidesAir,"Ground turret ammo hits air");
    if(!turret.targetGround)check(ammo.collidesAir&&!ammo.collidesGround&&!ammo.collidesTiles,"AA ammo hits ground");
    if(entry[i].equals("uranium"))check(ammo.status==Vars.content.statusEffect("cryon-radiated"),"Uranium lacks radiation");
    int before=gun.totalAmmo;gun.handleItem(null,item);check(gun.totalAmmo>before,"Ammo supply adds no usable rounds");
    added++;
   }
  }
  var early=(ItemTurret)Vars.content.block("cryon-fusillade");var hard=early.ammoTypes.get(Vars.content.item("cryon-hard-steel"));
  var diffuse=(ItemTurret)Blocks.diffuse;var oxide=diffuse.ammoTypes.get(Items.oxide);
  check(power(hard)*early.shoot.shots*60/early.reload<=power(oxide)*diffuse.shoot.shots*60/diffuse.reload,"Small rapid turret exceeds Erekir Diffuse raw damage benchmark");
  var sky=(ItemTurret)Vars.content.block("cryon-aravis-skyguard");var u=sky.ammoTypes.get(Vars.content.item("cryon-uranium"));var disperse=(ItemTurret)Blocks.disperse;
  check(power(u)*sky.shoot.shots*60/sky.reload<=power(disperse.ammoTypes.get(Items.tungsten))*disperse.shoot.shots*60/disperse.reload,"AA exceeds native Disperse benchmark");
  System.out.println("ARAVIS_AMMO_PROGRESSION_PASS: "+added+" ammo entries, all seven turrets accept supply, stronger upgrades, native target layers, advertised range, radiation, Erekir Diffuse/Disperse benchmarks");
 }
}
