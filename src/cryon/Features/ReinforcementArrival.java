package cryon.Features;

import arc.Events;
import arc.util.Timer;
import mindustry.content.Fx;
import mindustry.core.GameState;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.gen.*;
import cryon.Content.PlanetEnvironmentStatuses;

import static mindustry.Vars.*;

/** Native unit-spawn effect needs the actual Unit, including on clients awaiting its snapshot. */
public final class ReinforcementArrival{
    private static final String packet = "cryon-reinforcement-arrival";
    private static boolean installed;
    private ReinforcementArrival(){}
    public static void install(){
        if(installed) return;
        installed = true;
        Events.on(ClientLoadEvent.class, event -> {
            if(headless) return;
            netClient.addPacketHandler(packet, value -> {
                try{ receive(Integer.parseInt(value), 0, state); }
                catch(NumberFormatException ignored){}
            });
        });
    }
    private static void receive(int id, int attempts, GameState game){
        if(state != game || !state.isGame()) return;
        Unit unit = Groups.unit.getByID(id);
        if(unit == null){
            if(attempts < 40) Timer.schedule(() -> receive(id, attempts + 1, game), 0.05f);
        }else if(!unit.dead){
            show(unit);
        }
    }
    private static void show(Unit unit){
        if(!headless) Fx.unitSpawn.at(unit.x, unit.y, unit.rotation, unit.team.color, unit);
    }
    public static void protectCold(Unit unit){
        if(!unit.type.immunities.contains(PlanetEnvironmentStatuses.coldStress)){
            unit.apply(PlanetEnvironmentStatuses.coldResistance, Float.MAX_VALUE);
            unit.unapply(PlanetEnvironmentStatuses.coldStress);
        }
    }
    public static void broadcast(Unit unit){
        if(net.client()) return;
        protectCold(unit);
        show(unit);
        if(net.server()) Call.clientPacketReliable(packet, Integer.toString(unit.id));
    }
}
