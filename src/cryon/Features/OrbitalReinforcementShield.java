package cryon.Features;

import arc.Events;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import cryon.Script.OrbitalReinforcementStoryScript;
import mindustry.Vars;
import mindustry.game.EventType.Trigger;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.graphics.Layer;

/** Indestructible objective-powered fields; removal is tied to the mission, never a heat budget. */
public final class OrbitalReinforcementShield{
    public static final float radius=240f;
    private static boolean installed;
    private OrbitalReinforcementShield(){}
    public static boolean supported(mindustry.world.Block block){return block.name.equals("cryon-themis");}
    public static boolean active(){
        if(Vars.state==null || !Vars.state.isGame() || Vars.state.isEditor()) return false;
        var story=OrbitalReinforcementStoryScript.current();
        return story!=null && story.locked();
    }
    public static boolean protects(Teamc target){
        return target instanceof Building building && supported(building.block) && active()
            && building.team!=Team.derelict && !MapAlliances.allied(building.team,Vars.state.rules.defaultTeam);
    }
    public static float fieldHit(Bullet bullet,float ex,float ey){
        if(!active()) return -1f;
        float best=2f;
        for(Building building:Groups.build){
            if(!building.isValid() || !protects(building) || MapAlliances.allied(building.team,bullet.team)) continue;
            float ox=bullet.x-building.x,oy=bullet.y-building.y;
            float vx=ex-bullet.x,vy=ey-bullet.y;
            float c=ox*ox+oy*oy-radius*radius;
            if(c<=0f){best=0f;continue;}
            float a=vx*vx+vy*vy,b=ox*vx+oy*vy,disc=b*b-a*c;
            if(a<.00001f || disc<0f) continue;
            float t=(-b-Mathf.sqrt(disc))/a;
            if(t>=0f && t<=1f) best=Math.min(best,t);
        }
        return best<=1f?best:-1f;
    }
    public static void install(){
        if(installed) return;installed=true;
        if(Vars.headless) return;
        Events.run(Trigger.draw,()->{
            if(!active()) return;
            Draw.draw(Layer.shields+.1f,()->{
                for(Building building:Groups.build){
                    if(!building.isValid() || !protects(building)) continue;
                    Draw.color(building.team.color,.07f);Fill.circle(building.x,building.y,radius);
                    Draw.color(building.team.color,Color.white,.2f);
                    Lines.stroke(2.4f);Lines.circle(building.x,building.y,radius);
                }
                Draw.reset();
            });
        });
    }
}
