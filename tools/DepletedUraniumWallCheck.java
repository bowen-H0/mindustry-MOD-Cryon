import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.net.Net;
import mindustry.type.Item;
import mindustry.world.*;
import mindustry.world.blocks.defense.Wall;

/** Native wall registration, material ratios, Aravis research and incoming armor damage. */
public class DepletedUraniumWallCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){try{run();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
    static void run()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/depleted-uranium-wall-check"));Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        Wall small=(Wall)Vars.content.block("cryon-depleted-uranium-wall"),large=(Wall)Vars.content.block("cryon-depleted-uranium-wall-large");
        check(small!=null&&large!=null&&small.size==1&&large.size==2,"Missing walls or wrong footprints");
        check(small.health==1800&&large.health==7200&&small.armor==16&&large.armor==16,"Wrong health/armor");
        Item alloy=Vars.content.item("cryon-ashes-alloy"),uranium=Vars.content.item("cryon-uranium");
        check(small.requirements.length==2&&large.requirements.length==2,"Unexpected construction material");
        check(small.requirements[0].amount>0,"Empty construction requirements");
        for(var entry:small.requirements){
            check(entry.item==alloy||entry.item==uranium,"Wrong construction item");
            var target=java.util.Arrays.stream(large.requirements).filter(s->s.item==entry.item).findFirst().orElseThrow();
            check(target.amount==entry.amount*4,"Large wall material ratio incorrect");
        }
        for(var b:Vars.content.blocks())b.uiIcon=new arc.graphics.g2d.TextureRegion();for(var i:Vars.content.items())i.uiIcon=new arc.graphics.g2d.TextureRegion();
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);
        check(small.techNode!=null&&small.techNode.parent.content.name.equals("cryon-armor-alloy-wall"),"Missing small wall research parent");
        check(large.techNode!=null&&large.techNode.parent.content==small,"Missing large wall research parent");
        for(Wall wall:new Wall[]{small,large})check(wall.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"Wrong planet ownership");
        Vars.logic=new Logic();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(50,50,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
        for(int i=0;i<2;i++){
            Wall wall=i==0?small:large;Tile tile=Vars.world.tile(15+i*10,20);tile.setBlock(wall,Team.sharded);
            var build=tile.build;check(build.maxHealth==wall.health,"Placed wall has wrong health");
            float before=build.health;var bullet=mindustry.gen.Bullet.create();bullet.type=new mindustry.entities.bullet.BasicBulletType(1f,100f);bullet.damage=100f;bullet.buildingDamageMultiplier=1f;bullet.team=Team.crux;build.collision(bullet);check(Math.abs(build.health-(before-84f))<.001f,"Armor damage mismatch: before="+before+", after="+build.health+", armorMultiplier="+bullet.type.armorMultiplier+", blockArmorMultiplier="+bullet.type.blockArmorMultiplier+", buildingDamageMultiplier="+bullet.type.buildingDamageMultiplier);
            int[] footprint={0};tile.getLinkedTiles(t->{check(t.build==build,"Multiblock split");footprint[0]++;});
            check(footprint[0]==wall.size*wall.size,"Wrong placed footprint");
            check(!wall.hasPower&&!wall.hasLiquids&&!wall.hasItems,"Wall requires operating resources");
        }
        System.out.println("DEPLETED_URANIUM_WALL_PASS: both native walls, footprints, health/armor, ember alloy+uranium, 4x material/durability ratio, Aravis research and damage reduction");
    }
}
