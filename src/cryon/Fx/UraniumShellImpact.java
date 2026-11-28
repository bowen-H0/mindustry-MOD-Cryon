package cryon.Fx;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import mindustry.entities.Effect;
import mindustry.graphics.Drawf;

import static arc.math.Angles.randLenVectors;

/** Large fictional uranium-shell blast, with a short shock front and rising fallout cloud. */
public class UraniumShellImpact extends Effect{
    private static final Color hot = Color.valueOf("fff5bc"), glow = Color.valueOf("b9ee7b"),
        smoke = Color.valueOf("65705a"), ash = Color.valueOf("3e4339");

    public UraniumShellImpact(){ super(); }

    @Override public void init(){
        lifetime = 180f;
        clip = 360f;
        super.init();
    }

    @Override public void render(EffectContainer e){
        float rise = 1f - Mathf.pow(e.fout(), 2f);
        Draw.color(ash, 0.22f * e.fout());
        Fill.circle(e.x, e.y, 47.5f * rise);
        e.scaled(50f, wave -> {
            Draw.color(hot, glow, wave.fin());
            Draw.alpha(wave.fout());
            Lines.stroke(3.5f * wave.fout());
            Lines.circle(wave.x, wave.y, 2f + 80f * (1f - Mathf.pow(wave.fout(), 3f)));
            Draw.color(glow, 0.18f * wave.fout());
            Fill.circle(wave.x, wave.y, 60f * wave.fin());
        });
        e.scaled(24f, flash -> {
            Draw.color(hot, Color.white, flash.fout());
            Fill.circle(flash.x, flash.y, 27.5f * flash.fout());
            Drawf.light(flash.x, flash.y, 170f * flash.fout(), glow, 0.75f * flash.fout());
        });
        // Rising column and broad cap remain anchored to the impact.
        Draw.color(glow, smoke, Mathf.clamp(e.fin() * 2f));
        Draw.alpha(0.7f * e.fout());
        for(int i = 0; i < 5; i++){
            Fill.circle(e.x, e.y + rise * i * 12f, (6f + i * 2f) * (0.5f + rise));
        }
        randLenVectors(e.id + 47, 9, 26f * rise, (x, y) ->
            Fill.circle(e.x + x, e.y + 56f * rise + y * 0.38f, (10f + 10f * rise) * e.fout()));
        Draw.color(hot, glow, e.fin());
        Draw.alpha(e.fout());
        randLenVectors(e.id, 18, 92.5f * rise, (x, y) -> {
            Lines.stroke(0.65f * e.fout());
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 2.5f * e.fout());
        });
        Draw.reset();
    }
}
