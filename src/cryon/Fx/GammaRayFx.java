package cryon.Fx;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Angles;
import mindustry.entities.Effect;

/** Thin coherent radiation streaks and sharp, green interaction flashes. */
public final class GammaRayFx{
    public static final Color green = Color.valueOf("52f595"), pale = Color.valueOf("d8ffe3");
    public static final Effect hit = new Effect(22f, 160f, e -> {
        Draw.color(pale, green, e.fin());
        Lines.stroke(1.4f * e.fout());
        for(int i = 0; i < 4; i++){
            float angle = e.rotation + i * 90f;
            Lines.lineAngle(e.x + Angles.trnsx(angle, 3f + e.fin() * 12f),
                e.y + Angles.trnsy(angle, 3f + e.fin() * 12f), angle, 5f + e.fout() * 14f);
        }
        Lines.poly(e.x, e.y, 6, 3f + e.fin() * 14f, e.rotation + e.fin() * 30f);
        Draw.reset();
    });
    public static final Effect shoot = new Effect(12f, 100f, e -> {
        Draw.color(pale, green, e.fin());
        Lines.stroke(2f * e.fout());
        Lines.lineAngle(e.x, e.y, e.rotation, 9f + e.fout() * 28f);
        for(int side = -1; side <= 1; side += 2)
            Lines.lineAngle(e.x, e.y, e.rotation + side * 24f, 5f + e.fout() * 12f);
        Draw.reset();
    });
}
