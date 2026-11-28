package cryon.Fx;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.entities.Effect;
import mindustry.graphics.Drawf;

/** Brief flashes and directional fragments give impact without oversized explosions. */
public final class SiegeTankFx{
    public static Effect muzzle(Color color, float strength){
        return new Effect(12f, 70f, e -> {
            Draw.color(color);
            Drawf.tri(e.x, e.y, 5f * strength * e.fout(), 19f * strength * e.fout(), e.rotation);
            for(int sign : Mathf.signs){
                Drawf.tri(e.x, e.y, 3f * strength * e.fout(), 9f * strength * e.fout(), e.rotation + sign * 82f);
            }
            Draw.color(Color.white);
            Fill.circle(e.x, e.y, 2.2f * strength * e.fout());
            Drawf.light(e.x, e.y, 28f * strength, color, 0.65f * e.fout());
            Draw.reset();
        });
    }

    public static Effect impact(Color color, float strength){
        return new Effect(18f, 90f, e -> {
            Draw.color(Color.white, color, e.fin());
            Fill.circle(e.x, e.y, 3f * strength * Mathf.curve(e.fout(), 0.65f, 1f));
            Draw.color(color);
            Lines.stroke(1.7f * strength * e.fout());
            Lines.circle(e.x, e.y, 1f + 12f * strength * e.finpow());
            for(int i = 0; i < 7; i++){
                float angle = Mathf.randomSeed(e.id + i * 17L, 360f);
                float distance = (2f + 14f * e.finpow()) * strength;
                Lines.lineAngle(e.x + Angles.trnsx(angle, distance), e.y + Angles.trnsy(angle, distance),
                    angle, 5f * strength * e.fout());
            }
            Drawf.light(e.x, e.y, 28f * strength * e.fout(), color, 0.5f);
            Draw.reset();
        });
    }
}
