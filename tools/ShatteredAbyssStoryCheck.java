import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.net.Net;

/** Loads the packaged HJSON with lazy graphics resources still uninitialized. */
public class ShatteredAbyssStoryCheck {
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


        Vars.logic=new mindustry.core.Logic();Vars.logic.reset();
        Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(90,90,tiles->{tiles.fill();for(var tile:tiles) tile.setFloor(mindustry.content.Blocks.stone.asFloor());});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.delta=16f;
        Vars.world.tile(5,5).setBlock(mindustry.content.Blocks.coreShard,mindustry.game.Team.sharded);
        Vars.world.tile(65,65).setBlock(mindustry.content.Blocks.coreShard,mindustry.game.Team.crux);
        Vars.world.tile(75,75).setBlock(mindustry.content.Blocks.coreShard,mindustry.game.Team.crux);
        var floor=Vars.content.block("cryon-blast-marking-floor").asFloor();
        Vars.world.tile(40,40).setFloor(floor);Vars.world.tile(41,40).setFloor(floor);Vars.world.tile(50,50).setFloor(floor);
        Vars.world.tile(10,10).setBlock(Vars.content.block("cryon-java-processor"),mindustry.game.Team.sharded);
        var processor=Vars.world.tile(10,10).build;
        processor.getClass().getMethod("setScript",String.class).invoke(processor,"orbital-reinforcement-story");
        Object script=processor.getClass().getField("script").get(processor);
        var update=script.getClass().getMethod("update");
        int units=mindustry.gen.Groups.unit.size();
        update.invoke(script);
        check(!Vars.state.rules.tags.getBool("cryon-orbital-story-strike-started"),"Strike fired before core destruction");
        Vars.world.tile(65,65).remove();Time.time+=16f;update.invoke(script);
        check(Vars.state.rules.tags.getBool("cryon-orbital-story-strike-started"),"One destroyed core did not trigger strike");
        check(Vars.world.tile(75,75).build!=null,"Second enemy core should remain intact");
        var strikes=(arc.struct.Seq<?>)script.getClass().getField("strikes").get(script);
        check(strikes.size==2,"Connected marker patches were not grouped");
        for(Object strike:strikes){
            check(strike.getClass().getField("power").getFloat(strike)==3f,"Story nuke power is not 3");
            check(strike.getClass().getField("blastRadius").getFloat(strike)==720f,"Story nuke radius is incorrect");
            float x=strike.getClass().getField("tx").getFloat(strike),y=strike.getClass().getField("ty").getFloat(strike);
            check(Vars.world.tileWorld(x,y).floor()==floor,"Nuke target is not marked floor");
        }
        java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
        script.getClass().getMethod("write",arc.util.io.Writes.class).invoke(script,new arc.util.io.Writes(new java.io.DataOutputStream(bytes)));
        script.getClass().getMethod("read",arc.util.io.Reads.class).invoke(script,new arc.util.io.Reads(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))));
        Time.time+=16f;update.invoke(script);
        check(strikes.size==2,"Read caused duplicate strikes");
        check(mindustry.gen.Groups.unit.size()==units,"Story spawned reinforcements");
        System.out.println("PASS: one-core trigger, marked patch targets, no reinforcements, saved strike round trip");
    }
}
