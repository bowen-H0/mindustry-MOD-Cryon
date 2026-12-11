package cryon.Features;

import arc.graphics.Blending;
import arc.graphics.Gl;
import arc.graphics.Mesh;
import arc.graphics.g3d.Camera3D;
import mindustry.graphics.Shaders;
import mindustry.type.Planet;

/** Native atmospheric scattering at a subdued intensity, preserving the planet's surface palette. */
public final class ArcadiaAtmosphere{
    public static void draw(Planet planet,Mesh atmosphere,Camera3D camera){
        Gl.depthMask(false);
        Gl.blendColor(.24f,.24f,.24f,.24f);
        Gl.blendFunc(Gl.constantColor,Gl.one);
        try{
            Shaders.atmosphere.camera=camera;
            Shaders.atmosphere.planet=planet;
            Shaders.atmosphere.bind();
            Shaders.atmosphere.apply();
            atmosphere.render(Shaders.atmosphere,Gl.triangles);
        }finally{
            Blending.normal.apply();
            Gl.blendColor(0f,0f,0f,0f);
            Gl.depthMask(true);
        }
    }
}
