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

public class FireSprinklerCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        var type=Vars.content.block("cryon-fire-sprinkler");check(type.size==1&&!type.rotate&&!type.hasPower,"Sprinkler size or blind/nonpowered design incorrect");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.fire=true;
        Vars.world.loadGenerator(100,100,tiles->{for(int x=0;x<100;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        Vars.world.tile(50,50).setBlock(type,Team.sharded);var sprinkler=Vars.world.build(50,50);
        check(sprinkler.acceptLiquid(null,Liquids.water)&&!sprinkler.acceptLiquid(null,Liquids.oil),"Incorrect water filter");
        sprinkler.liquids.set(Liquids.water,30);
        for(int i=0;i<120;i++){sprinkler.updateConsumption();sprinkler.updateTile();Time.update();}
        check(sprinkler.liquids.get(Liquids.water)==30,"Idle sprinkler wastes water");
        int[][] points={{55,50},{50,55},{45,50},{50,45},{60,50}};
        for(var p:points)mindustry.entities.Fires.create(Vars.world.tile(p[0],p[1]));
        sprinkler.enabled=false;
        for(int i=0;i<30;i++){sprinkler.updateConsumption();sprinkler.updateTile();Time.update();}
        check(mindustry.entities.Fires.get(55,50).time==0&&sprinkler.liquids.get(Liquids.water)==30,"Disabled sprinkler sprays");
        sprinkler.enabled=true;sprinkler.liquids.clear();
        for(int i=0;i<30;i++){sprinkler.updateConsumption();sprinkler.updateTile();Time.update();}
        check(mindustry.entities.Fires.get(55,50).time==0,"Dry sprinkler extinguishes fires");
        sprinkler.liquids.set(Liquids.water,30);
        for(int i=0;i<40;i++){sprinkler.updateConsumption();sprinkler.updateTile();Time.update();}
        LiquidBulletType waterShot=(LiquidBulletType)type.getClass().getField("waterShot").get(type);
        check(waterShot.getClass()==LiquidBulletType.class&&waterShot.liquid==Liquids.water&&waterShot.puddleSize==6,"Spray must use unchanged native liquid interaction");
        check(Groups.bullet.contains(b->b.type==waterShot),"No physical water projectiles emitted");
        for(var p:points)check(mindustry.entities.Fires.get(p[0],p[1]).time==0,"Sprinkler extinguishes fire without water reaching it");
        check(Math.abs(sprinkler.liquids.get(Liquids.water)-26)<.2,"Active water consumption differs from 6/s");
        for(int i=0;i<300;i++){
            sprinkler.updateConsumption();sprinkler.updateTile();for(var bullet:Groups.bullet.copy())if(bullet.isAdded())bullet.update();Time.update();
        }
        for(int i=0;i<4;i++)check(!mindustry.entities.Fires.has(points[i][0],points[i][1]),"Native water did not reach directional fire "+i);
        check(mindustry.entities.Fires.get(60,50).time==0&&mindustry.entities.Fires.has(60,50),"Water reaches outside its range");
        boolean wet=false;for(var entity:Groups.all)if(entity instanceof Puddle puddle&&puddle.liquid==Liquids.water)wet=true;
        check(wet,"Native water impacts leave no puddles");
        float water=sprinkler.liquids.get(Liquids.water);check(water>0,"Blind sprinkler cannot put out four fires on one tank");
        for(int i=0;i<120;i++){sprinkler.updateConsumption();sprinkler.updateTile();Time.update();}
        check(sprinkler.liquids.get(Liquids.water)==water,"Sprinkler keeps using water after local fire is out");
        System.out.println("FIRE_SPRINKLER_PASS: native 1x1 blind radial design, water-only input, zero idle use, disabled/dry guards, native projectile travel and water puddles, contact-only fire suppression in four directions, range boundary, active consumption and automatic stop");System.exit(0);
    }
}
