package cryon.Fx;

import arc.graphics.Color;
import arc.math.Interp;
import mindustry.entities.Effect;
import mindustry.entities.effect.*;
import mindustry.graphics.Layer;

/** A large pale-green blast: flash, broad shock fronts, rolling cloud and radial streaks.
 * Visual reference: the locally inspected Saturation Firepower 3.4.4.3 crack-blast reactor.
 * All layers use native vector/particle effects and require no external mod or sprite assets.
 */
public final class AravisFissionFx{
    public static final Color green=Color.valueOf("8fffa1"),ember=Color.valueOf("45b86b"),
        smoke=Color.valueOf("596c6188");
    public static final float visualRadius=560f;
    public static final Effect explosion=create();

    private static WaveEffect wave(float delay,float radius,float duration,float stroke){
        WaveEffect effect=new WaveEffect();
        effect.startDelay=delay;effect.lifetime=duration;effect.clip=1500f;
        effect.sizeFrom=12f;effect.sizeTo=radius;effect.strokeFrom=stroke;effect.strokeTo=0f;
        effect.interp=Interp.circleOut;
        effect.colorFrom=Color.white.cpy();effect.colorTo=green.cpy();
        effect.lightColor=green.cpy();effect.lightOpacity=.18f;effect.lightScl=1.15f;
        return effect;
    }
    private static ParticleEffect cloud(int count,float delay,float length,float radius,float duration,Color from,Color to){
        ParticleEffect effect=new ParticleEffect();
        effect.particles=count;effect.startDelay=delay;effect.length=length;
        effect.baseLength=0f;effect.lifetime=duration;effect.clip=1500f;
        effect.sizeFrom=radius;effect.sizeTo=0f;
        effect.interp=Interp.pow5Out;effect.sizeInterp=Interp.pow5In;
        effect.colorFrom=from.cpy();effect.colorTo=to.cpy();
        effect.layer=Layer.effect-.2f;
        return effect;
    }
    private static Effect create(){
        ParticleEffect flash=cloud(1,0f,0f,10f,10f,Color.white,Color.valueOf("e1ffe488"));
        flash.sizeTo=240f;flash.sizeInterp=Interp.pow5Out;
        ParticleEffect afterglow=cloud(1,8f,0f,240f,42f,Color.valueOf("8fffa188"),Color.valueOf("8fffa100"));
        afterglow.sizeInterp=Interp.pow2Out;
        ParticleEffect rolling=cloud(68,1f,480f,52f,300f,Color.valueOf("e1ffe4bb"),Color.valueOf("7cbb87aa"));
        ParticleEffect smokeOuter=cloud(48,6f,visualRadius,42f,390f,smoke,Color.valueOf("596c6100"));
        ParticleEffect smokeInner=cloud(36,12f,390f,70f,330f,Color.valueOf("a6b8a788"),Color.valueOf("586b5d00"));
        ParticleEffect sparks=cloud(76,0f,520f,8f,95f,Color.white,ember);
        sparks.sizeInterp=Interp.pow2In;
        ParticleEffect streaks=new ParticleEffect();
        streaks.particles=44;streaks.line=true;streaks.strokeFrom=6f;streaks.strokeTo=0f;
        streaks.lenFrom=100f;streaks.lenTo=4f;streaks.baseLength=30f;streaks.length=490f;
        streaks.lifetime=58f;streaks.interp=Interp.pow3Out;streaks.clip=1500f;
        streaks.colorFrom=Color.white.cpy();streaks.colorTo=green.cpy();
        return new MultiEffect(flash,afterglow,wave(0f,visualRadius,72f,38f),
            wave(12f,450f,96f,20f),rolling,smokeOuter,smokeInner,sparks,streaks);
    }
}
