package cryon.Type;

import cryon.Features.MapAlliances;
import mindustry.Vars;
import mindustry.ai.types.MissileAI;
import mindustry.entities.Units;

/** Keeps native shooter-guided flight and building impacts, adding contact fusing against units. */
public class DualTargetMissileAI extends MissileAI{
    @Override public void updateMovement(){
        MapAlliances.Scope scope = MapAlliances.enter(unit);
        try{
            super.updateMovement();
            if(Vars.net.client() || unit.dead) return;
            float half = unit.hitSize * 0.5f;
            Units.nearbyEnemies(unit.team, unit.x - half, unit.y - half, unit.hitSize, unit.hitSize, enemy -> {
                if(!unit.dead && enemy != unit && enemy.isValid() && !enemy.dead && enemy.targetable(unit.team)
                    && !MapAlliances.allied(unit.team, enemy.team)
                    && enemy.checkTarget(unit.type.targetAir, unit.type.targetGround)
                    && unit.within(enemy, half + enemy.hitSize * 0.5f)){
                    unit.hasTarget = true;
                    unit.kill();
                }
            });
        }finally{ MapAlliances.exit(scope); }
    }
}
