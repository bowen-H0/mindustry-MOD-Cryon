import arc.*;
import arc.files.Fi;
import arc.graphics.Color;
import arc.math.geom.Vec3;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.core.*;
import mindustry.graphics.g3d.HexMesher;
import mindustry.net.Net;
import mindustry.type.Planet;
import java.nio.file.Files;
import java.util.*;

public class PlanetSurfaceStylesCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Fi data=new Fi(Files.createTempDirectory("cryon-all-surfaces-").toFile());Core.settings=new Settings();Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
        Core.atlas=new arc.graphics.g2d.TextureAtlas(){@Override public AtlasRegion find(String n){return new AtlasRegion();}@Override public boolean has(String n){return false;}};
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();Vars.logic=new Logic();Vars.netServer=new NetServer();Vars.netClient=new NetClient();
        var mod=Vars.mods.locateMod("cryon");mod.main.init();check(!mod.hasContentErrors(),"mod content errors");var loader=mod.main.getClass().getClassLoader();
        Class<?> terrainType=loader.loadClass("cryon.Features.SmoothPlanetSurfaceMesh$Terrain"),profileType=loader.loadClass("cryon.Features.SmoothPlanetSurfaceMesh$Profile");
        Class<?> styles=loader.loadClass("cryon.Features.PlanetSurfaceStyles");
        var kyanos=Vars.content.planet("cryon-kyanos");var starMesh=kyanos.meshLoader;var starGenerator=kyanos.generator;
        String[] worlds={"cryon","aravis","porphyra","aurelia","cryon-depths","arcadia"};String[] names={"CRYON","ARAVIS","PORPHYRA","AURELIA","DEPTHS","ARCADIA"};
        for(int k=0;k<worlds.length;k++){
            Planet planet=Vars.content.planet("cryon-"+worlds[k]);Object profile=Enum.valueOf((Class)profileType,names[k]);
            HexMesher terrain=(HexMesher)terrainType.getConstructor(Planet.class,profileType).newInstance(planet,profile);
            Set<Integer> colors=new HashSet<>();Color color=new Color();float maxDelta=0,maxHeight=0;
            for(int i=0;i<5000;i++){
                double y=1-2*(i+.5)/5000.0,a=i*2.399963229728653,r=Math.sqrt(1-y*y);Vec3 p=new Vec3((float)(Math.cos(a)*r),(float)y,(float)(Math.sin(a)*r));
                float h=terrain.getHeight(p);check(Float.isFinite(h)&&h>=0&&h<=.24f,"invalid relief "+worlds[k]);
                maxDelta=Math.max(maxDelta,Math.abs(h-terrain.getHeight(p.cpy().add(.002f,-.001f,.001f).nor())));maxHeight=Math.max(maxHeight,h);
                terrain.getColor(p,color);colors.add(color.rgba());
            }
            check(colors.size()>=3&&colors.size()<=4&&maxDelta<.012&&maxHeight>.02,"palette/smooth mountains missing: "+worlds[k]+" colors="+colors.size()+" delta="+maxDelta);
            if(names[k].equals("ARCADIA"))continue;
            Object generator=planet.generator,grid=planet.grid,parent=planet.parent;int sectors=planet.sectors.size;boolean visible=planet.visible,accessible=planet.accessible;var tree=planet.techTree;
            float oldHeight=planet.generator==null?0:planet.generator.getHeight(new Vec3(1,0,0));
            styles.getMethod("install",Planet.class,profileType).invoke(null,planet,profile);
            check(planet.generator==generator&&planet.grid==grid&&planet.parent==parent&&planet.sectors.size==sectors&&planet.visible==visible&&planet.accessible==accessible&&planet.techTree==tree,"surface install changed campaign data: "+worlds[k]);
            if(planet.generator!=null)check(oldHeight==planet.generator.getHeight(new Vec3(1,0,0)),"gameplay generator changed");
            if(names[k].equals("CRYON")){
                check(terrain.isEmissive(),"Cryon base lights lost");Color expected=new Color(),actual=new Color();planet.generator.getEmissiveColor(new Vec3(1,0,0),expected);terrain.getEmissiveColor(new Vec3(1,0,0),actual);check(actual.equals(expected),"base-light emission changed");
            }
        }
        check(!Vars.content.planet("cryon-aurelia").visible,"hidden Aurelia was exposed");
        check(Vars.content.planet("cryon-caerion").generator==null&&kyanos.generator==starGenerator&&kyanos.meshLoader==starMesh,"star rendering/generator scope changed");
        System.out.println("PLANET_SURFACE_STYLES_PASS: six mod-world themes, three/four-color palettes, smooth connected relief, unchanged map generators/sectors/grid/research/orbits/visibility, preserved Cryon base-light emission and hidden Aurelia");
    }
}
