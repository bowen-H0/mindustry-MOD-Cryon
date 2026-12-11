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
import mindustry.entities.bullet.*;
import java.nio.file.Files;

public class CrystalDefenseCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static Bullet shot(Unit owner,float amount){
        Bullet b=Bullet.create();b.owner=owner;b.team=Team.crux;b.type=new BasicBulletType(1,amount);
        b.damage=amount;b.buildingDamageMultiplier=1;b.set(owner.x,owner.y);b.rotation(180);return b;
    }
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-crystal-defense-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();Vars.logic=new Logic();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"content errors");var loader=mod.main.getClass().getClassLoader();
        loader.loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(80,80,tiles->{for(int x=0;x<80;x++)for(int y=0;y<80;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        for(String suffix:new String[]{"","-large"}){
            var lattice=Vars.content.block("cryon-perfect-lattice-wall"+suffix);var gamma=Vars.content.block("cryon-gamma-crystal-wall"+suffix);
            check(lattice.health==1&&lattice.size==(suffix.isEmpty()?1:2),"lattice health/size");
            check(lattice.requirements.length==1&&lattice.requirements[0].item==Vars.content.item("cryon-perfect-lattice"),"lattice construction material");
            check(gamma.requirements.length==1&&gamma.requirements[0].item==Vars.content.item("cryon-gamma-crystal"),"gamma construction material");
            check(lattice.techNode!=null&&gamma.techNode!=null,"research missing");
            for(String mode:new String[]{"normal","pierce","splash","bullet"}){
                Vars.world.tile(20,20).setBlock(lattice,Team.sharded);Building wall=Vars.world.build(20,20);
                Unit attacker=UnitTypes.dagger.create(Team.crux);attacker.set(wall.x+60,wall.y);
                for(int i=0;i<100;i++){
                    if(mode.equals("pierce"))wall.damagePierce(49.99f);
                    else if(mode.equals("splash"))wall.damage(Team.crux,49.99f);
                    else if(mode.equals("bullet"))wall.collision(shot(attacker,49.99f));
                    else wall.damage(49.99f);
                }
                check(wall.isValid()&&wall.health==1,"subthreshold damage accumulated: "+mode);
                if(mode.equals("pierce"))wall.damagePierce(50);
                else if(mode.equals("splash"))wall.damage(Team.crux,50);
                else if(mode.equals("bullet"))wall.collision(shot(attacker,50));else wall.damage(50);
                check(!wall.isValid(),"50 damage did not destroy lattice: "+mode);
            }
            Vars.world.tile(30,30).setBlock(gamma,Team.sharded);Building wall=Vars.world.build(30,30);
            Unit attacker=UnitTypes.dagger.spawn(Team.crux,wall.x+64,wall.y);attacker.health=10000;
            Vars.state.teams.updateTeamStats();Team.crux.data().tree().clear();Team.crux.data().tree().insert(attacker);
            float before=attacker.health;Time.time+=30;
            wall.collision(shot(attacker,10));check(attacker.health<before,"retaliation failed to hit attacker");
            float after=attacker.health;wall.collision(shot(attacker,10));check(attacker.health==after,"retaliation cooldown bypassed");
            Time.time+=21;wall.collision(shot(attacker,10));check(attacker.health<after,"retaliation did not resume");
            check(wall.health==gamma.health-30,"incoming damage lost");attacker.remove();
            var laser=(LaserBulletType)gamma.getClass().getField("retaliation").get(gamma);
            check(laser.colors[1].g>laser.colors[1].r&&laser.colors[1].g>laser.colors[1].b,"retaliation is not green");
        }
        Unit first=Vars.content.unit("cryon-eon").create(Team.sharded),second=Vars.content.unit("cryon-eon").create(Team.sharded);
        var hit=first.getClass().getMethod("recordBarrierHit",float.class);var fade=first.getClass().getMethod("fadeBarrierHits",float.class);
        hit.invoke(first,0f);hit.invoke(first,90f);hit.invoke(first,180f);hit.invoke(first,270f);
        float[] strengths=(float[])first.getClass().getField("barrierStrengths").get(first);
        int active=0;for(float value:strengths)if(value>0)active++;check(active==4,"simultaneous directions overwritten");
        fade.invoke(first,20f);hit.invoke(first,45f);int older=0;for(float value:strengths)if(value==.5f)older++;
        check(older==4,"new hit erased older directions");
        for(float value:(float[])second.getClass().getField("barrierStrengths").get(second))check(value==0,"impact state shared between units");
        for(int i=0;i<100;i++)hit.invoke(first,i*17f);check(strengths.length==8,"unbounded impact history");
        fade.invoke(first,40f);for(float value:strengths)check(value==0,"impacts did not expire");
        float health=first.health;first.rawDamage(100);check(Math.abs(first.health-(health-10))<1,"shield damage reduction changed");
        System.out.println("CRYSTAL_DEFENSE_PASS: materials/research, both footprints at 1 HP, 49.99 absorption and exact-50 destruction through direct/piercing/splash/bullets, green laser retaliation/cooldown, independent eight-direction shield impacts/fading and 90% reduction");
    }
}
