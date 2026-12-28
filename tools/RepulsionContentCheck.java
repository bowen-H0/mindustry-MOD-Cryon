import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.net.Net;

/** Loads the packaged HJSON with lazy graphics resources still uninitialized. */
public class RepulsionContentCheck {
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

        var turret = Vars.content.block("cryon-repulsion");
        check(turret != null && turret.getClass().getSimpleName().equals("RepulsionTurret"), "Repulsion content missing");
        var shader = turret.getClass().getDeclaredField("inverse");
        shader.setAccessible(true);
        check(shader.get(turret) == null, "Shader should remain lazy during content loading");
        var belt = Vars.content.block("cryon-nickel-conveyor");
        check(belt.placeablePlayer && belt.inEditor && !belt.hideDatabase, "Nickel conveyor remains hidden");
        check(Vars.content.block("cryon-vacuum-segment") == null, "Tokamak remains registered");
        System.out.println("PASS: packaged content loads, repulsion shader stays lazy, nickel conveyor enabled, tokamak removed");
    }
}
