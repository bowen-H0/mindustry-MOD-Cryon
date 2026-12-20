package cryon.Features;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.Gl;
import arc.graphics.Mesh;
import arc.graphics.Texture;
import arc.graphics.VertexAttribute;
import arc.graphics.g2d.Draw;
import arc.graphics.g3d.Camera3D;
import arc.graphics.gl.FrameBuffer;
import arc.graphics.gl.Shader;
import arc.math.Mathf;
import arc.math.geom.Vec3;
import arc.struct.FloatSeq;
import arc.util.Disposable;
import arc.util.noise.Simplex;
import mindustry.Vars;

/** A single real 3D landscape beneath all chasm openings, with star-map-style flat-shaded relief. */
public final class ChasmTerrainRenderer implements Disposable{
    private final Mesh mesh;
    private final Shader shader;
    private final FrameBuffer buffer = new FrameBuffer(2, 2, true);
    private final Camera3D camera = new Camera3D();
    private final Color basalt = Color.valueOf("0a2023"), rock = Color.valueOf("193c39"),
            summit = Color.valueOf("344e4e");

    public ChasmTerrainRenderer(){
        shader = new Shader(Vars.tree.get("shaders/cryon-chasm-terrain.vert"),
                Vars.tree.get("shaders/cryon-chasm-terrain.frag"));
        FloatSeq vertices = new FloatSeq();
        // Broad, flat-shaded facets: 24 x 24 cells, 1,152 triangles for the whole landscape.
        int cells = 24;
        float step = 440f / cells;
        Vec3 a = new Vec3(), b = new Vec3(), c = new Vec3(), d = new Vec3();
        for(int z = 0; z < cells; z++) for(int x = 0; x < cells; x++){
            float px = -220f + x * step, pz = -220f + z * step;
            point(a, px, pz); point(b, px + step, pz);
            point(c, px, pz + step); point(d, px + step, pz + step);
            // Alternating diagonals avoid a single repeated directional grain.
            if(((x + z) & 1) == 0){ triangle(vertices, a, c, b); triangle(vertices, b, c, d); }
            else{ triangle(vertices, a, c, d); triangle(vertices, a, d, b); }
        }
        mesh = new Mesh(true, vertices.size / 7, 0,
                VertexAttribute.position3, VertexAttribute.normal, VertexAttribute.color);
        mesh.setVertices(vertices.toArray());
        buffer.getTexture().setFilter(Texture.TextureFilter.linear);
        camera.fov = 48f;
        camera.near = 1f;
        camera.far = 650f;
    }

    private float noise(int seed, float scale, float x, float z){
        return Simplex.noise2d(seed, 4, .5, scale, x + 517f, z + 293f);
    }

    private void point(Vec3 out, float x, float z){
        float broad = noise(73, .012f, x, z);
        float ridge = 1f - Math.abs(noise(659, .024f, x, z) * 2f - 1f);
        float height = 3f + Mathf.pow(broad, 2f) * 34f + ridge * ridge * 7f;
        out.set(x, height, z);
    }

    private void triangle(FloatSeq out, Vec3 a, Vec3 b, Vec3 c){
        Vec3 normal = new Vec3(b).sub(a).crs(new Vec3(c).sub(a)).nor();
        if(normal.y < 0f) normal.scl(-1f);
        float h = (a.y + b.y + c.y) / 3f;
        Color color = new Color(h > 21f ? summit : h > 11f ? rock : basalt);
        float packed = color.toFloatBits();
        vertex(out, a, normal, packed); vertex(out, b, normal, packed); vertex(out, c, normal, packed);
    }

    private void vertex(FloatSeq out, Vec3 p, Vec3 n, float color){
        out.add(p.x, p.y, p.z); out.add(n.x, n.y, n.z); out.add(color);
    }

    public void render(int width, int height){
        Draw.flush();
        float scale = Math.min(1f, Math.min(1280f / Math.max(1, width), 900f / Math.max(1, height)));
        int w = Math.max(2, (int)(width * scale)), h = Math.max(2, (int)(height * scale));
        buffer.resize(w, h);
        float dx = Mathf.clamp((Core.camera.position.x - Vars.world.unitWidth() / 2f) * .003f, -60f, 60f);
        float dz = Mathf.clamp((Core.camera.position.y - Vars.world.unitHeight() / 2f) * .003f, -60f, 60f);
        camera.resize(w, h);
        camera.position.set(dx, 145f, 88f + dz);
        camera.up.set(0f, 1f, 0f);
        camera.lookAt(dx * .6f, 0f, dz * .6f);
        camera.update();
        boolean depth = Gl.isEnabled(Gl.depthTest), cull = Gl.isEnabled(Gl.cullFace),
                blend = Gl.isEnabled(Gl.blend), scissor = Gl.isEnabled(Gl.scissorTest);
        int depthFunc = Gl.getInt(Gl.depthFunc), depthMask = Gl.getInt(Gl.depthWritemask);
        Gl.disable(Gl.scissorTest);
        Gl.depthMask(true);
        buffer.begin(Color.black);
        try{
            Gl.clear(Gl.depthBufferBit);
            Gl.enable(Gl.depthTest); Gl.depthFunc(Gl.lequal);
            Gl.disable(Gl.cullFace); Gl.disable(Gl.blend);
            shader.bind();
            shader.setUniformMatrix4("u_proj", camera.combined.val);
            shader.setUniformf("u_eye", camera.position);
            mesh.render(shader, Gl.triangles);
        }finally{
            buffer.end();
            Gl.depthFunc(depthFunc); Gl.depthMask(depthMask != 0);
            enabled(Gl.depthTest, depth); enabled(Gl.cullFace, cull);
            enabled(Gl.blend, blend); enabled(Gl.scissorTest, scissor);
        }
    }

    private void enabled(int flag, boolean value){ if(value) Gl.enable(flag); else Gl.disable(flag); }
    public Texture texture(){ return buffer.getTexture(); }
    @Override public void dispose(){ mesh.dispose(); shader.dispose(); buffer.dispose(); }
}
