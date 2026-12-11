import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.entities.bullet.BasicBulletType;
import java.nio.file.Files;

/** Packaged ammo registration, real turret loading and native hit/status damage. */
public class CausticAmmoCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-caustic-ammo-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"packaged content errors");
        Vars.world.loadGenerator(80,80,tiles->{for(int x=0;x<80;x++)for(int y=0;y<80;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        var caustic=Vars.content.item("cryon-sodium-hydroxide");
        String[] names={"spiral","torrent","vulcan"};
        for(int i=0;i<names.length;i++){
            var turret=(ItemTurret)Vars.content.block("cryon-"+names[i]);var bullet=(BasicBulletType)turret.ammoTypes.get(caustic);
            check(bullet!=null&&bullet.status==StatusEffects.corroded&&bullet.statusDuration==(3+i)*60,"wrong corrosion status/duration");
            check(bullet.range>=turret.range,"ammo falls short of turret range");
            check(bullet.frontColor.g>.9&&bullet.backColor.g>bullet.backColor.r&&bullet.trailLength>0,"missing distinct caustic palette/trail");
            check(turret.ammoTypes.containsKey(Items.graphite)&&turret.ammoTypes.containsKey(Vars.content.item("cryon-sodium")),"existing ammo lost");
            Vars.world.tile(15+i*15,20).setBlock(turret,Team.sharded);
            var build=(ItemTurret.ItemTurretBuild)Vars.world.build(15+i*15,20);
            check(build.acceptItem(build,caustic),"turret refuses hydroxide ammo");build.handleItem(build,caustic);
            check(build.peekAmmo()==bullet&&build.totalAmmo==2,"wrong loaded ammo or ammo multiplier");
            Unit target=UnitTypes.dagger.create(Team.crux);target.set(build.x+40,build.y);target.health=target.maxHealth=10000;
            Bullet shot=bullet.create(build,Team.sharded,build.x,build.y,0);
            float before=target.health;bullet.hitEntity(shot,target,target.health);
            check(target.health<before&&target.hasEffect(StatusEffects.corroded),"hit did not damage/apply corrosion");
            float afterHit=target.health;
            for(int tick=0;tick<60;tick++){Time.delta=1;Time.time++;target.update();}
            check(target.health<afterHit,"corrosion did not cause ongoing damage");
            check(build.useAmmo()==bullet&&build.totalAmmo==1,"native firing ammo consumption failed");
            if(names[i].equals("vulcan"))check(bullet.pierce&&bullet.pierceCap==3,"vulcan lost piercing behavior");
        }
        check(!((ItemTurret)Vars.content.block("cryon-fusillade")).ammoTypes.containsKey(caustic),"Aravis turret unexpectedly modified");
        System.out.println("CAUSTIC_AMMO_PASS: three Cryon turrets, preserved original ammo, full range, distinctive palette/trails, native loading/consumption, real hits with 3/4/5s corrosion and ongoing damage, Vulcan piercing, Aravis unchanged");
    }
}
