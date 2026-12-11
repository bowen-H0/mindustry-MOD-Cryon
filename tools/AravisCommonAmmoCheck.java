import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.entities.Puddles;
import mindustry.entities.bullet.LiquidBulletType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.Tile;

public class AravisCommonAmmoCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();}
    static class Probe extends mindustry.world.blocks.defense.turrets.ItemTurret.ItemTurretBuild{
        Probe(mindustry.world.blocks.defense.turrets.ItemTurret type){type.super();}
        void fire(){shoot(peekAmmo());}
    }
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.fire=true;
        Vars.world.loadGenerator(150,120,tiles->{for(int x=0;x<150;x++)for(int y=0;y<120;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        String[] names={"fusillade","fractura","volans","aravis-skyguard","chisel","saxum","afterglow-cannon","arche"};int count=0;
        for(String name:names){
            var type=(mindustry.world.blocks.defense.turrets.ItemTurret)Vars.content.block("cryon-"+name);
            type.buildType=()->new Probe(type);
            for(Item material:new Item[]{Items.pyratite,Items.blastCompound}){
                boolean blast=material==Items.blastCompound;
                var bullet=(mindustry.entities.bullet.BasicBulletType)type.ammoTypes.get(material);
                check(bullet!=null&&bullet.ammoMultiplier==5&&bullet.range+1>=type.range,"Missing common ammo, poor efficiency or insufficient range: "+name);
                check(bullet.backColor.equals(blast?mindustry.graphics.Pal.blastAmmoBack:mindustry.graphics.Pal.lightOrange)&&bullet.frontColor.equals(blast?mindustry.graphics.Pal.blastAmmoFront:mindustry.graphics.Pal.lightishOrange),"Non-vanilla projectile colors: "+name);
                check(bullet.trailColor.equals(bullet.backColor)&&bullet.status==(blast?StatusEffects.blasted:StatusEffects.burning),"Wrong trail/status: "+name);
                check(bullet.collidesAir==type.targetAir&&bullet.collidesGround==type.targetGround,"Lost target layers: "+name);
                if(name.equals("aravis-skyguard"))check(bullet instanceof mindustry.entities.bullet.FlakBulletType&&!bullet.collidesTiles,"AA lost native flak");
                if(name.equals("chisel")||name.equals("saxum")||name.equals("afterglow-cannon"))check(bullet instanceof mindustry.entities.bullet.ArtilleryBulletType&&bullet.despawnHit,"Artillery lost timed detonation");
                if(name.equals("saxum")||name.equals("afterglow-cannon")){
                    check(bullet.fragBullet!=null&&bullet.fragBullets>=3,"Fragment turret lost fragments");
                    var frag=(mindustry.entities.bullet.BasicBulletType)bullet.fragBullet;check(frag.backColor.equals(bullet.backColor)&&frag.frontColor.equals(bullet.frontColor),"Fragments use incorrect colors");
                }
                Vars.world.tile(40,40).setBlock(type,Team.sharded);var gun=(Probe)Vars.world.build(40,40);
                check(gun.acceptItem(null,material),"Common ammo rejected: "+name);
                for(int i=0;i<4;i++)gun.handleItem(null,material);gun.updateConsumption();gun.updateTile();check(gun.hasAmmo(),"Common ammo not usable: "+name);
                int before=gun.totalAmmo;gun.rotation=0;gun.targetPos.set(gun.x+70,gun.y);gun.fire();
                for(int i=0;i<15;i++)Time.update();
                check(gun.totalAmmo<before&&Groups.bullet.contains(b->b.owner==gun&&b.type==bullet),"Actual common ammo firing failed: "+name);
                for(var b:Groups.bullet.copy())b.remove();gun.tile.setAir();count++;
            }
        }
        System.out.println("ARAVIS_COMMON_AMMO_PASS: "+count+" actual ammo load/fire checks across all 8 turrets, 5x supply efficiency, exact vanilla colors including fragments, burn/blast effects, preserved artillery/flak/cluster patterns and target layers");System.exit(0);
    }
}
