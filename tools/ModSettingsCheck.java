import arc.*;
import arc.audio.Music;
import arc.files.Fi;
import arc.scene.ui.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.gen.Musics;
import mindustry.type.Planet;
import java.lang.reflect.*;

/** Isolated desktop UI/audio regression for default-off music and native settings categories. */
public class ModSettingsCheck{
    static Class<?> musicType;
    static Music nativeMenu, nativeLaunch;
    static Planet planet;
    static Fi data;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static Object field(String name)throws Exception{
        Field f=musicType.getDeclaredField(name);f.setAccessible(true);return f.get(null);
    }
    static void guarded(Runnable action){try{action.run();}catch(Throwable t){Log.err(t);System.exit(1);}}
    static Button toggle(){
        String title=Core.bundle.get("setting.cryon-mod-music.name");
        return Vars.ui.settings.sound.find(e->e instanceof Button && ((Button)e).find(
                child->child instanceof Label && ((Label)child).getText().toString().equals(title))!=null);
    }
    static void checkPanels(){
        check(Vars.ui.settings.graphics.find("cryon-menu-theme-cryon")!=null,"Theme missing from Graphics");
        check(Vars.ui.settings.game.find("cryon-star-time-slider")!=null,"Time missing from Game");
        check(Vars.ui.settings.game.find("cryon-intrusion-preview")!=null,"Preview missing from Game");
        check(toggle()!=null,"Music toggle missing from Audio");
        check(Core.settings.getString("cryon-menu-theme-id","").equals("remainingLife"),"Existing theme selection changed");
    }
    public static void main(String[] args){
        data=new Fi(System.getProperty("mindustry.data.dir"));
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->{
            Core.settings.put("musicvol",30);
            Core.settings.put("cryon-menu-theme-id","remainingLife");
            Core.settings.remove("cryon-mod-music");
            nativeMenu=Musics.menu;
            Timer.schedule(()->guarded(()->{
                try{
                    musicType=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Features.CampaignMusic");
                    check(!Core.settings.getBool("cryon-mod-music",false),"Music not disabled by default");
                    check(field("tracks")==null && Musics.menu==nativeMenu,"Default-off startup replaced native music or loaded tracks");
                    planet=Vars.content.planet("cryon-cryon");nativeLaunch=planet.launchMusic;
                    checkPanels();
                    Vars.ui.settings.graphics.rebuild();Vars.ui.settings.game.rebuild();Vars.ui.settings.sound.rebuild();
                    checkPanels();
                    Field categories=Vars.ui.settings.getClass().getDeclaredField("categories");categories.setAccessible(true);
                    for(Object category:(arc.struct.Seq<?>)categories.get(Vars.ui.settings)){
                        Field name=category.getClass().getDeclaredField("name");name.setAccessible(true);
                        String title=(String)name.get(category);
                        check(!title.equals(Core.bundle.get("cryon.menu-theme.title")) && !title.equals(Core.bundle.get("cryon.star-time.title"))
                            && !title.equals(Core.bundle.get("cryon.intrusion.settings")),"Mod category still on root menu");
                    }
                    toggle().fireClick();
                    check(Core.settings.getBool("cryon-mod-music"),"Native checkbox did not enable music");
                    check(field("tracks")!=null && Musics.menu==field("menu") && planet.launchMusic==field("menu"),"Enable did not install mod menu/launch music");
                    Timer.schedule(()->guarded(()->{
                        try{
                            Music[] tracks=(Music[])field("tracks");
                            check(tracks[0].isPlaying() || tracks[1].isPlaying(),"Enabled music is not playing");
                            Settings persisted=new Settings();persisted.setDataDirectory(data);persisted.load();
                            check(persisted.getBool("cryon-mod-music",false),"Music enable not persisted");
                            var sound=Vars.control.sound;
                            var ambient=sound.ambientMusic;var dark=sound.darkMusic;var boss=sound.bossMusic;
                            Vars.state.rules.planet=planet;Vars.state.set(mindustry.core.GameState.State.playing);
                            Method campaign=musicType.getDeclaredMethod("updateCampaign");campaign.setAccessible(true);campaign.invoke(null);
                            check(sound.ambientMusic.contains(tracks[0]) && sound.darkMusic.contains(tracks[1]),"Campaign playlist not enabled");
                            toggle().fireClick();
                            check(!Core.settings.getBool("cryon-mod-music",true),"Checkbox did not disable music");
                            check(Musics.menu==nativeMenu && planet.launchMusic==nativeLaunch,"Native menu/launch music not restored");
                            check(sound.ambientMusic==ambient && sound.darkMusic==dark && sound.bossMusic==boss,"Native campaign playlists not restored");
                            check(!tracks[0].isPlaying() && !tracks[1].isPlaying(),"Mod tracks still playing after disable");
                            Vars.state.set(mindustry.core.GameState.State.menu);
                            Vars.ui.settings.sound.rebuild();check(!toggle().isChecked(),"Disabled preference lost after rebuild");
                            Log.info("MOD_SETTINGS_PASS: native categories, resize/rebuild, preserved theme, default-off unloaded music, real checkbox, playback, persistence and native restoration");
                            Core.app.exit();
                        }catch(Exception e){throw new RuntimeException(e);}
                    }),1.5f);
                }catch(Exception e){throw new RuntimeException(e);}
            }),4f);
        });
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
