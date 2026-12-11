package cryon.TechTree;

import arc.struct.ObjectMap;
import arc.struct.ObjectSet;
import mindustry.Vars;
import mindustry.content.Planets;
import mindustry.content.TechTree;
import mindustry.content.TechTree.TechNode;
import mindustry.ctype.UnlockableContent;
import mindustry.game.Objectives.*;
import mindustry.type.ItemStack;
import mindustry.type.Planet;
import mindustry.type.SectorPreset;

/** One independent union of four technology trees, with shared technologies appearing once. */
public final class ArcadiaTechTree{
    private final Planet planet;
    private final ObjectMap<UnlockableContent,TechNode> merged=new ObjectMap<>();
    private final ObjectSet<TechNode> visited=new ObjectSet<>();

    private ArcadiaTechTree(Planet planet){this.planet=planet;}

    public static void load(){
        cryon.Content.ArcadiaEnvironment.configure();
        Planet planet=Vars.content.planet("cryon-arcadia");
        if(planet==null||planet.techTree!=null)return;
        Planet cryon=Vars.content.planet("cryon-cryon"),aravis=Vars.content.planet("cryon-aravis");
        if(cryon==null||aravis==null||cryon.techTree==null||aravis.techTree==null)return;
        new ArcadiaTechTree(planet).build(cryon.techTree,Planets.serpulo.techTree,Planets.erekir.techTree,aravis.techTree);
    }

    private void build(TechNode...sources){
        UnlockableContent core=sources[0].content;
        TechNode original=core.techNode;
        TechNode root=new TechNode(null,core,ItemStack.empty);
        core.techNode=original;
        root.name=planet.name;
        root.planet=planet;
        root.objectives.clear();
        root.requiresUnlock=false;
        merged.put(core,root);
        planet.techTree=root;
        TechTree.roots.add(root);
        for(TechNode source:sources)copy(source,root);
        SectorPreset first=cryon.Content.ArcadiaPlanets.verdantRiverside;
        TechNode landing=new TechNode(root,first,ItemStack.empty);
        landing.planet=planet;
        landing.objectives.clear();
        first.shownPlanets.add(planet);
        first.databaseTabs.add(planet);
    }

    private void copy(TechNode source,TechNode parent){
        if(source==null||!visited.add(source))return;
        if(source.content instanceof SectorPreset){
            // Arcadia does not inherit foreign maps or their capture gates.
            for(TechNode child:source.children)copy(child,parent);
            return;
        }
        UnlockableContent content=source.content;
        TechNode node=merged.get(content);
        if(node==null){
            TechNode original=content.techNode;
            node=new TechNode(parent,content,ItemStack.copy(source.requirements));
            content.techNode=original;
            node.planet=planet;
            node.objectives.clear();
            for(Objective objective:source.objectives){
                if(!(objective instanceof SectorComplete)&&!(objective instanceof OnSector)&&!(objective instanceof OnPlanet)){
                    node.objectives.add(objective);
                }
            }
            merged.put(content,node);
        }
        if(content.shownPlanets!=null)content.shownPlanets.add(planet);
        content.databaseTabs.add(planet);
        for(TechNode child:source.children)copy(child,node);
    }
}
