import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.entities.bullet.*;
import java.nio.file.Files;

public class GammaAmmoCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();for(Team team:new Team[]{Team.sharded,Team.crux}){team.data().tree().clear();for(Unit u:Groups.unit)if(u.team==team)team.data().tree().insert(u);}}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-gamma-ammo-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        Core.atlas=new arc.graphics.g2d.TextureAtlas(){@Override public AtlasRegion find(String name){return new AtlasRegion();}@Override public boolean has(String name){return false;}};
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();Vars.logic=new Logic();
        Vars.netServer=new NetServer();Vars.netClient=new NetClient();
        var mod=Vars.mods.locateMod("cryon");mod.main.init();check(!mod.hasContentErrors(),"content errors");
        Vars.world.loadGenerator(160,160,tiles->{for(int x=0;x<160;x++)for(int y=0;y<160;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        Time.delta=1;var crystal=Vars.content.item("cryon-gamma-crystal");
        float previousRadius=0,previousLifetime=0;
        for(String name:new String[]{"meteor","rainburst","railgun"}){
            var turret=(ItemTurret)Vars.content.block("cryon-"+name);var type=turret.ammoTypes.get(crystal);
            check(type!=null&&type.range>=turret.range,"gamma ammo missing or short range: "+name);
            var prison=(BulletType)type.getClass().getField("prison").get(type);
            float radius=prison.getClass().getField("pullRadius").getFloat(prison);
            check(radius>previousRadius&&prison.lifetime>previousLifetime,"prison strength does not scale with turret tier");previousRadius=radius;previousLifetime=prison.lifetime;
            check(type.hitColor.g>type.hitColor.r&&type.hitColor.g>type.hitColor.b,"gamma rays are not green");
            check(prison.damage==0&&prison.splashDamage==0,"prison unexpectedly deals damage");
            Vars.world.tile(20,20).setBlock(turret,Team.sharded);var gun=(ItemTurret.ItemTurretBuild)Vars.world.build(20,20);
            check(gun.acceptItem(gun,crystal),"turret refuses gamma crystal");gun.handleItem(gun,crystal);check(gun.peekAmmo()==type,"wrong loaded ammo");
            Unit enemy=UnitTypes.dagger.spawn(Team.crux,400,400);enemy.health=enemy.maxHealth=10000;
            Unit ally=UnitTypes.dagger.spawn(Team.sharded,410,400);index();
            Bullet source=type.create(gun,Team.sharded,200,200,180);
            check(Groups.bullet.find(b->b.type==prison)==null,"miss generated a prison");
            type.hitEntity(source,enemy,enemy.health);
            Bullet field=Groups.bullet.find(b->b.type==prison);check(field!=null,"actual hit did not generate prison");
            // A hit binds immediately, even if the unit moves out of the field before its first update.
            enemy.set(field.x+radius*3,field.y);enemy.vel.set(8,0);index();prison.update(field);
            check(enemy.dst(field)<=radius*.38f+.01f&&enemy.vel.x<=0,"forced spatial leash failed: "+name);
            check(ally.x==410&&ally.y==400&&ally.vel.isZero(),"allied unit restrained");
            check(!enemy.hasEffect(StatusEffects.unmoving)&&!enemy.disarmed(),"prison disabled movement/weapons through a status");
            float health=enemy.health;field.time=field.lifetime;field.update();check(!field.isAdded()&&enemy.health==health,"prison failed to expire safely");
            enemy.remove();ally.remove();source.remove();
            if(name.equals("meteor"))check(!type.collidesGround,"meteor gamma now attacks ground");
        }
        var critical=(PowerTurret)Vars.content.block("cryon-critical");var main=critical.shootType;
        check(mod.main.getClass().getClassLoader().loadClass("cryon.Type.CriticalBulletType").isInstance(main),"runtime critical projectile was not installed");
        check(!main.pierce&&!main.pierceBuilding&&main.pierceCap<=0,"critical main projectile still pierces");
        check(main.spawnBullets.size==12,"critical companion projectiles lost");
        for(var sub:main.spawnBullets)check(!sub.pierce&&!sub.pierceBuilding&&sub.pierceCap<=0,"critical companion still pierces");
        check(main.splashDamage==2400&&main.damage==24000,"unrequested critical damage changes");
        var rail=(ItemTurret)Vars.content.block("cryon-railgun");check(rail.ammoTypes.get(Vars.content.item("cryon-cryo-alloy")).reloadMultiplier==20,"cryo scatter form lost");
        System.out.println("GAMMA_AMMO_PASS: real mod init, three turrets/material loading, scaled green spatial prisons, full range, no traps on misses, immediate forced leash, allies/weapons preserved, safe expiration, runtime critical main and twelve satellites non-piercing, prior rail scatter retained");
    }
}
