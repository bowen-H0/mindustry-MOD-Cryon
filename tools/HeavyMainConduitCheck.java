import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.net.Net;

/** Loads the packaged HJSON with lazy graphics resources still uninitialized. */
public class HeavyMainConduitCheck {
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    public static void main(String[] args){
        try { run(); System.exit(0); }
        catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception {
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi(Files.createTempDirectory("cryon-repulsion-content-").toFile()));
        Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlanuch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(mod!=null&&!mod.hasContentErrors(),"packaged content errors");


        var block=Vars.content.block("cryon-heavy-main-conduit");
        check(block instanceof mindustry.world.blocks.liquid.Conduit && block.size==2,"Missing 2x2 conduit");
        check(block.category==mindustry.type.Category.liquid,"Wrong build category");
        check(block.requirements.length==1 && block.requirements[0].item==Vars.content.item("cryon-nickel") && block.requirements[0].amount==4,"Wrong nickel cost");
        check(block.liquidCapacity==20f && block.liquidPressure==1f,"Ordinary conduit parameters changed");
        Vars.logic=new mindustry.core.Logic();Vars.logic.reset();
        Vars.world.loadGenerator(50,50,tiles->{tiles.fill();for(var tile:tiles) tile.setFloor(mindustry.content.Blocks.stone.asFloor());});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.delta=1f;
        for(int rotation=0;rotation<4;rotation++){
            Vars.world.tile(20,20).setBlock(block,mindustry.game.Team.sharded,rotation);
            int nx=20+arc.math.geom.Geometry.d4x(rotation)*2,ny=20+arc.math.geom.Geometry.d4y(rotation)*2;
            Vars.world.tile(nx,ny).setBlock(block,mindustry.game.Team.sharded,rotation);
            var first=Vars.world.tile(20,20).build;var second=Vars.world.tile(nx,ny).build;
            first.liquids.add(mindustry.content.Liquids.water,20f);
            for(int i=0;i<60;i++){Time.time+=1f;first.updateTile();}
            check(second.liquids.get(mindustry.content.Liquids.water)>0f,"No water transfer in rotation "+rotation);
            Vars.world.tile(20,20).remove();Vars.world.tile(nx,ny).remove();
        }
        Vars.world.tile(20,20).setBlock(block,mindustry.game.Team.sharded,0);
        var center=Vars.world.tile(20,20).build;
        // Native autotiler cases: straight, elbow, T with back, side T, cross.
        int[][] arms={{},{1},{1,2},{1,3},{1,2,3}};
        int[] expected={0,1,2,4,3};
        for(int c=0;c<arms.length;c++){
            for(int d=0;d<4;d++) Vars.world.tile(20+arc.math.geom.Geometry.d4x(d)*2,20+arc.math.geom.Geometry.d4y(d)*2).remove();
            for(int d:arms[c]) Vars.world.tile(20+arc.math.geom.Geometry.d4x(d)*2,20+arc.math.geom.Geometry.d4y(d)*2).setBlock(block,mindustry.game.Team.sharded,(d+2)%4);
            center.onProximityUpdate();
            check(center.getClass().getField("blendbits").getInt(center)==expected[c],"Wrong native connection sprite for case "+c);
        }
        System.out.println("PASS: heavy main conduit loads, 2x2, 4 nickel, ordinary capacity and pressure, four-direction water transfer, five native connection cases");
    }
}
