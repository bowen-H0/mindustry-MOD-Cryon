package cryon.Type;

import arc.Core;
import arc.math.Mathf;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.gen.Building;
import mindustry.Vars;
import mindustry.entities.Fires;
import mindustry.world.blocks.power.NuclearReactor;
import mindustry.world.meta.Stat;

/** Thorium-style game reactor: green catastrophe, damaged-building ignition and RBMK fallout. */
public class AravisFissionReactor extends NuclearReactor{
    public float fireLifetime=1800f;
    public final RBMKReactor.NeutronProps fallout=new RBMKReactor.NeutronProps();

    public AravisFissionReactor(String name){
        super(name);
        heatOutput=0f;
        explodeEffect=cryon.Fx.AravisFissionFx.explosion;
        buildType=AravisFissionBuild::new;
    }
    @Override public void setStats(){
        super.setStats();
        stats.add(Stat.explosiveness,table->{
            table.add(Core.bundle.format("cryon.aravis-fission.catastrophe",explosionRadius,explosionDamage,
                Math.round(fallout.falloutLife/60f),Math.round(fireLifetime/60f))).left().wrap().width(420f);
        });
    }
    public class AravisFissionBuild extends NuclearReactorBuild{
        @Override public float heatFrac(){return 0f;}
        @Override public void createExplosion(){
            boolean exploded=shouldExplode();
            boolean authoritative=!Vars.net.client()&&Vars.state.rules.reactorExplosions;
            Seq<Building> targets=new Seq<>();
            Seq<Float> healthBefore=new Seq<>();
            float radius=explosionRadius*Vars.tilesize;
            if(exploded&&authoritative){
                // Native blast damage to buildings is queued. Snapshot candidate buildings now,
                // then verify actual health loss after that queue instead of igniting empty ground.
                Vars.indexer.eachBlock(null,x,y,radius+64f,other->other!=this,other->{
                    targets.add(other);healthBefore.add(other.health);
                });
            }
            super.createExplosion();
            if(!exploded||!authoritative)return;
            final float blastX=x,blastY=y;
            Time.run(0f,()->{
                if(!Vars.state.isGame()||!Vars.state.rules.fire)return;
                for(int i=0;i<targets.size;i++){
                    Building target=targets.get(i);
                    if(!target.isValid()||target.health<=0||target.health>=healthBefore.get(i)
                        ||Vars.world.build(target.tileX(),target.tileY())!=target||target.tile.floor().isLiquid)continue;
                    Fires.create(target.tile);
                    var fire=Fires.get(target.tile);
                    if(fire!=null)fire.lifetime=Math.max(fire.lifetime,fireLifetime);
                }
            });
            RBMKReactor.spawnFallout(blastX,blastY,radius,fallout);
            for(int i=0;i<6;i++){
                float angle=i*60f;
                RBMKReactor.spawnFallout(blastX+Mathf.cosDeg(angle)*radius*.6f,
                    blastY+Mathf.sinDeg(angle)*radius*.6f,radius*.3f,fallout);
            }
            RBMKReactor.applyContam(blastX,blastY,radius,fallout.falloutStatusTime);
        }
    }
}
