package cryon.Features;

import arc.Core;
import arc.Events;
import arc.struct.ObjectMap;
import mindustry.Vars;
import mindustry.game.EventType.*;
import mindustry.game.Team;
import mindustry.type.Liquid;
import mindustry.type.Sector;

/** Campaign-wide arrivals, stored beside native sector information in settings. */
public final class CampaignLiquidNetwork{
    private static final String settingsKey = "cryon-campaign-liquid-network-v1";
    public static final float capacity = 1000000f;
    private static Data data;
    private static boolean installed, dirty;
    public static class Data{
        public ObjectMap<String, Float> pending = new ObjectMap<>();
    }
    public static void install(){
        if(installed) return;
        installed = true;
        Events.on(SaveWriteEvent.class, event -> flush());
        Events.on(ResetEvent.class, event -> flush());
        Events.on(DisposeEvent.class, event -> flush());
        Events.on(WorldLoadBeginEvent.class, event -> { flush(); data = null; });
    }
    private static Data data(){
        if(data == null) data = Core.settings.getJson(settingsKey, Data.class, Data::new);
        return data;
    }
    private static String key(Sector sector, Team team, Liquid liquid){
        return sector.planet.name + "/" + sector.id + "/" + team.id + "/" + liquid.name;
    }
    public static float available(Sector sector, Team team, Liquid liquid){
        if(sector == null || liquid == null) return 0f;
        float amount = data().pending.get(key(sector, team, liquid), 0f);
        return Float.isFinite(amount) ? Math.max(0f, Math.min(capacity, amount)) : 0f;
    }
    /** Returns the amount accepted. The sender retains any remainder. */
    public static float send(Sector sector, Team team, Liquid liquid, float amount){
        if(Vars.net.client() || sector == null || !sector.hasBase() || !Float.isFinite(amount) || amount <= 0f) return 0f;
        float held = available(sector, team, liquid);
        float accepted = Math.min(amount, capacity - held);
        if(accepted > 0f){ data().pending.put(key(sector, team, liquid), held + accepted); dirty = true; }
        return accepted;
    }
    public static float receive(Sector sector, Team team, Liquid liquid, float amount){
        if(Vars.net.client() || sector == null || !Float.isFinite(amount) || amount <= 0f) return 0f;
        float held = available(sector, team, liquid), taken = Math.min(held, amount);
        if(taken > 0f){
            if(held <= taken) data().pending.remove(key(sector, team, liquid));
            else data().pending.put(key(sector, team, liquid), held - taken);
            dirty = true;
        }
        return taken;
    }
    public static void flush(){
        if(!dirty || data == null || Vars.net.client()) return;
        Core.settings.putJson(settingsKey, data);
        Core.settings.manualSave();
        dirty = false;
    }
}
