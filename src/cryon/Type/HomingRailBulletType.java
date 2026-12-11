package cryon.Type;

import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Angles;
import arc.struct.FloatSeq;
import cryon.Features.MapAlliances;
import cryon.Features.OrbitalTargeting;
import mindustry.content.Fx;
import mindustry.entities.*;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.*;

/** Fast rail pulses steer at discrete corners, retaining an unsmoothed angular beam trail. */
public class HomingRailBulletType extends BasicBulletType implements OrbitalTargetingProjectile{
    private static final Color orange = Color.valueOf("feb380");
    public float turnInterval = 2f, turnAngle = 28f, trackingRange = 600f;
    public static class Path{
        public final FloatSeq points = new FloatSeq();
        public float nextTurn;
    }
    private static void drawPath(FloatSeq points, float headX, float headY, float alpha){
        for(int pass = 0; pass < 2; pass++){
            Draw.color(pass == 0 ? orange : Color.white, alpha);
            Lines.stroke((pass == 0 ? 3f : 1f) * alpha);
            for(int i = 0; i + 3 < points.size; i += 2)
                Lines.line(points.get(i), points.get(i + 1), points.get(i + 2), points.get(i + 3), false);
            if(points.size >= 2)
                Lines.line(points.get(points.size - 2), points.get(points.size - 1), headX, headY, false);
        }
        Draw.reset();
    }
    private static final Effect fade = new Effect(12f, 1600f, e -> {
        if(e.data instanceof FloatSeq points) drawPath(points, e.x, e.y, e.fout());
    });
    public HomingRailBulletType(){
        super(30f, 240f);
        lifetime = 22f;
        rangeOverride = 600f;
        width = 7f;
        height = 26f;
        pierce = pierceBuilding = true;
        pierceCap = 4;
        pierceDamageFactor = 0.25f;
        splashDamage = splashDamageRadius = 0f;
        fragBullets = 0;
        homingPower = 0f;
        backColor = hitColor = trailColor = Color.valueOf("feb380");
        frontColor = Color.white;
        shootEffect = Fx.shootSmallColor;
        hitEffect = Fx.hitBulletColor;
        despawnEffect = Fx.none;
        drawSize = 1500f;
    }
    @Override public void init(Bullet b){
        super.init(b);
        Path path = new Path();
        path.points.add(b.x, b.y);
        path.nextTurn = turnInterval;
        b.data = path;
    }
    @Override public void update(Bullet b){
        OrbitalTargeting.run(() -> {
            super.update(b);
            if(!(b.data instanceof Path path) || b.time < path.nextTurn) return;
            path.nextTurn = b.time + turnInterval;
            Teamc target = Units.bestTarget(b.team, b.x, b.y, trackingRange,
                u -> u.checkTarget(collidesAir, collidesGround) && u.targetable(b.team)
                    && !b.hasCollided(u.id) && !MapAlliances.allied(u.team, b.team),
                build -> build.block.targetable && !b.hasCollided(build.id) && !MapAlliances.allied(build.team, b.team), UnitSorts.strongest);
            if(target == null) return;
            float next = Angles.moveToward(b.rotation(), b.angleTo(target), turnAngle);
            if(Angles.angleDist(next, b.rotation()) < 0.1f) return;
            path.points.add(b.x, b.y);
            if(path.points.size > 28) path.points.removeRange(0, 1);
            b.rotation(next);
            b.vel.setAngle(next);
        });
    }
    @Override public void draw(Bullet b){
        if(b.data instanceof Path path) drawPath(path.points, b.x, b.y, 0.85f);
        super.draw(b);
    }
    @Override public void removed(Bullet b){
        if(b.data instanceof Path path) fade.at(b.x, b.y, 0f, backColor, new FloatSeq(path.points));
        super.removed(b);
    }
}
