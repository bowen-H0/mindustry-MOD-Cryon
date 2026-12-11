package cryon.Features;

import arc.graphics.Color;
import arc.math.Mathf;
import arc.math.geom.Vec3;
import mindustry.type.Planet;

/** Rounded Arcadian relief with a narrow river beside the first campaign site. */
public final class ArcadiaSurfaceMesh extends SmoothPlanetSurfaceMesh{
    public ArcadiaSurfaceMesh(Planet planet){super(planet,new Terrain());}
    public static class Terrain extends SmoothPlanetSurfaceMesh.Terrain{
        public static final int riversideSector=1;
        private static final Vec3 bank=new Vec3(-.5257311f,0f,-.8506508f).nor();
        private static final Vec3 downstream=new Vec3(-.38058326f,.115254246f,-.9175362f);
        private static final Vec3 along=downstream.cpy().sub(bank.cpy().scl(downstream.dot(bank))).nor();
        private static final Vec3 across=bank.cpy().crs(along).nor();
        private static final Color water=Color.valueOf("315c70");
        public Terrain(){super(null,Profile.ARCADIA);}
        public float riverDistance(Vec3 p){
            float forward=p.dot(bank);
            if(forward<.8f)return Float.POSITIVE_INFINITY;
            float t=(float)Math.atan2(p.dot(along),forward);
            if(t<-.22f||t>.25f)return Float.POSITIVE_INFINITY;
            float side=(float)Math.atan2(p.dot(across),forward);
            float width=.014f*Mathf.clamp((t+.22f)/.04f);
            return Math.abs(side-(.035f+.012f*Mathf.sin(t*14f)))-width;
        }
        @Override public float getHeight(Vec3 p){
            // Blend the banks into the existing lowland instead of cutting a sharp trench.
            return super.getHeight(p)*Mathf.clamp(riverDistance(p)/.025f);
        }
        @Override public void getColor(Vec3 p,Color out){
            if(riverDistance(p)<=0f)out.set(water);
            else super.getColor(p,out);
        }
    }
}
