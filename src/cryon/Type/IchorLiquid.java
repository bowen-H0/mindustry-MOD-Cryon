package cryon.Type;

import arc.Events;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.struct.*;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.LiquidBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.game.EventType.*;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.type.CellLiquid;
import mindustry.world.Tile;

/** Golden cellular liquid: water-seeking growth, structure corrosion and mass-limited bursts. */
public class IchorLiquid extends CellLiquid{
    public float buildingCorrosion=4f,burstInterval=150f,burstDamage=1400f,burstRadius=16f;
    public float arcInterval=75f,wanderInterval=45f;
    public float burstCost=18f,minimumBurstAmount=28f;
    public int splashCount=6,maxBurstsPerFrame=2;
    public final LiquidBulletType splash;
    public final BulletType arc;
    private static class Pulse{Puddle puddle;float timer,arc,walk;Pulse(Puddle puddle){this.puddle=puddle;}}
    private final IntMap<Pulse> pulses=new IntMap<>();
    private final ObjectFloatMap<Building> corrosionApplied=new ObjectFloatMap<>();
    private float frame=Float.NaN,lastPrune;
    private int frameBursts,frameArcs,frameMoves;
    public static final Effect burstEffect=new Effect(24f,60f,e->{
        Draw.color(Color.valueOf("f6d98e"),Color.valueOf("9b692e"),e.fin());
        Lines.stroke(1.5f*e.fout());Lines.circle(e.x,e.y,2f+e.finpow()*6f);
        for(int i=0;i<6;i++){
            float angle=Mathf.randomSeed(e.id*31L+i,360f),length=e.finpow()*Mathf.randomSeed(e.id*71L+i,4f,18f);
            Fill.circle(e.x+Mathf.cosDeg(angle)*length,e.y+Mathf.sinDeg(angle)*length,Mathf.randomSeed(e.id*97L+i,1.4f,2.4f)*e.fout());
        }
        Draw.reset();
    });
    public IchorLiquid(String name,Color color){
        super(name,color);
        cells=9;colorFrom=Color.valueOf("f6d98e");colorTo=Color.valueOf("9b692e");
        viscosity=.85f;capPuddles=false;spreadTarget=Liquids.water;
        flammability=4f;explosiveness=3f;
        spreadDamage=0f; // Structure damage is handled below, only on spilled liquid, never stored liquid.
        moveThroughBlocks=true;incinerable=false;blockReactive=false;
        canStayOn.add(Liquids.water);canStayOn.add(Liquids.oil);canStayOn.add(Liquids.cryofluid);
        splash=new LiquidBulletType(this){
            @Override public void hitEntity(Bullet bullet,Hitboxc entity,float health){
                if(entity instanceof Unit&&((Unit)entity).type.immunities.contains(IchorLiquid.this.effect))return;
                super.hitEntity(bullet,entity,health);
            }
        };
        splash.speed=1.6f;splash.lifetime=12f;splash.drag=0f;splash.keepVelocity=false;
        splash.damage=200f;splash.orbSize=1.8f;splash.puddleSize=burstCost/splashCount;
        splash.collidesAir=false;splash.despawnHit=true;splash.statusDuration=180f;
        arc=new BulletType(.0001f,0f){
            @Override public void hitEntity(Bullet bullet,Hitboxc entity,float health){
                if(entity instanceof Unit&&((Unit)entity).type.immunities.contains(IchorLiquid.this.effect))return;
                super.hitEntity(bullet,entity,health);
            }
        };
        arc.lifetime=Fx.lightning.lifetime;arc.hitEffect=Fx.hitLancer;arc.despawnEffect=Fx.none;
        arc.status=StatusEffects.shocked;arc.statusDuration=60f;arc.hittable=false;arc.lightColor=color;
        Events.on(ResetEvent.class,event->clearCaches());
        Events.on(WorldLoadEvent.class,event->clearCaches());
    }
    @Override public void init(){
        super.init();splash.status=effect;splash.hitColor=color;splash.lightColor=lightColor;
    }
    private void clearCaches(){pulses.clear();corrosionApplied.clear();frame=Float.NaN;frameBursts=frameArcs=frameMoves=0;lastPrune=Time.time;}
    @Override public void update(Puddle puddle){
        if(Vars.net.client())return;
        super.update(puddle);
        if(puddle.tile==null||!puddle.isAdded()||puddle.amount<=0)return;
        if(frame!=Time.time){frame=Time.time;frameBursts=frameArcs=frameMoves=0;corrosionApplied.clear();}
        if(Time.time-lastPrune>=180f||Time.time<lastPrune){
            var iterator=pulses.iterator();
            while(iterator.hasNext()){
                var entry=iterator.next();Puddle old=entry.value.puddle;
                if(!old.isAdded()||old.id!=entry.key)iterator.remove();
            }
            lastPrune=Time.time;
        }
        Building building=puddle.tile.build;
        if(building!=null&&building.isValid()){
            float damage=buildingCorrosion*Time.delta*Mathf.clamp(puddle.amount/(Puddles.maxLiquid*.5f));
            float applied=corrosionApplied.get(building,0f);
            if(damage>applied){corrosionApplied.put(building,damage);building.damagePierce(damage-applied);}
        }
        Pulse pulse=pulses.get(puddle.id);
        if(pulse==null||pulse.puddle!=puddle){
            pulse=new Pulse(puddle);pulse.timer=Mathf.randomSeed(puddle.id,0f,burstInterval*.4f);pulses.put(puddle.id,pulse);
        }
        pulse.timer=Math.min(burstInterval,pulse.timer+Time.delta);
        pulse.arc+=Time.delta;pulse.walk+=Time.delta;
        if(pulse.arc>=arcInterval&&puddle.amount>=8f&&frameArcs<2){
            pulse.arc=0f;frameArcs++;
            Lightning.create(arc,Team.derelict,color,70f,puddle.x,puddle.y,Mathf.randomSeed(puddle.id+(long)Time.time,360f),4);
        }
        if(pulse.timer>=burstInterval&&puddle.amount>=minimumBurstAmount&&frameBursts<maxBurstsPerFrame){
            pulse.timer=0f;frameBursts++;burst(puddle);
        }
        if(pulse.walk>=wanderInterval&&puddle.amount>=8f&&frameMoves<4){
            pulse.walk=0f;frameMoves++;wander(puddle);
        }
    }
    private void wander(Puddle puddle){
        long seed=puddle.id*7919L+(long)Time.time;
        for(int attempt=0;attempt<8;attempt++){
            int dx=Mathf.randomSeed(seed+attempt*31,-1,1),dy=Mathf.randomSeed(seed+attempt*31+17,-1,1);
            if(dx==0&&dy==0)continue;
            Tile target=Vars.world.tile(puddle.tile.x+dx,puddle.tile.y+dy);
            if(target==null||target.floor().solid||(target.build==null&&target.block().solid))continue;
            Puddle other=Puddles.get(target);
            if(other!=null&&other.liquid!=this&&other.liquid!=Liquids.water)continue;
            float moved=Math.min(18f,puddle.amount*.6f);
            puddle.amount-=moved;Puddles.deposit(target,puddle.tile,this,moved,false,false);return;
        }
    }
    private void burst(Puddle puddle){
        puddle.amount-=burstCost;
        Units.nearby(null,puddle.x,puddle.y,burstRadius,unit->{
            if(!unit.checkTarget(false,true)||unit.type.immunities.contains(effect))return;
            unit.damage(burstDamage*Mathf.lerp(1f,.4f,Mathf.clamp(unit.dst(puddle)/burstRadius)));
            unit.apply(effect,180f);
        });
        Vars.indexer.eachBlock(null,puddle.x,puddle.y,burstRadius,building->building.isValid(),building->
            building.damagePierce(burstDamage*Mathf.lerp(1f,.4f,Mathf.clamp(building.dst(puddle)/burstRadius))));
        long seed=puddle.id*73471L+(long)Time.time*31L;
        for(int i=0;i<splashCount;i++){
            long dropSeed=seed+i*101L;
            splash.create(null,Team.derelict,puddle.x,puddle.y,Mathf.randomSeed(dropSeed,360f),-1f,
                Mathf.randomSeed(dropSeed+17,.45f,1f),Mathf.randomSeed(dropSeed+43,.65f,1f),null);
        }
        Call.effect(burstEffect,puddle.x,puddle.y,0f,color);
    }
}
