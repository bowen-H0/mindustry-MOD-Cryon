package cryon.Content;

import arc.graphics.Color;
import arc.math.Mathf;
import cryon.Features.ArcadiaSurfaceMesh;
import mindustry.content.Planets;
import mindustry.graphics.g3d.*;
import mindustry.type.Planet;
import mindustry.type.SectorPreset;
import mindustry.maps.generators.PlanetGenerator;

/** Arcadia campaign registration; terrain here describes only the star-map surface. */
public final class ArcadiaPlanets{
    public static Planet caerion,arcadia;
    public static SectorPreset verdantRiverside;
    public static void load(){
        caerion=new Planet("caerion",Planets.sun,26f);
        caerion.solarSystem=caerion;
        caerion.orbitRadius=18000f;
        caerion.orbitTime=Mathf.pow(caerion.orbitRadius,1.5f)*1000f;
        caerion.drawOrbit=false;
        caerion.visible=true;
        caerion.accessible=false;
        caerion.bloom=true;
        caerion.hasAtmosphere=false;
        caerion.lightColor=Color.valueOf("d8e9ff");
        caerion.iconColor=Color.valueOf("78b9ff");
        caerion.meshLoader=()->new SunMesh(caerion,5,5,.52,1.6,1.05,.75f,1.1f,
            Color.valueOf("2453aa"),Color.valueOf("367ed1"),Color.valueOf("61adf0"),
            Color.valueOf("9cd9ff"),Color.valueOf("d9f2ff"),Color.valueOf("f1faff"));
        arcadia=new Planet("arcadia",caerion,1.08f,3){
            @Override public void init(){super.init();ArcadiaEnvironment.configure();}
            @Override public void drawClouds(PlanetParams params,arc.math.geom.Mat3D projection,arc.math.geom.Mat3D transform){
                // Keep Arcadia's tinted clouds visible while selecting its named campaign sites.
                float previous=params.uiAlpha;
                params.uiAlpha=0f;
                try{super.drawClouds(params,projection,transform);}
                finally{params.uiAlpha=previous;}
            }
            @Override public void drawAtmosphere(arc.graphics.Mesh atmosphere,arc.graphics.g3d.Camera3D camera){
                cryon.Features.ArcadiaAtmosphere.draw(this,atmosphere,camera);
            }
        };
        arcadia.solarSystem=caerion;
        arcadia.orbitRadius=145f;
        arcadia.orbitTime=Mathf.pow(arcadia.orbitRadius,1.5f)*1000f;
        arcadia.rotateTime=32f*60f;
        arcadia.visible=true;
        arcadia.accessible=true;
        arcadia.startSector=ArcadiaSurfaceMesh.Terrain.riversideSector;
        arcadia.generator=new PlanetGenerator(){
            private final ArcadiaSurfaceMesh.Terrain surface=new ArcadiaSurfaceMesh.Terrain();
            @Override public float getHeight(arc.math.geom.Vec3 p){return surface.getHeight(p);}
            @Override public void getColor(arc.math.geom.Vec3 p,Color out){surface.getColor(p,out);}
        };
        arcadia.alwaysUnlocked=true;
        arcadia.allowLaunchToNumbered=false;
        arcadia.allowSectorInvasion=false;
        arcadia.allowWaves=true;
        arcadia.updateLighting=false;
        arcadia.ruleSetter=ArcadiaEnvironment::applyRules;
        arcadia.allowCampaignRules=false;
        arcadia.allowLaunchLoadout=false;
        arcadia.allowLaunchSchematics=false;
        arcadia.hasAtmosphere=true;
        arcadia.atmosphereColor=Color.valueOf("263e4d");
        arcadia.atmosphereRadIn=.02f;
        arcadia.atmosphereRadOut=.24f;
        arcadia.landCloudColor=Color.valueOf("52646b");
        arcadia.iconColor=Color.valueOf("69b6a3");
        arcadia.meshLoader=()->new ArcadiaSurfaceMesh(arcadia);
        arcadia.cloudMeshLoader=()->new MultiMesh(
            new HexSkyMesh(arcadia,11,.15f,.13f,5,Color.valueOf("344b54").a(.88f),2,.45f,.9f,.28f),
            new HexSkyMesh(arcadia,1,.6f,.16f,5,Color.valueOf("53636b").a(.82f),2,.45f,1f,.33f));
        verdantRiverside=new cryon.Type.ArcadiaSectorPreset("arcadia-verdant-riverside",arcadia,arcadia.startSector);
        verdantRiverside.alwaysUnlocked=true;
        verdantRiverside.showHidden=true;
        verdantRiverside.difficulty=1f;
        caerion.updateTotalRadius();
    }
}
