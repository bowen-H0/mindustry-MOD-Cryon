package cryon.Features;

import cryon.Script.CSCBCSScript;
import arc.Events;
import arc.struct.ObjectMap;
import arc.util.Time;
import arc.util.Strings;
import mindustry.Vars;
import mindustry.game.EventType.*;
import mindustry.gen.Building;
import mindustry.type.ItemSeq;
import mindustry.type.Sector;
import mindustry.world.Block;
import mindustry.world.blocks.campaign.LandingPad;

/** Stops real native import/arrival code, preserving cargo, selections and manual enabled state. */
public final class OrbitalBlockade{
    private static final String heldFlag = "cryon-cscbcs-held", heldPrefix = "cryon-cscbcs-held-";
    private static final ObjectMap<Sector, Sector> routes = new ObjectMap<>();
    private static Sector realTarget, routedTarget;
    private static boolean installed;
    private static float scanAt;
    private OrbitalBlockade(){}
    public static void install(){
        if(installed) return;
        installed = true;
        Events.run(Trigger.beforeGameUpdate, OrbitalBlockade::refreshRoutes);
        Events.on(ResetEvent.class, event -> restoreRoutes());
        Events.on(WorldLoadEvent.class, event -> { restoreRoutes(); refreshRoutes(); });
    }

    private static void restoreRoutes(){
        for(var route : routes) if(route.key.info.destination == routedTarget) route.key.info.destination = route.value;
        routes.clear(); realTarget = routedTarget = null;
    }

    /** Preserve native Sector reference serialization: anonymous subclasses serialize as Sector. */
    private static Sector receiver(Sector original){
        Sector proxy = new Sector(original.planet, original.tile){
            @Override public boolean hasBase(){ return !active() && original.hasBase(); }
            @Override public boolean isBeingPlayed(){ return original.isBeingPlayed(); }
            @Override public String name(){ return original.name(); }
            @Override public boolean isCaptured(){ return original.isCaptured(); }
            @Override public void saveInfo(){ original.saveInfo(); }
            @Override public void addItems(ItemSeq items){
                if(!active()){ original.addItems(items); return; }
                items.each((item, amount) -> {
                    if(amount <= 0) return;
                    String key = heldPrefix + item.name;
                    int prior = Strings.parseInt(Vars.state.rules.tags.get(key, "0"), 0);
                    Vars.state.rules.tags.put(key, Long.toString(Math.min(Integer.MAX_VALUE, (long)prior + amount)));
                });
                Vars.state.rules.tags.put(heldFlag, "true");
            }
        };
        proxy.info = original.info; proxy.save = original.save; proxy.preset = original.preset;
        return proxy;
    }

    private static void refreshRoutes(){
        if(Vars.net.client() || Vars.state == null || !Vars.state.isGame()) return;
        if(!active()){
            restoreRoutes();
            flushHeld();
            return;
        }
        Sector target = Vars.state.rules.sector;
        if(target == null) return;
        if(realTarget != target){
            restoreRoutes(); realTarget = target; routedTarget = receiver(target); scanAt = Float.NEGATIVE_INFINITY;
        }
        if(Time.time < scanAt) return;
        scanAt = Time.time + 60f;
        // Universe's legacy export simulation reads this exact destination reference.
        // The reference keeps the same planet/id and saves as an ordinary Sector.
        for(Sector source : target.planet.sectors){
            if(source != target && source.info.destination == target){
                routes.put(source, target); source.info.destination = routedTarget;
            }
        }
    }

    private static void flushHeld(){
        if(!Vars.state.isCampaign() || !Vars.state.rules.tags.getBool(heldFlag)) return;
        var core = Vars.state.rules.defaultTeam.core();
        if(core == null) return;
        boolean pending = false;
        ItemSeq delivery = new ItemSeq();
        for(var item : Vars.content.items()){
            String key = heldPrefix + item.name;
            int amount = Strings.parseInt(Vars.state.rules.tags.get(key, "0"), 0);
            if(amount <= 0) continue;
            int moved = Math.min(amount, Math.max(0, core.storageCapacity - core.items.get(item)));
            if(moved > 0) delivery.add(item, moved);
            int remaining = amount - moved;
            if(remaining == 0) Vars.state.rules.tags.remove(key);
            else{ Vars.state.rules.tags.put(key, Integer.toString(remaining)); pending = true; }
        }
        Vars.state.rules.sector.addItems(delivery);
        if(!pending) Vars.state.rules.tags.remove(heldFlag);
    }
    public static boolean supported(Block block){
        if(block instanceof LandingPad) return true;
        for(Class<?> type = block.getClass(); type != null; type = type.getSuperclass()){
            String name = type.getName();
            if(name.equals("ul.world.blocks.payloads.UnitLaunchPad")
                    || name.equals("ul.world.blocks.payloads.UnitReceivePad")) return true;
        }
        return false;
    }
    public static boolean active(){
        if(Vars.state == null || !Vars.state.isCampaign() || Vars.state.isEditor()) return false;
        CSCBCSScript script = CSCBCSScript.current();
        var story = cryon.Script.OrbitalReinforcementStoryScript.current();
        return script != null && script.blockadeActive() || story != null && story.locked();
    }
    public static boolean allowUpdate(Building build){ return !supported(build.block) || !active(); }
}
