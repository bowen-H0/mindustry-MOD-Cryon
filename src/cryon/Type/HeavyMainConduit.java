package cryon.Type;

import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.util.Eachable;
import arc.math.geom.Geometry;
import mindustry.world.Tile;
import mindustry.type.Liquid;
import mindustry.gen.Building;
import mindustry.entities.Puddles;
import arc.util.Nullable;
import mindustry.entities.units.BuildPlan;
import mindustry.world.blocks.liquid.Conduit;
import static mindustry.Vars.*;

/** A larger nickel conduit with its own shell artwork and native liquid transport. */
public class HeavyMainConduit extends Conduit{
    public HeavyMainConduit(String name){
        super(name);
        size=2;
        buildType=HeavyMainConduitBuild::new;
    }

    @Override public TextureRegion[] icons(){return new TextureRegion[]{botRegions[0],topRegions[0]};}

    private int reach(int direction){return direction<2?size/2+1:(size-1)/2+1;}
    private Tile edge(Tile tile,int direction){
        return world.tile(tile.x+Geometry.d4x(direction)*reach(direction),tile.y+Geometry.d4y(direction)*reach(direction));
    }

    @Override public boolean blends(Tile tile,int rotation,int direction){
        Tile near=edge(tile,arc.math.Mathf.mod(rotation-direction,4));
        Building other=near==null?null:near.build;
        return other!=null && other.team==tile.team() && blends(tile,rotation,other.tileX(),other.tileY(),other.rotation,other.block);
    }

    private boolean faces(int x,int y,int s,int rot,int ox,int oy,int os){
        int left=x-(s-1)/2,right=x+s/2,bottom=y-(s-1)/2,top=y+s/2;
        int ol=ox-(os-1)/2,or=ox+os/2,ob=oy-(os-1)/2,ot=oy+os/2;
        if(rot==0) return right+1==ol && bottom<=ot && top>=ob;
        if(rot==1) return top+1==ob && left<=or && right>=ol;
        if(rot==2) return left-1==or && bottom<=ot && top>=ob;
        return bottom-1==ot && left<=or && right>=ol;
    }

    @Override public boolean blends(Tile tile,int rotation,int ox,int oy,int otherrot,mindustry.world.Block other){
        boolean forward=faces(tile.x,tile.y,size,rotation,ox,oy,other.size);
        return other.hasLiquids && (other.outputsLiquid || forward)
            && (forward || !other.rotatedOutput(ox,oy,tile) || faces(ox,oy,other.size,otherrot,tile.x,tile.y,size));
    }

    @Override public int[] getTiling(BuildPlan plan,Eachable<BuildPlan> list){
        if(plan.tile()==null) return null;
        BuildPlan[] neighbors=new BuildPlan[4];
        list.each(other->{
            if(other==plan || other.breaking) return;
            for(int d=0;d<4;d++){
                int x=plan.x+Geometry.d4x(d)*reach(d),y=plan.y+Geometry.d4y(d)*reach(d);
                int s=other.block.size;
                if(x>=other.x-(s-1)/2 && x<=other.x+s/2 && y>=other.y-(s-1)/2 && y<=other.y+s/2) neighbors[d]=other;
            }
        });
        return buildBlending(plan.tile(),plan.rotation,neighbors,plan.worldContext);
    }

    public class HeavyMainConduitBuild extends ConduitBuild{
        private Tile outlet(){
            // Even-sized blocks extend one extra tile north/east of their anchor.
            int reach=rotation<2?size/2+1:(size-1)/2+1;
            return world.tile(tile.x+Geometry.d4x(rotation)*reach,tile.y+Geometry.d4y(rotation)*reach);
        }

        @Override public float moveLiquidForward(boolean leak,Liquid liquid){
            Tile next=outlet();
            if(next==null) return 0f;
            if(next.build!=null) return moveLiquid(next.build,liquid);
            if(leak && !next.block().solid && !next.block().hasLiquids){
                float amount=liquids.get(liquid)/1.5f;
                Puddles.deposit(next,tile,liquid,amount,true,true);
                liquids.remove(liquid,amount);
            }
            return 0f;
        }

        @Override public @Nullable Building next(){
            Tile next=outlet();
            return next!=null && next.build instanceof ConduitBuild?next.build:null;
        }

        @Override public Building front(){Tile near=edge(tile,rotation);return near==null?null:near.build;}
        @Override public Building back(){Tile near=edge(tile,(rotation+2)%4);return near==null?null:near.build;}

        // Retain ConduitBuild.draw(): native blendbits, flips, connector slices and caps.
        // Only the liquid frame and corner padding need scaling for the larger footprint.
        @Override protected void drawAt(float px,float py,int bits,int rot,SliceMode slice){
            px=x+(px-x)*size;py=y+(py-y)*size;
            float angle=rot*90f;
            Draw.color(botColor);
            Draw.rect(sliced(botRegions[bits],slice),px,py,angle);
            int frame=liquids.current().getAnimationFrame(),gas=liquids.current().gas?1:0;
            int wrap=(rot+(yscl==-1?3:0))%4;
            TextureRegion fluid=bits==1 && padCorners?rotateRegions[wrap][gas][frame]:renderer.fluidFrames[gas][frame];
            float halfPad=0.75f*size;
            float ox=bits==1 && padCorners?(wrap==0 || wrap==3?halfPad:-halfPad):0f;
            float oy=bits==1 && padCorners?(wrap<2?halfPad:-halfPad):0f;
            float sx=Draw.xscl,sy=Draw.yscl;
            Draw.scl(size,size);
            mindustry.graphics.Drawf.liquid(sliced(fluid,slice),px+ox,py+oy,smoothLiquid,liquids.current().color.write(arc.util.Tmp.c1).a(1f));
            Draw.scl(sx,sy);
            Draw.rect(sliced(topRegions[bits],slice),px,py,angle);
        }
    }
}
