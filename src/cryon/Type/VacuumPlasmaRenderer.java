package cryon.Type;

import arc.Core;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.graphics.gl.Shader;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import mindustry.Vars;
import mindustry.graphics.Drawf;
import cryon.Type.VacuumSegment.VacuumSegmentBuild;

/** Continuous channel geometry and local plasma state, rather than independent decorative rings. */
public final class VacuumPlasmaRenderer {
    private static final Vec2 first = new Vec2(), second = new Vec2();
    private static final Color wall = Color.valueOf("465061"), cavity = Color.valueOf("161c29");
    private static ShellShader shellShader;
    private static final int samples = 24;

    public static void previewFloor(float x, float y, float[] ports, int count){
        for(int layer = 0; layer < 2; layer++){
            Draw.color(layer == 0 ? wall : cavity); Lines.stroke(layer == 0 ? 6f : 4.5f);
            for(int i = 0; i < count; i++) Lines.line(x, y, x + ports[i * 2], y + ports[i * 2 + 1]);
        }
        Lines.stroke(1f); Draw.reset();
    }

    private static void stroke(PlasmaChannel channel, float width){
        Lines.stroke(width);
        Lines.beginLine();
        for(int i = 0; i <= samples; i++){
            channel.sample(i / (float)samples, first);
            Lines.linePoint(first.x, first.y);
        }
        Lines.endLine();
    }

    public static void floor(PlasmaChannel channel){
        if(channel == null || channel.portCount == 0) return;
        Draw.color(wall); stroke(channel, 6f);
        Draw.color(cavity); stroke(channel, 4.5f);
        // Invalid branches still have real, open channels, although they cannot sustain fusion.
        if(channel.portCount > 2){
            for(int i = 0; i < channel.portCount; i++){
                float x = channel.owner.x + channel.ports[i * 2], y = channel.owner.y + channel.ports[i * 2 + 1];
                Draw.color(wall); Lines.stroke(6f); Lines.line(channel.owner.x, channel.owner.y, x, y);
                Draw.color(cavity); Lines.stroke(4.5f); Lines.line(channel.owner.x, channel.owner.y, x, y);
            }
        }
        Lines.stroke(1f); Draw.reset();
    }

    public static void plasma(VacuumSegmentBuild build){
        PlasmaChannel channel = build.channel;
        if(channel == null) return;
        float own = PlasmaChannel.strength(build.plasma);
        if(channel.portCount == 0){
            if(own > 0.001f){
                Draw.blend(Blending.additive); Draw.color(VacuumSegment.plasmaColor, own * 0.5f);
                Fill.circle(build.x, build.y, 0.8f); Draw.blend(); Draw.reset();
            }
            return;
        }
        Draw.blend(Blending.additive);
        float phase = build.network.visualPhase();
        for(int layer = 0; layer < 3; layer++){
            Lines.stroke(layer == 0 ? 3.8f : layer == 1 ? 2.1f : 0.8f);
            for(int i = 0; i < samples; i++){
                float t = (i + 0.5f) / samples;
                float intensity = channel.intensity(t);
                if(intensity <= 0.001f) continue;
                float wave = 0.78f + 0.22f * Mathf.sin(((build.loopIndex < 0 ? 0 : build.loopIndex) + t - phase) * Mathf.PI2);
                Draw.color(VacuumSegment.plasmaCoolColor, VacuumSegment.plasmaColor,
                        Mathf.clamp(channel.temperature(t) / 35f));
                Draw.alpha(intensity * wave * (layer == 0 ? 0.15f : layer == 1 ? 0.35f : 0.65f));
                channel.sample(i / (float)samples, first);
                channel.sample((i + 1f) / samples, second);
                Lines.line(first.x, first.y, second.x, second.y, false);
            }
        }
        Lines.stroke(1f); Draw.blend(); Draw.reset();
        if(own > 0.001f) Drawf.light(build.x, build.y, build.block.size * Vars.tilesize, VacuumSegment.plasmaColor, own * 0.25f);
    }

    /** Cut real connection apertures through the original shell without editing its texture file. */
    public static void shell(TextureRegion region, float x, float y, float width, float[] ports, int count){
        if(count == 0){ Draw.rect(region, x, y, width, width); return; }
        float color = Draw.getColorPacked(), mixColor = Draw.getMixColorPacked();
        Blending blend = Draw.getBlend();
        float[] shellPorts = ports.clone();
        // The sorted batch executes this callback with sorting disabled. Keep each
        // shell's uniforms and tint together until its vertices have been flushed.
        Draw.draw(Draw.z(), () -> {
            if(shellShader == null) shellShader = new ShellShader();
            Shader previous = Draw.getShader();
            float previousColor = Draw.getColorPacked(), previousMixColor = Draw.getMixColorPacked();
            Blending previousBlend = Draw.getBlend();
            Draw.flush();
            try{
                shellShader.x = x; shellShader.y = y; shellShader.radius = width * 0.13f;
                shellShader.ports = shellPorts; shellShader.count = count;
                Draw.shader(shellShader);
                Draw.color(color); Draw.mixcol(mixColor); Draw.blend(blend);
                Draw.rect(region, x, y, width, width);
                Draw.flush();
            }finally{
                Draw.shader(previous);
                Draw.color(previousColor); Draw.mixcol(previousMixColor); Draw.blend(previousBlend);
            }
        });
    }

    private static final class ShellShader extends Shader {
        float x, y, radius;
        float[] ports;
        int count;
        ShellShader(){ super(Vars.tree.get("shaders/tokamak-shell.vert"), Vars.tree.get("shaders/tokamak-shell.frag")); }
        @Override public void apply(){
            setUniformf("u_center", x, y);
            setUniformf("u_radius", radius);
            setUniformi("u_portCount", count);
            setUniform2fv("u_ports[0]", ports, 0, 16);
        }
    }
}
