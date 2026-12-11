import arc.*;
import arc.files.Fi;
import arc.graphics.Color;
import arc.math.geom.Vec3;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.Planets;
import mindustry.graphics.g3d.HexMesher;
import mindustry.net.Net;
import java.nio.file.Files;

public class ArcadiaPlanetCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-arcadia-check-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"content errors");
        var planet=Vars.content.planet("cryon-arcadia");var star=Vars.content.planet("cryon-caerion");
        check(planet!=null&&star!=null&&planet.parent==star&&planet.solarSystem==star&&star.solarSystem==star&&star.parent==Planets.sun,"planet/system hierarchy");
        check(star.visible&&!star.accessible&&!star.isLandable()&&!star.hasGrid()&&star.sectors.isEmpty()&&star.generator==null,"star acquired gameplay");
        check(planet.visible&&planet.accessible&&planet.isLandable()&&planet.hasGrid(),"Arcadia campaign grid missing");
        var first=Vars.content.sector("cryon-arcadia-verdant-riverside");
        check(first!=null&&first.planet==planet&&first.sector==planet.getStartSector()&&first.alwaysUnlocked&&first.showHidden,"First sector is not the visible unlocked starting site");
        check(!planet.allowLaunchToNumbered&&!planet.allowSectorInvasion,"Unrequested numbered campaign expansion");
        check(star.radius>planet.radius*20&&star.bloom&&!star.hasAtmosphere&&star.lightColor.b>star.lightColor.r,"blue supergiant properties");
        check(planet.hasAtmosphere&&planet.atmosphereColor.b>planet.atmosphereColor.r&&planet.atmosphereColor.g>planet.atmosphereColor.r,"pale cyan atmosphere");
        check(planet.meshLoader!=null&&planet.cloudMeshLoader!=null,"visual mesh loaders missing");
        HexMesher terrain=(HexMesher)mod.main.getClass().getClassLoader().loadClass("cryon.Features.ArcadiaSurfaceMesh$Terrain").getConstructor().newInstance();
        java.util.Set<Integer> palette=new java.util.HashSet<>();
        int ocean=0,land=0,teal=0,rock=0;float high=0;Color color=new Color(),again=new Color();
        for(int i=0;i<2000;i++){
            double y=1-2*(i+.5)/2000.0,angle=i*2.399963229728653,r=Math.sqrt(1-y*y);Vec3 p=new Vec3((float)(Math.cos(angle)*r),(float)y,(float)(Math.sin(angle)*r));
            float height=terrain.getHeight(p);check(Float.isFinite(height)&&height>=0&&height<.25f,"invalid young terrain relief");
            terrain.getColor(p,color);palette.add(color.rgba());terrain.getColor(p,again);check(color.equals(again),"non-deterministic terrain colors");
            Vec3 neighbor=p.cpy().add(.002f,-.001f,.001f).nor();
            check(Math.abs(height-terrain.getHeight(neighbor))<.012f,"abrupt surface height change");
            if(height==0)ocean++;else{land++;if(color.g>color.r*1.15f)teal++;if(color.r>color.g*.95f&&color.g>color.b)rock++;high=Math.max(high,height);}
        }
        check(ocean>300&&land>300&&teal>50&&rock>50&&high>.03,"missing oceans/teal plants/warm-grey rock provinces: "+ocean+"/"+land+"/"+teal+"/"+rock);
        check(palette.size()==4,"terrain palette is not restricted to four colors: "+palette.size());
        check(Vars.content.sectors().count(s->s.planet==planet)==1&&!Vars.content.sectors().contains(s->s.planet==star),"Unexpected named sectors");
        terrain.getColor(first.sector.tile.v,color);
        check(color.equals(Color.valueOf("438d7a"))&&terrain.getHeight(first.sector.tile.v)>0,"First sector not on vegetated land");
        int riverTiles=0;
        var continent=terrain.getClass().getMethod("continent",Vec3.class);
        for(var tile:mindustry.graphics.g3d.PlanetGrid.create(6).tiles){
            if(tile.v.dst(first.sector.tile.v)<.14f&&(Float)continent.invoke(terrain,tile.v)>.51f){
                terrain.getColor(tile.v,color);if(color.equals(Color.valueOf("315c70")))riverTiles++;
            }
        }
        check(riverTiles>=2,"No visible inland river beside first sector: "+riverTiles);
        System.out.println("ARCADIA_PLANET_PASS: blue-supergiant hierarchy, one unlocked named campaign site on a vegetated riverbank, four-color palette, smooth neighboring heights, coherent ocean/teal plains/warm-grey mountain height bands, cyan atmosphere and cloud loader");
    }
}
