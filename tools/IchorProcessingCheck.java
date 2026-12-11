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

public class IchorProcessingCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        var ichor=Vars.content.liquid("cryon-ichor");var oil=Liquids.arkycite;
        check(ichor.flammability>=4&&ichor.explosiveness>=3&&!ichor.blockReactive,"Ichor not volatile or unsafe in intact transport");
        check(oil==Liquids.arkycite&&Vars.content.liquid("cryon-aromatic-oil")==null&&oil.flammability==.4f,"Output must reuse unchanged vanilla Erekir arkycite");
        var type=(mindustry.world.blocks.production.GenericCrafter)Vars.content.block("cryon-ichor-neutralizer");
        check(type.size==3&&type.outputLiquid.liquid==oil&&Math.abs(type.outputLiquid.amount*60-20)<.01,"Wrong neutralizer output");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.fire=true;Vars.state.rules.unitCap=100;
        Vars.world.loadGenerator(120,120,tiles->{for(int x=0;x<120;x++)for(int y=0;y<120;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        var poolFloor=Vars.content.block("cryon-ichor-pool").asFloor();
        check(poolFloor.isLiquid&&poolFloor.liquidDrop==ichor&&poolFloor.status==ichor.effect&&poolFloor.variants==3&&poolFloor.drownTime>0,"Ichor liquid floor configuration incorrect");
        Vars.world.tile(90,20).setFloor(poolFloor);Vars.world.tile(90,20).setBlock(Blocks.mechanicalPump,Team.sharded);
        var pump=Vars.world.build(90,20);pump.onProximityUpdate();
        for(int i=0;i<60;i++){pump.updateConsumption();pump.updateTile();Time.update();}
        check(pump.liquids.get(ichor)>0,"Native pump cannot extract Ichor from pool floor");
        var conduit=Vars.content.block("cryon-aeolian-conduit");
        for(int x=30;x<=36;x++)Vars.world.tile(x,50).setBlock(conduit,Team.sharded,0);
        Vars.world.tile(38,50).setBlock(Blocks.liquidTank,Team.sharded);
        for(int i=0;i<3600;i++){
            Vars.world.build(30,50).liquids.set(ichor,24);
            for(int x=30;x<=36;x++){var pipe=Vars.world.build(x,50);pipe.updateConsumption();pipe.updateTile();check(pipe.isValid()&&pipe.health==pipe.maxHealth,"Stored Ichor attacked conduit");}
            var tank=Vars.world.build(38,50);tank.updateConsumption();tank.updateTile();check(tank.health==tank.maxHealth,"Stored Ichor attacked tank");Time.update();
        }
        for(var entity:Groups.all)check(!(entity instanceof Puddle)&&!(entity instanceof Fire),"Sealed Ichor escaped or ignited during transport");
        check(Groups.bullet.isEmpty()&&Vars.world.build(38,50).liquids.get(ichor)>0,"Stored Ichor emitted arcs or failed native transport");
        Vars.world.tile(80,50).setBlock(type,Team.sharded);
        var processor=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)Vars.world.build(80,50);
        check(processor.acceptLiquid(null,ichor)&&!processor.acceptLiquid(null,Liquids.oil)&&processor.acceptItem(null,Items.lead),"Wrong processor input filter");
        processor.liquids.set(ichor,80);processor.items.set(Items.lead,20);processor.power.status=1;
        for(int i=0;i<61;i++){processor.updateConsumption();processor.updateTile();Time.update();}
        check(processor.items.get(Items.lead)==18&&processor.liquids.get(oil)>20&&processor.liquids.get(oil)<21,"Lead/oil production mismatch");
        processor.liquids.set(oil,80);float stored=processor.liquids.get(ichor);int lead=processor.items.get(Items.lead);
        for(int i=0;i<120;i++){processor.updateConsumption();processor.updateTile();Time.update();}
        check(processor.isValid()&&processor.liquids.get(ichor)==stored&&processor.items.get(Items.lead)==lead,"Blocked oil outlet does not pause safely");
        processor.liquids.set(oil,0);processor.items.set(Items.lead,0);stored=processor.liquids.get(ichor);processor.updateConsumption();processor.updateTile();
        check(processor.efficiency==0&&processor.liquids.get(ichor)==stored,"Missing lead still consumes Ichor");
        Vars.world.tile(40,80).setBlock(Vars.content.block("cryon-infestation-reactor"),Team.sharded);
        Vars.world.tile(43,80).setBlock(Blocks.titaniumWall,Team.sharded);var wall=Vars.world.build(43,80);float hp=wall.health;
        Puddles.deposit(wall.tile,ichor,60);ichor.update(Puddles.get(wall.tile));check(wall.health<hp&&Puddles.get(wall.tile)!=null,"Removed containment still protects surrounding structures");
        ichor.getClass().getField("burstInterval").setFloat(ichor,10000);ichor.getClass().getField("arcInterval").setFloat(ichor,1);ichor.getClass().getField("wanderInterval").setFloat(ichor,1);
        Puddles.deposit(Vars.world.tile(105,90),ichor,60);Puddle source=Puddles.get(Vars.world.tile(105,90));ichor.update(source);
        var arc=(mindustry.entities.bullet.BulletType)ichor.getClass().getField("arc").get(ichor);
        check(Groups.bullet.contains(b->b.type==arc),"Escaped Ichor emitted no real lightning damage bullets");
        check(mindustry.entities.Fires.get(source.tile)==null,"Escaped Ichor ignited itself");
        boolean moved=false;for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)if(dx!=0||dy!=0){var p=Puddles.get(Vars.world.tile(105+dx,90+dy));if(p!=null&&p.liquid==ichor)moved=true;}
        check(moved&&source.amount<60,"Escaped Ichor does not wander by moving its own liquid");
        for(int i=0;i<90;i++){source.amount=60;ichor.update(source);Time.update();}
        for(var entity:Groups.all)check(!(entity instanceof Fire),"Ichor arcs or wandering ignited a fire without an external source");
        Puddles.deposit(source.tile,Liquids.slag,10);
        check(mindustry.entities.Fires.get(source.tile)!=null,"External hot liquid could not ignite flammable Ichor");
        System.out.println("ICHOR_PROCESSING_PASS: no passive containment, one minute of safe native conduit/tank transport, exact lead/Ichor/oil recipe, vanilla Erekir arkycite, safe output blockage and missing lead, outside corrosion, no spontaneous ignition, external ignition, real electric arcs and mass-transferring random wandering");System.exit(0);
    }
}
