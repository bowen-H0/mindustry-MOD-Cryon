import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.maps.generators.PlanetGenerator;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.environment.OreBlock;
import mindustry.world.blocks.production.*;
import java.util.ArrayDeque;

/** Packaged uranium registration/research/mining and reproducible, reachable desert deposits. */
public class AravisUraniumCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){try{run();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
    static void run()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/aravis-uranium-check"));Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        ClassLoader loader=Vars.mods.locateMod("cryon").main.getClass().getClassLoader();
        Item uranium=Vars.content.item("cryon-uranium");OreBlock ore=(OreBlock)Vars.content.block("cryon-ore-uranium");
        check(uranium!=null&&uranium.hardness==5&&uranium.radioactivity>0f,"Uranium item/properties missing");
        check(ore!=null&&ore.itemDrop==uranium&&ore.variants==1,"Ore does not produce uranium");
        check((boolean)loader.loadClass("cryon.Content.CryonItems").getMethod("belongsTo",String.class,String.class).invoke(null,"uranium","cryon-aravis"),"Missing planet whitelist");
        for(Item item:Vars.content.items())item.uiIcon=new arc.graphics.g2d.TextureRegion();
        for(Block block:Vars.content.blocks())block.uiIcon=new arc.graphics.g2d.TextureRegion();
        loader.loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);
        Planet planet=Vars.content.planet("cryon-aravis");
        check(uranium.techNode!=null&&uranium.techNode.parent.content.name.equals("cryon-nickel"),"Research parent incorrect");
        check(uranium.shownPlanets.contains(planet),"Uranium missing from Aravis database");
        Vars.logic=new Logic();Vars.state.rules=new Rules();
        Vars.world.loadGenerator(64,64,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
        Tile anchor=Vars.world.tile(20,20);for(int dx=-1;dx<=2;dx++)for(int dy=-1;dy<=2;dy++)Vars.world.tile(20+dx,20+dy).setOverlay(ore);
        BurstDrill drill=(BurstDrill)Vars.content.block("cryon-aravis-impact-drill");
        check(drill.canMine(anchor)&&drill.canPlaceOn(anchor,Team.sharded,0),"Impact drill cannot mine uranium");
        check(!((Drill)Vars.content.block("cryon-extension-drill")).canMine(anchor),"Low-tier drill mines uranium");
        anchor.setBlock(drill,Team.sharded);var build=(BurstDrill.BurstDrillBuild)anchor.build;
        check(build.dominantItem==uranium&&build.dominantItems==16,"Uranium footprint not detected");
        Time.delta=1f;
        for(int tick=0;tick<Math.ceil(drill.drillTime)+2;tick++){
            build.power.status=1f;build.liquids.set(Liquids.water,30f);build.updateConsumption();build.updateTile();Time.time+=1f;
        }
        check(build.items.get(uranium)==16,"Powered/watered drill failed to produce uranium batch");
        PlanetGenerator generator=(PlanetGenerator)loader.loadClass("cryon.Generator.AravisPlanetGenerator").getConstructor().newInstance();
        planet.generator=generator;long first=0;
        for(int i=0;i<9;i++){
            Vars.logic.reset();Sector sector=planet.sectors.get(i==8?0:i);Vars.state.rules=new Rules();Vars.state.rules.sector=sector;Vars.state.rules.planet=planet;
            Vars.world.loadGenerator(192,192,tiles->generator.generate(tiles,sector,new WorldParams()));
            boolean[] visited=new boolean[192*192];ArrayDeque<Tile> queue=new ArrayDeque<>();Tile start=Vars.world.tile(96,42);queue.add(start);visited[start.array()]=true;
            int reachable=0,total=0;java.util.Set<String> resources=new java.util.HashSet<>();while(!queue.isEmpty()){
                Tile tile=queue.remove();if(tile.overlay()==ore)reachable++;if(tile.overlay().itemDrop!=null)resources.add(tile.overlay().name);
                for(int d=0;d<4;d++){Tile next=tile.nearby(d);if(next!=null&&!next.solid()&&!visited[next.array()]){visited[next.array()]=true;queue.add(next);}}
            }
            long hash=1;for(Tile tile:Vars.world.tiles){if(tile.overlay()==ore)total++;hash=hash*31+tile.floorID();hash=hash*31+tile.blockID();hash=hash*31+tile.overlayID();}
            for(String name:new String[]{"cryon-ore-ferrum","ore-copper","ore-coal","cryon-ore-manganese","cryon-ore-nickel"})check(resources.contains(name),"Existing resource missing: "+name);
            check(reachable>0,"No reachable uranium in sector "+sector.id);if(i==0)first=hash;if(i==8)check(hash==first,"Generation changed across repeat loads");
            System.out.println("PASS sector "+sector.id+": uranium="+total+", reachable="+reachable);
        }
        System.out.println("ARAVIS_URANIUM_PASS: packaged ore/item, Aravis research/database, tier gating, 16-item mining batch, eight sector seeds/repeatability and reachable deposits");
    }
}
