package cryon.Type;

import arc.graphics.Color;
import mindustry.content.*;
import mindustry.entities.effect.*;
import mindustry.world.blocks.power.ConsumeGenerator;
import mindustry.world.draw.*;

/** Native neoplasia-style generator with golden cellular reaction and Ichor overflow. */
public class InfestationReactor extends ConsumeGenerator{
    public InfestationReactor(String name){
        super(name);
        canOverdrive=false;
        Color gold=Color.valueOf("f6d98e");
        explodeEffect=new MultiEffect(Fx.bigShockwave,new WrapEffect(Fx.titanSmoke,gold),IchorLiquid.burstEffect);
        drawer=new DrawMulti(
            new DrawRegion("-bottom"),new DrawLiquidTile(Liquids.oil,3f),
            new DrawCircles(){{color=gold.cpy().a(.8f);strokeMax=3.25f;radius=65f/4f;amount=5;timeScl=200f;}},
            new DrawRegion("-center"),
            new DrawCells(){{color=Color.valueOf("cca052");particleColorFrom=gold;particleColorTo=Color.valueOf("9b692e");particles=50;range=4f;radius=2f;}},
            new DrawDefault(),new DrawRegion("-top1"),
            new DrawGlowRegion("-glow"){{color=Color.valueOf("b87d29");alpha=.7f;}}
        );
    }
}
