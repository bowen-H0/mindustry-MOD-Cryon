package cryon.Type;

import arc.graphics.g2d.*;
import arc.math.*;
import cryon.Fx.GammaRayFx;
import mindustry.gen.Bullet;

/** A compact green version of Eon's spatial leash, independent of status immunity. */
public class GammaPrisonTrapType extends CryoGravityRailBulletType.GravityTrapType{
    public GammaPrisonTrapType(){ color = GammaRayFx.green; }
    public void configure(float radius, float duration, float force){
        pullRadius = radius;
        mergeRadius = radius * 0.45f;
        lifetime = duration;
        pullStrength = force;
        drawSize = radius * 3f;
    }
    @Override public void draw(Bullet b){
        super.draw(b);
        float alpha = Mathf.clamp((b.lifetime - b.time) / 16f);
        Draw.color(color, alpha * 0.75f);
        Lines.stroke(1.1f);
        float radius = pullRadius * 0.38f;
        Lines.poly(b.x, b.y, 6, radius, 30f);
        for(int i = 0; i < 6; i++){
            float angle = i * 60f + 30f;
            float x = b.x + Angles.trnsx(angle, radius), y = b.y + Angles.trnsy(angle, radius);
            Fill.square(x, y, 1.4f, 45f);
            Lines.lineAngle(x, y, angle, 3f + Mathf.absin(b.time, 5f, 4f));
        }
        Draw.reset();
    }
}
