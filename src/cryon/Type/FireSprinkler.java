package cryon.Type;

import arc.graphics.Color;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Liquids;
import mindustry.entities.Fires;
import mindustry.entities.bullet.LiquidBulletType;
import mindustry.gen.*;
import mindustry.graphics.Drawf;
import mindustry.world.Block;
import mindustry.world.meta.*;

/** Blind radial sprinkler: detects fire presence, without tracking or aiming at any target. */
public class FireSprinkler extends Block{
    public float range=64f,waterUse=.1f;
    public final LiquidBulletType waterShot;
    public static final Color waterColor=Color.valueOf("9bcfff");
    public FireSprinkler(String name){
        super(name);update=solid=hasLiquids=true;canOverdrive=false;
        buildType=FireSprinklerBuild::new;
        consumeLiquid(Liquids.water,waterUse);
        waterShot=new LiquidBulletType(Liquids.water);
        waterShot.speed=4f;waterShot.lifetime=16f;waterShot.drag=0f;waterShot.keepVelocity=false;
        waterShot.damage=0f;waterShot.knockback=0f;waterShot.despawnHit=true;
    }
    @Override public void setStats(){super.setStats();stats.add(Stat.range,range/Vars.tilesize,StatUnit.blocks);}
    public class FireSprinklerBuild extends Building{
        public boolean spraying;
        private boolean fireNearby;
        private float scanTimer=6f,sprayTimer,sprayAngle;
        private boolean scan(){
            boolean found=false;int radius=Mathf.ceil(range/Vars.tilesize);
            for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
                var target=Vars.world.tile(tile.x+dx,tile.y+dy);
                if(target==null||!within(target.worldx(),target.worldy(),range)||!Fires.has(target.x,target.y))continue;
                found=true;
            }
            return found;
        }
        @Override public boolean shouldConsume(){return enabled&&fireNearby;}
        @Override public void updateTile(){
            if(Vars.net.client())return;
            scanTimer+=Time.delta;
            if(scanTimer>=6f){scanTimer=0f;fireNearby=scan();}
            spraying=enabled&&fireNearby&&efficiency>0f;
            if(!spraying)return;
            sprayTimer+=edelta();
            while(sprayTimer>=3f){
                sprayTimer-=3f;
                for(int i=0;i<4;i++)waterShot.createNet(team,x,y,sprayAngle+i*90f,0f,1f,1f);
                sprayAngle=(sprayAngle+11f)%360f;
            }
        }
        @Override public void drawSelect(){super.drawSelect();Drawf.dashCircle(x,y,range,waterColor);}
    }
}
