package cryon.Features;

import arc.graphics.Color;
import mindustry.Vars;
import mindustry.graphics.g3d.HexSkyMesh;
import mindustry.type.Planet;
import static cryon.Features.SmoothPlanetSurfaceMesh.Profile;

/** Replace only visual planet meshes; retain campaign generators, sectors and special mesh wrappers. */
public final class PlanetSurfaceStyles{
    public static void install(Planet planet,Profile profile){
        if(planet==null)return;
        planet.meshLoader=()->new SmoothPlanetSurfaceMesh(planet,profile);
        if(profile==Profile.ARAVIS){
            planet.cloudMeshLoader=()->new HexSkyMesh(planet,14,.5f,.15f,5,Color.valueOf("8a6a4055"),3,.4f,2f,.55f);
        }else if(profile==Profile.PORPHYRA){
            planet.cloudMeshLoader=()->new HexSkyMesh(planet,45,.28f,.11f,5,Color.valueOf("c8abed66"),3,.4f,2f,.55f);
        }else if(profile==Profile.AURELIA){
            planet.cloudMeshLoader=()->new HexSkyMesh(planet,5,.25f,.14f,4,Color.valueOf("ffffff30"),2,.35f,2.2f,.58f);
        }
        if(!Vars.headless){
            planet.reloadMesh();
            if(profile==Profile.ARAVIS||profile==Profile.PORPHYRA||profile==Profile.AURELIA){
                if(planet.cloudMesh!=null)planet.cloudMesh.dispose();
                planet.cloudMesh=planet.cloudMeshLoader.get();
            }
        }
    }
}
