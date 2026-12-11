import arc.*;
import arc.files.Fi;
import arc.graphics.Color;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.net.Net;
import mindustry.world.blocks.environment.*;

public class ArcadiaFloraCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-arcadia-flora-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Content errors");var loader=mod.main.getClass().getClassLoader();
        Class<?> flora=loader.loadClass("cryon.Content.ArcadiaEnvironment");flora.getMethod("configure").invoke(null);
        var planet=Vars.content.planet("cryon-arcadia");String[] names=(String[])flora.getField("names").get(null);int floors=0,plants=0,walls=0;
        for(String name:names){
            var block=Vars.content.block("cryon-arcadia-"+name);check(block!=null,"Missing flora: "+name);
            check(block.shownPlanets.contains(planet)&&block.databaseTabs.contains(planet),"Flora not assigned to Arcadia: "+name);
            check(block.requirements.length==0&&!block.hasBuilding(),"Flora became factory/buildable content: "+name);
            if(block instanceof Floor ground){floors++;check(!ground.isLiquid&&ground.speedMultiplier==1&&ground.decoration!=null,"Floor alters gameplay or lacks matching decoration");}
            else if(block instanceof StaticWall&&!(block instanceof StaticTree)){walls++;check(block.solid&&block.variants==2,"Plant wall is not solid/variant-backed");}
            else{plants++;check(block.breakable,"Plant cannot be removed");}
        }
        check(floors==5&&plants==6&&walls==3,"Wrong flora series count");
        check(Vars.content.block("cryon-arcadia-verdant-carpet").asFloor().wall==Vars.content.block("cryon-arcadia-foliage-wall"),"Floor wall link missing");
        var terrain=loader.loadClass("cryon.Features.ArcadiaSurfaceMesh$Terrain").getConstructor().newInstance();
        Color color=new Color();terrain.getClass().getMethod("getColor",arc.math.geom.Vec3.class,Color.class).invoke(terrain,planet.getStartSector().tile.v,color);
        check(color.equals(Color.valueOf((String)flora.getField("vegetation").get(null))),"Star-map vegetation differs from flora palette");
        var first=Vars.content.sector("cryon-arcadia-verdant-riverside");check(first.alwaysUnlocked&&first.sector==planet.getStartSector(),"Starting sector lost");
        System.out.println("ARCADIA_FLORA_PASS: five removable/editor floors, six alien plants, three solid plant walls, matching decoration and planet tabs, shared teal star-map vegetation, first riverbank site");System.exit(0);
    }
}
