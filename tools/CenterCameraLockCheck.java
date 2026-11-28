import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.world.Tile;

/** Actual packaged director in a generated fixture, independent of map format changes. */
public final class CenterCameraLockCheck{
    static Class<?> directorType;
    static Object director;
    static Building processor;
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    public static void main(String[] args){
        try{ run(); System.exit(0); }
        catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void run() throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles(); Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings(); Fi data = new Fi(Files.createTempDirectory("cryon-radio-script-").toFile());
        Core.settings.setDataDirectory(data); Core.bundle = I18NBundle.createBundle(new Fi("bundles/bundle"));
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init(); Core.settings.setJson(mindustry.io.JsonIO.json);
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        var mod = Vars.mods.locateMod("cryon"); check(mod != null && !mod.hasContentErrors(), "packaged content errors");
        ClassLoader loader=mod.main.getClass().getClassLoader();
        Class<?> scriptType=loader.loadClass("cryon.Script.CenterCameraLockScript");
        scriptType.getMethod("install").invoke(null);
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(80,60,tiles -> {
            tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());
            tiles.get(5,5).setBlock(Blocks.coreShard,Team.sharded);
            tiles.get(12,12).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);
            tiles.get(18,12).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);
        });
        Vars.state.set(mindustry.core.GameState.State.playing);
        Building first=Vars.world.build(12,12),second=Vars.world.build(18,12);
        configure(first,"center-camera-lock");
        Object attached=first.getClass().getField("script").get(first);
        check(scriptType.isInstance(attached),"script registry/processor attachment failed");
        // A dedicated server must run this script without needing a camera or input.
        first.updateTile();
        Fi save=data.child("center-lock.msav");
        SaveIO.write(save);SaveIO.load(save);
        first=Vars.world.build(12,12);second=Vars.world.build(18,12);
        check(scriptType.isInstance(first.getClass().getField("script").get(first)),"script lost on save/load");
        Vars.state.set(mindustry.core.GameState.State.playing);
        Core.camera=new arc.graphics.Camera();
        Core.assets=new arc.assets.AssetManager();
        arc.util.ArcNativesLoader.load();
        Vars.player=Player.create();
        Vars.control=new mindustry.core.Control();
        Vars.control.input=new mindustry.input.InputHandler(){
            @Override public void useSchematic(mindustry.game.Schematic schematic,boolean flush){}
        };
        var input=Vars.control.input;
        input.logicCutscene=false;input.logicCamSpeed=0.2f;input.logicCamPan.set(40f,60f);
        Vars.headless=false;
        Unit playerUnit=UnitTypes.alpha.create(Team.sharded);playerUnit.set(40f,40f);playerUnit.add();
        Vars.player.team(Team.sharded);Vars.player.unit(playerUnit);
        playerUnit.vel.set(4f,3f);
        Core.camera.position.set(30f,40f);
        Events.fire(EventType.Trigger.update);
        check(input.logicCutscene,"native input lock was not enabled");
        centered();
        check(playerUnit.vel.isZero(),"player movement did not stop");
        Core.camera.position.set(100f,200f);input.logicCutscene=false;
        Events.fire(EventType.Trigger.preDraw);
        check(input.logicCutscene,"camera lock did not recover from another camera controller");centered();
        Vars.state.set(mindustry.core.GameState.State.paused);
        Core.camera.position.set(1f,2f);Events.fire(EventType.Trigger.preDraw);centered();
        Vars.state.set(mindustry.core.GameState.State.playing);
        configure(second,"center-camera-lock");configure(first,"");
        check(input.logicCutscene,"removing one of two processors released the remaining lock");
        second.enabled=false;Events.fire(EventType.Trigger.update);
        restored(input);
        second.enabled=true;Events.fire(EventType.Trigger.update);centered();
        Vars.state.rules.editor=true;Events.fire(EventType.Trigger.update);restored(input);
        Vars.state.rules.editor=false;Events.fire(EventType.Trigger.update);centered();
        second.tile.setAir();restored(input);
        configure(first,"center-camera-lock");Events.fire(EventType.Trigger.update);centered();
        // Restore the previous owner if the script takes over an existing cutscene.
        configure(first,"");input.logicCutscene=true;
        configure(first,"center-camera-lock");Events.fire(EventType.Trigger.update);
        configure(first,"");check(input.logicCutscene,"pre-existing input lock was not restored");
        input.logicCutscene=false;
        configure(first,"center-camera-lock");Events.fire(EventType.Trigger.update);
        Events.fire(new EventType.ResetEvent());restored(input);
        Vars.headless=true;
        System.out.println("PASS: processor registration, headless safety, exact camera center, movement stop, pause, multiple processors, disable/removal, editor exemption and reset restoration");
    }
    static void configure(Building build,String id) throws Exception{
        build.getClass().getMethod("setScript",String.class).invoke(build,id);
    }
    static void centered(){
        check(Math.abs(Core.camera.position.x-Vars.world.unitWidth()/2f)<0.001f
            && Math.abs(Core.camera.position.y-Vars.world.unitHeight()/2f)<0.001f,"camera drifted away from map center");
    }
    static void restored(mindustry.input.InputHandler input){
        check(!input.logicCutscene && Math.abs(input.logicCamSpeed-0.2f)<0.001f
            && input.logicCamPan.epsilonEquals(40f,60f,0.001f),"previous camera/input state was not restored");
    }
}
