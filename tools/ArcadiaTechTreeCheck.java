import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import java.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.content.TechTree.TechNode;
import mindustry.ctype.UnlockableContent;
import mindustry.game.Objectives.*;
import mindustry.net.Net;
import mindustry.type.*;

public class ArcadiaTechTreeCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void collect(TechNode node,Map<UnlockableContent,TechNode> out){
        check(out.put(node.content,node)==null,"Duplicate content: "+node.content.name);
        for(TechNode child:node.children){check(child.parent==node&&child.depth==node.depth+1,"Bad parent/depth");collect(child,out);}
    }
    static void gather(TechNode node,Set<UnlockableContent> out){if(!(node.content instanceof SectorPreset))out.add(node.content);for(TechNode c:node.children)gather(c,out);}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-arcadia-tech-").toFile());Core.settings.setDataDirectory(data);
        Core.atlas=new arc.graphics.g2d.TextureAtlas(){@Override public AtlasRegion find(String n){return new AtlasRegion();}@Override public boolean has(String n){return false;}};
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Content errors");var loader=mod.main.getClass().getClassLoader();
        for(var seq:Vars.content.getContentMap())for(var c:seq)if(c instanceof UnlockableContent u)u.uiIcon=new arc.graphics.g2d.TextureRegion();
        for(String name:new String[]{"Cryon","Aravis"})loader.loadClass("cryon.TechTree."+name+"TechTree").getMethod("load").invoke(null);
        arc.util.Timer.instance().clear();
        Planet arcadia=Vars.content.planet("cryon-arcadia");
        Planet[] sources={Vars.content.planet("cryon-cryon"),Planets.serpulo,Planets.erekir,Vars.content.planet("cryon-aravis")};
        Set<UnlockableContent> expected=new HashSet<>();Map<TechNode,TechNode> parents=new IdentityHashMap<>();Map<UnlockableContent,TechNode> original=new IdentityHashMap<>();
        for(Planet source:sources){gather(source.techTree,expected);source.techTree.each(n->{parents.put(n,n.parent);original.put(n.content,n.content.techNode);});}
        expected.add(Vars.content.sector("cryon-arcadia-verdant-riverside"));
        var load=loader.loadClass("cryon.TechTree.ArcadiaTechTree").getMethod("load");load.invoke(null);
        check(arcadia.techTree!=null&&TechTree.roots.contains(arcadia.techTree,true),"Arcadia root missing");
        Map<UnlockableContent,TechNode> merged=new IdentityHashMap<>();collect(arcadia.techTree,merged);
        check(merged.keySet().equals(expected),"Union missing/extraneous technology");
        for(var entry:merged.entrySet()){
            TechNode node=entry.getValue();check(node.planet==arcadia,"Wrong planet");
            check(node.content.databaseTabs.contains(arcadia),"Missing database tab");
            for(var objective:node.objectives)check(!(objective instanceof SectorComplete||objective instanceof OnSector||objective instanceof OnPlanet),"Foreign location gate");
        }
        for(var entry:parents.entrySet())check(entry.getKey().parent==entry.getValue(),"Original parent changed");
        for(var entry:original.entrySet())check(entry.getKey().techNode==entry.getValue(),"Original primary node changed");
        int count=TechTree.all.size,roots=TechTree.roots.size;load.invoke(null);check(count==TechTree.all.size&&roots==TechTree.roots.size,"Duplicate reload");
        check(arcadia.hasGrid()&&arcadia.accessible&&Vars.content.sectors().count(s->s.planet==arcadia)==1,"First campaign site/grid missing");
        System.out.println("ARCADIA_TECH_TREE_PASS: "+merged.size()+" unique technologies, exact four-world union, independent nodes, source trees unchanged, no foreign sector gates, idempotent load");System.exit(0);
    }
}
