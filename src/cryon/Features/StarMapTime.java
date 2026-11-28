package cryon.Features;

import arc.Core;
import arc.Events;
import arc.math.Mathf;
import arc.scene.ui.Slider;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.type.Planet;

/** Adjust the native universe clock using Cryon's rotation as a 24-hour dial. */
public final class StarMapTime{
    private static boolean installed;

    private StarMapTime(){}

    public static int currentMinutes(){
        Planet planet = Vars.content.planet("cryon-cryon");
        if(planet == null || Vars.universe == null) return 0;
        return Math.floorMod(Math.round(Mathf.mod(planet.getRotation(), 360f) * 4f), 1440);
    }

    public static String format(int minutes){
        minutes = Math.floorMod(minutes, 1440);
        int hours = minutes / 60, remainder = minutes % 60;
        return (hours < 10 ? "0" : "") + hours + ":" + (remainder < 10 ? "0" : "") + remainder;
    }

    public static boolean applyMinutes(int minutes){
        Planet planet = Vars.content.planet("cryon-cryon");
        if(planet == null || Vars.universe == null || Vars.net.client() || planet.tidalLock
                || !Float.isFinite(planet.rotateTime) || planet.rotateTime <= 0f) return false;
        // Retain elapsed full days and the existing rotation period; only change the current phase.
        double current = Vars.universe.secondsf();
        double phase = Mathf.mod(planet.getRotation(), 360f) / 360.0;
        double target = current + (Math.floorMod(minutes, 1440) / 1440.0 - phase) * planet.rotateTime;
        if(target < 0d) target += Math.ceil(-target / planet.rotateTime) * planet.rotateTime;
        Vars.universe.setSeconds((float)target);
        Vars.universe.updateGlobal();
        Core.settings.forceSave();
        return true;
    }

    public static void install(){
        if(installed || Vars.headless) return;
        installed = true;
        Events.on(ClientLoadEvent.class, event -> Vars.ui.settings.game.pref(new SettingsSection(
                "cryon.star-time.title", table -> {
            table.add("@cryon.star-time.description").width(440f).wrap().pad(12f).row();
            table.label(() -> Core.bundle.format("cryon.star-time.current", format(currentMinutes())))
                    .pad(8f).row();
            Slider time = new Slider(0f, 1439f, 1f, false);
            time.name = "cryon-star-time-slider";
            time.setValue(currentMinutes());
            table.add(time).width(420f).pad(8f).row();
            table.label(() -> Core.bundle.format("cryon.star-time.selected", format((int)time.getValue())))
                    .pad(8f).row();
            table.button("@cryon.star-time.apply", () -> applyMinutes((int)time.getValue()))
                    .disabled(button -> Vars.net.client()).width(420f).height(54f).pad(6f)
                    .get().name = "cryon-star-time-apply";
            table.row();
            table.button("@cryon.star-time.read-current", () -> time.setValue(currentMinutes()))
                    .width(420f).height(54f).pad(6f).get().name = "cryon-star-time-read";
            table.row();
        })));
    }
}
