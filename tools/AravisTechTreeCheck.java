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
import mindustry.world.Block;

/** Packaged content, dependency graph and every campaign stage, without unlocking everything. */
public class AravisTechTreeCheck{
    static final IdentityHashMap<TechNode,Integer> state = new IdentityHashMap<>();
    static final ArrayList<TechNode> nodes = new ArrayList<>();
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static TechNode node(String name){
        for(TechNode n:nodes)if(n.content.name.equals("cryon-"+name)||n.content.name.equals(name))return n;
        throw new AssertionError("Missing node: "+name);
    }
    static void collect(TechNode n){check(!nodes.contains(n),"Duplicate tree node");nodes.add(n);for(TechNode child:n.children)collect(child);}
    static TechNode dependency(UnlockableContent content){for(TechNode n:nodes)if(n.content==content)return n;return null;}
    static void visit(TechNode n){
        if(n==null||n.content.alwaysUnlocked)return;
        int previous=state.getOrDefault(n,0);
        check(previous!=1,"Research cycle at "+n.content.name);
        if(previous==2)return;
        state.put(n,1);
        visit(n.parent);
        for(var objective:n.objectives){
            if(objective instanceof Research r)visit(dependency(r.content));
            if(objective instanceof SectorComplete s)visit(dependency(s.preset));
        }
        for(var requirement:n.requirements)visit(dependency(requirement.item));
        state.put(n,2);
    }
    static void parent(String name,String parent){check(node(name).parent==node(parent),"Wrong parent: "+name);}
    public static void main(String[] args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("aravis-tech-tree-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");
        for(var sequence:Vars.content.getContentMap())for(var content:sequence)if(content instanceof UnlockableContent u)u.uiIcon=new arc.graphics.g2d.TextureRegion();
        mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);arc.util.Timer.instance().clear();
        collect(Vars.content.planet("cryon-aravis").techTree);
        HashSet<UnlockableContent> seen=new HashSet<>();for(TechNode n:nodes){check(seen.add(n.content),"Duplicate content "+n.content.name);visit(n);}
        // All buildable file-backed Aravis blocks, plus the Java-registered content.
        try(var paths=Files.walk(java.nio.file.Path.of("content/blocks"))){paths.filter(p->p.toString().contains("/aravis/")&&p.toString().endsWith(".hjson")).forEach(p->{String name=p.getFileName().toString().replace(".hjson","");Block b=Vars.content.block("cryon-"+name);if(b!=null&&b.requirements.length>0)check(seen.contains(b),"Unreachable block "+name);});}
        for(String name:new String[]{"metallurgical-furnace","advanced-alloy-furnace","wind-turbine","aravis-army-headquarters","aravis-air-headquarters","intergalactic-accelerator","purge","terra","emberglow","incineration"})node(name);
        String[] units={"jaspis","obsidianum","nitrum","hematites","aravis-molybdenite"};
        String[] factories={"mech-unit-factory","mech-unit-reconstructor","advanced-mech-reconstructor","aravis-heavy-mech-reconstructor","aravis-ultimate-mech-reconstructor"};
        for(int i=0;i<units.length;i++){parent(units[i],factories[i]);if(i>0)parent(factories[i],factories[i-1]);}
        parent("water","ferrum");parent("oil","water");parent("slag","oil");
        parent("aravis-air-headquarters","mech-unit-factory");parent("aravis-force-projector","aravis-regen-projector");parent("armor-alloy","steel");parent("intergalactic-accelerator","core-hegemony");
        for(var objective:node("aeolian-drill").objectives)check(!(objective instanceof Research r&&r.content==Liquids.water),"Optional water blocks starter drill");
        check(node("aravis-impact-drill").objectives.contains(o->o instanceof Research r&&r.content==Liquids.water),"Mandatory water requirement lost");
        String[] sectors={"landing","extension","ridge","checkpoint","dunes","ashes","aravis-aegis","terminus"};
        // Each sector's required research must be obtainable after earlier sectors only.
        for(int i=0;i<sectors.length;i++){
            Set<TechNode> available=new HashSet<>();for(TechNode n:nodes)if(n.content.alwaysUnlocked)available.add(n);boolean changed;
            do{changed=false;for(TechNode n:nodes){if(n.content instanceof SectorPreset||available.contains(n))continue;if(n.parent!=null&&!available.contains(n.parent))continue;boolean ready=true;for(var objective:n.objectives){if(objective instanceof SectorComplete s){int index=Arrays.asList(sectors).indexOf(s.preset.name.replace("cryon-",""));if(index>=i)ready=false;}else if(objective instanceof Research r){TechNode dep=dependency(r.content);if(dep!=null&&!available.contains(dep))ready=false;}}if(ready){available.add(n);changed=true;}}}while(changed);
            for(var objective:node(sectors[i]).objectives)if(objective instanceof Research r)check(available.contains(dependency(r.content)),"Campaign blocked before "+sectors[i]+" by "+r.content.name);
            if(i==6)check(available.contains(node("aravis-molybdenite"))&&available.contains(node("aravis-overbear")),"T5 unavailable for penultimate battle");
        }
        var rules=new mindustry.game.Rules();((SectorPreset)node("dunes").content).rules.get(rules);check(!rules.attackMode&&rules.waves&&rules.winWave==50,"Dunes rules changed");
        System.out.println("ARAVIS_TECH_TREE_PASS: "+nodes.size()+" unique nodes, complete block coverage, acyclic dependencies, eight reachable campaign stages, factory-tier units, optional/mandatory water, T5 before final battles");System.exit(0);
    }
}
