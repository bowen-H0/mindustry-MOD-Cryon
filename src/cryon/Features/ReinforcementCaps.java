package cryon.Features;

import arc.Core;
import arc.Events;
import arc.struct.IntMap;
import mindustry.core.GameState;
import mindustry.game.EventType.ResetEvent;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.Unit;
import mindustry.type.UnitType;

import static mindustry.Vars.*;

/** Admission-only cap exemption. Native production limits and unit/core flags remain intact. */
public final class ReinforcementCaps{
    private static final String tag = "cryon-reinforcement-cap-admissions";
    private static final IntMap<Boolean> restore = new IntMap<>();
    private static GameState prepared;
    private static String preparedLedger;
    private static boolean installed, restorePosted;
    private static int epoch;
    private ReinforcementCaps(){}

    public static void install(){
        if(installed) return;
        installed = true;
        Events.on(ResetEvent.class, event -> {
            restoreCaps(); epoch++; prepared = null; preparedLedger = null;
        });
    }

    private static void restoreCaps(){
        for(var entry : restore) Team.get(entry.key).ignoreUnitCap = entry.value;
        restore.clear(); restorePosted = false;
    }

    /** World reads are synchronous: restore after saved entities have all called native add(). */
    public static void protectRestore(Team team){
        if(!restore.containsKey(team.id)) restore.put(team.id, team.ignoreUnitCap);
        team.ignoreUnitCap = true;
        if(!restorePosted){
            restorePosted = true;
            int token = epoch;
            Core.app.post(() -> { if(epoch == token) restoreCaps(); });
        }
    }

    public static void prepareRestore(){
        if(state == null || state.rules == null) return;
        String ledger = state.rules.tags.get(tag, "");
        if(prepared == state && ledger.equals(preparedLedger)) return;
        prepared = state; preparedLedger = ledger;
        if(ledger.isEmpty()) return;
        for(String part : ledger.split(",")){
            int id = arc.util.Strings.parseInt(part, -1);
            if(id > 0 && id < Team.all.length) protectRestore(Team.get(id));
        }
    }

    private static void remember(Team team){
        String ledger = state.rules.tags.get(tag, "");
        if(("," + ledger + ",").contains("," + team.id + ",")) return;
        ledger = ledger.isEmpty() ? Integer.toString(team.id) : ledger + "," + team.id;
        state.rules.tags.put(tag, ledger);
        // This is a live spawn, not a world read. Do not suspend factory caps for the frame.
        prepared = state; preparedLedger = ledger;
        if(net.server()) Call.setRules(state.rules);
    }

    public static Unit spawn(UnitType type, Team team, float x, float y, boolean bypass){
        if(!bypass) return type.spawn(team, x, y);
        remember(team);
        boolean original = team.ignoreUnitCap;
        team.ignoreUnitCap = true;
        try{ return type.spawn(team, x, y); }
        finally{ team.ignoreUnitCap = original; }
    }
}
