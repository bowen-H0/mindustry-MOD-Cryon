package cryon.Features;

import arc.graphics.Color;
import arc.math.Mathf;
import arc.math.geom.Vec3;
import arc.util.noise.Simplex;
import mindustry.graphics.Shaders;
import mindustry.graphics.g3d.*;
import mindustry.type.Planet;

/** Shared rounded star-map relief; palette/seed vary by world without touching map generation. */
public class SmoothPlanetSurfaceMesh extends HexMesh{
    public enum Profile{
        CRYON(18,.24f,"0a2e2c","1c6b5f","678b89","aec6c6"),
        ARAVIS(21,.24f,"5c3f21","9a7838","8e795e","bba68a"),
        PORPHYRA(43,.24f,"34213e","805592","b9a4cc","e0d4e8"),
        AURELIA(8,.24f,"154a68","3a5c30","8d9280","bcc5b2"),
        DEPTHS(73,.12f,"272766","5057a6","7786ad","a3b8cd"),
        ARCADIA(127,.24f,"315c70",cryon.Content.ArcadiaEnvironment.vegetation,"96948b","b9b4a8");
        final int seed;
        final float relief;
        private final Color[] colors;
        Profile(int seed,float relief,String...palette){
            this.seed=seed;this.relief=relief;
            colors=new Color[palette.length];
            for(int i=0;i<palette.length;i++)colors[i]=Color.valueOf(palette[i]);
        }
    }
    private final Terrain terrain;
    public SmoothPlanetSurfaceMesh(Planet planet,Profile profile){this(planet,new Terrain(planet,profile));}
    protected SmoothPlanetSurfaceMesh(Planet planet,Terrain terrain){
        super(planet,terrain,6,Shaders.planet);
        this.terrain=terrain;
    }
    @Override public void preRender(PlanetParams params){
        super.preRender(params);
        Shaders.planet.emissive=terrain.isEmissive()&&planet.generator!=null&&planet.generator.isEmissive();
    }
    public static class Terrain implements HexMesher{
        private final Planet planet;
        public final Profile profile;
        public Terrain(Planet planet,Profile profile){this.planet=planet;this.profile=profile;}
        private float noise(Vec3 p,int seed,float scale,int octaves){
            return Simplex.noise3d(seed,octaves,.5,scale,p.x+9.7f,p.y+4.1f,p.z+7.3f);
        }
        public float continent(Vec3 p){return noise(p,profile.seed,1.1f,3);}
        public float mountains(Vec3 p){
            float land=Mathf.clamp((continent(p)-.49f)/.51f);
            float ridge=1f-Math.abs(noise(p,profile.seed+586,.95f,2)*2f-1f);
            return Mathf.pow(land,1.5f)*(.85f+.15f*ridge);
        }
        @Override public float getHeight(Vec3 p){return profile.relief*mountains(p);}
        @Override public void getColor(Vec3 p,Color out){
            if(continent(p)<=.49f){out.set(profile.colors[0]);return;}
            float elevation=mountains(p);
            out.set(profile.colors[elevation>.3125f?3:elevation>.10416667f?2:1]);
        }
        @Override public boolean isEmissive(){return profile==Profile.CRYON;}
        @Override public void getEmissiveColor(Vec3 p,Color out){
            out.set(Color.clear);
            if(isEmissive()&&planet!=null&&planet.generator!=null)planet.generator.getEmissiveColor(p,out);
        }
    }
}
