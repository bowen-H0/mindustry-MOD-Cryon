import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.math.Mathf;
import arc.util.*;
import mindustry.*;
import mindustry.game.Universe;
import mindustry.net.Net;
import java.lang.reflect.*;

/** Real universe rotation, clock persistence and campaign-turn isolation. */
public class StarMapTimeCheck{
    static Class<?> settings;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static boolean apply(int minute)throws Exception{return (boolean)settings.getMethod("applyMinutes",int.class).invoke(null,minute);}
    static float angleDifference(float a,float b){return Math.abs(Mathf.mod(a-b+180f,360f)-180f);}
    public static void main(String[] args){
        try{test();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}
    }
    static void test()throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/star-map-time-check"));
        Core.settings.load();
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        settings=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Features.StarMapTime");
        var planet=Vars.content.planet("cryon-cryon");
        var depths=Vars.content.planet("cryon-cryon-depths");
        float period=planet.rotateTime;
        int turn=Vars.universe.turn();
        for(float initial:new float[]{0f,10000f,100000f}){
            for(int minute:new int[]{0,360,720,1080,1439}){
                Vars.universe.setSeconds(initial);
                check(apply(minute),"Time change rejected");
                check(angleDifference(planet.getRotation(),minute*0.25f)<0.04f,"Rotation does not match selected time: "+minute);
                check((int)settings.getMethod("currentMinutes").invoke(null)==minute,"Current time label does not match selection");
                check(planet.rotateTime==period,"Rotation speed changed");
                check(Vars.universe.secondsf()>=0f,"Negative universe time");
                check(Math.abs(Vars.universe.secondsf()-initial)<=period+0.01f,"Unrelated whole days skipped");
                check(Vars.universe.turn()==turn,"Changing the clock advanced campaign production turns");
                check(angleDifference(depths.getRotation(),planet.getRotation())<0.001f,"Cryon ocean layer lost synchronization");
            }
        }
        Settings persisted=new Settings();persisted.setDataDirectory(Core.settings.getDataDirectory());persisted.load();
        check(persisted.getInt("utimei")==Vars.universe.seconds(),"Applied clock not persisted");
        float savedRotation=planet.getRotation();Vars.universe=new Universe();
        check(angleDifference(planet.getRotation(),savedRotation)<=360f/period+0.02f,"Clock not restored on reload");
        check(settings.getMethod("format",int.class).invoke(null,0).equals("00:00"),"Midnight format");
        check(settings.getMethod("format",int.class).invoke(null,1439).equals("23:59"),"End of day format");
        int oldSeconds=Core.settings.getInt("utimei");
        Vars.net=new Net(null){@Override public boolean client(){return true;}};
        check(!apply(720) && Core.settings.getInt("utimei")==oldSeconds,"Client changed the host-controlled clock");
        System.out.println("STAR_MAP_TIME_PASS: rotation phases, unchanged speed, synced ocean layer, persisted clock, unchanged campaign turns and client guard");
    }
}
