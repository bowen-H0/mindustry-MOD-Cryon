package cryon.Type;

import mindustry.gen.UnitEntity;

/** Damage reduction at the raw-damage boundary also covers armor-piercing attacks. */
public class EonEntity extends UnitEntity{
    public static int entityId;
    public transient float barrierAngle;
    public static final int barrierHitSlots = 8;
    public transient final float[] barrierAngles = new float[barrierHitSlots];
    public transient final float[] barrierStrengths = new float[barrierHitSlots];
    public void recordBarrierHit(float angle){
        barrierAngle = angle;
        int slot = 0;
        for(int i = 0; i < barrierHitSlots; i++){
            if(barrierStrengths[i] > 0f && arc.math.Angles.angleDist(barrierAngles[i], angle) < 12f){ slot = i; break; }
            if(barrierStrengths[i] < barrierStrengths[slot]) slot = i;
        }
        barrierAngles[slot] = angle;
        barrierStrengths[slot] = 1f;
    }
    public void fadeBarrierHits(float delta){
        for(int i = 0; i < barrierHitSlots; i++) barrierStrengths[i] = Math.max(0f, barrierStrengths[i] - delta / 40f);
    }
    @Override public void collision(mindustry.gen.Hitboxc other, float x, float y){
        if(other instanceof mindustry.gen.Bullet bullet && bullet.team != team) recordBarrierHit(angleTo(other));
        super.collision(other, x, y);
    }
    @Override public float mass(){ return super.mass() * 4f; }
    @Override public int classId(){ return entityId; }
    @Override public void rawDamage(float amount){
        super.rawDamage(amount > 0f ? amount * 0.1f : amount);
    }
}
