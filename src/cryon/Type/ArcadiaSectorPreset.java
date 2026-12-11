package cryon.Type;

import mindustry.Vars;
import mindustry.maps.generators.FileMapGenerator;
import mindustry.type.Planet;
import mindustry.type.SectorPreset;
import mindustry.world.Tiles;
import mindustry.world.WorldParams;

/** Register the campaign site before its author-supplied map is available. */
public class ArcadiaSectorPreset extends SectorPreset{
    public ArcadiaSectorPreset(String name,Planet planet,int sector){super(name,planet,sector);}

    @Override public void initialize(Planet planet,int sector){
        String shortName=name.startsWith("cryon-")?name.substring(6):name;
        boolean hasMap=false;
        for(String candidate:new String[]{planet.name+"/"+name,name,planet.name+"/"+shortName,shortName}){
            if(Vars.tree.get("maps/"+candidate+".msav").exists()){hasMap=true;break;}
        }
        if(!hasMap){
            // Native SectorPreset eagerly reads its file. Keep the marker and tree loadable
            // without inventing a replacement level; a supplied file is picked up next load.
            generator=new FileMapGenerator(this){
                @Override public void generate(Tiles tiles,WorldParams params){
                    throw new IllegalStateException("Map not yet supplied: maps/cryon-arcadia/"+shortName+".msav");
                }
            };
            showSectorLandInfo=false;
        }
        super.initialize(planet,sector);
    }
}
