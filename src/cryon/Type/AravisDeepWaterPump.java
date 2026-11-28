package cryon.Type;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.util.Strings;
import cryon.Content.AravisEnvironment;
import cryon.Features.CryonContent;
import mindustry.content.Blocks;
import mindustry.graphics.Layer;
import mindustry.world.Block;
import mindustry.world.blocks.production.SolidPump;
import mindustry.world.meta.Stat;

/** Native solid pumping with a private groundwater attribute, unaffected by sandstorm water penalties. */
public class AravisDeepWaterPump extends SolidPump{
    public AravisDeepWaterPump(String name){
        super(name);
        attribute=AravisEnvironment.groundwater;
        baseEfficiency=0f;
        buildType=DeepWaterPumpBuild::new;
    }
    @Override public TextureRegion[] icons(){return new TextureRegion[]{region};}
    @Override public void setStats(){
        super.setStats();stats.remove(Stat.tiles);
        stats.add(Stat.tiles,table->{
            Block[] floors={CryonContent.block("oasis-soil"),CryonContent.block("vegetated-soil"),
                CryonContent.block("aeolian-sand"),CryonContent.block("dune-sand"),
                CryonContent.block("gravel-sand"),CryonContent.block("cracked-desert"),Blocks.tar,Blocks.slag};
            table.table(rows->{
                for(Block floor:floors){
                    if(floor==null)continue;
                    float multiplier=floor.attributes.get(attribute);
                    rows.image(floor.uiIcon).size(32f).padRight(8f);
                    rows.add(floor.localizedName).left().padRight(12f);
                    rows.add(Math.round(multiplier*100f)+"%").right().padRight(12f);
                    rows.add(Core.bundle.format("cryon.deep-pump.rate",Strings.autoFixed(multiplier*pumpAmount*60f,2))).right();
                    rows.row();
                }
            });
        });
    }
    public class DeepWaterPumpBuild extends SolidPumpBuild{
        @Override public boolean shouldConsume(){
            return enabled&&validTiles+boost>0.00001f&&super.shouldConsume();
        }
        @Override public void draw(){
            Draw.rect(region,x,y);Draw.z(Layer.blockCracks);drawCracks();Draw.z(Layer.block);drawTeamTop();
        }
    }
}
