package cryon.Features;

import mindustry.type.Planet;

/** Rounded cold-teal relief, retaining the campaign generator's native base-light emission. */
public final class CryonSurfaceMesh extends SmoothPlanetSurfaceMesh{
    public static void install(Planet planet){
        planet.meshLoader=()->new CryonSurfaceMesh(planet);
        planet.reloadMesh();
    }
    public CryonSurfaceMesh(Planet planet){super(planet,Profile.CRYON);}
}
