package cryon.Type;

import mindustry.Vars;
import mindustry.entities.units.AIController;
import mindustry.gen.*;
import mindustry.world.blocks.payloads.Payload;
import cryon.Type.PayloadCargoPlatform.PayloadCargoBuild;

/** Server-authoritative pickup/drop using the engine's synchronized payload calls. */
public class PayloadCargoAI extends AIController {
    private PayloadCargoBuild target;

    public PayloadCargoBuild findDestination(PayloadCargoBuild home, Payload cargo){
        if(home.destination != -1) return home.linked();
        PayloadCargoBuild best = null;
        float distance = Float.MAX_VALUE;
        for(Building building : home.team.data().buildings){
            if(!(building instanceof PayloadCargoBuild)) continue;
            PayloadCargoBuild bay = (PayloadCargoBuild)building;
            if(bay.isLoader() || !bay.isValid() || !bay.acceptPayload(bay, cargo)) continue;
            float dst = unit.dst2(bay);
            if(dst < distance){ best = bay; distance = dst; }
        }
        return best;
    }

    @Override public void updateMovement(){
        if(Vars.net.client() || !(unit instanceof Payloadc) || !(unit instanceof BuildingTetherc)) return;
        Building building = ((BuildingTetherc)unit).building();
        if(!(building instanceof PayloadCargoBuild) || !building.isValid() || building.team != unit.team) return;
        PayloadCargoBuild home = (PayloadCargoBuild)building;
        Payloadc carrier = (Payloadc)unit;
        if(carrier.payloads().isEmpty()){
            moveTo(home, 0f, 20f);
            Payload cargo = home.getPayload();
            if(!home.enabled || cargo == null || !home.hasArrived() || !carrier.canPickupPayload(cargo)) return;
            if(target == null || !target.isValid() || !target.acceptPayload(target, cargo)
                || (home.destination != -1 && target != home.linked()) || retarget())
                target = findDestination(home, cargo);
            if(target != null && target.acceptPayload(target, cargo) && unit.within(home, 6f)){
                Call.pickedBuildPayload(unit, home, false);
            }
        }else{
            Payload cargo = carrier.payloads().peek();
            if(target == null || !target.isValid() || target.team != unit.team || !target.acceptPayload(target, cargo)
                || (home.destination != -1 && target != home.linked())){
                target = findDestination(home, cargo);
            }
            if(target == null){
                // Keep the actual cargo aboard when a destination is removed or full.
                moveTo(home, 12f, 20f);
                return;
            }
            moveTo(target, 0f, 20f);
            if(unit.within(target, 6f) && target.acceptPayload(target, cargo))
                Call.payloadDropped(unit, target.x, target.y);
        }
    }
}
