package cryon.Content;

import arc.Events;
import arc.graphics.Color;
import cryon.Features.NormaTeam;
import mindustry.Vars;
import mindustry.game.EventType.*;
import mindustry.game.Rules;
import mindustry.game.Team;
import mindustry.gen.Groups;
import mindustry.io.JsonIO;
import mindustry.type.Weather;
import mindustry.type.weather.ParticleWeather;
import mindustry.type.Planet;
import mindustry.world.Block;

/** Editor flora and its shared star-map vegetation palette; does not populate or alter maps. */
public final class ArcadiaEnvironment{
    public static final String vegetation="438d7a";
    private static final String previousEnemy="cryon-arcadia-previous-wave-team";
    public static ParticleWeather overcast;
    private static boolean installed;

    public static void load(){
        overcast=new ParticleWeather("arcadia-overcast");
        overcast.hidden=true;
        overcast.drawParticles=false;
        overcast.drawNoise=true;
        overcast.noiseColor=Color.valueOf("344751");
        overcast.noiseScale=1250f;
        overcast.noiseLayers=3;
        overcast.noiseLayerAlphaM=.65f;
        overcast.noiseLayerSclM=.74f;
        overcast.opacityMultiplier=.38f;
        overcast.baseSpeed=.04f;
        overcast.useWindVector=true;
        overcast.force=0f;
    }

    public static void install(){
        if(installed)return;
        installed=true;
        Events.on(WorldLoadEvent.class,event->refresh());
        Events.on(SaveLoadEvent.class,event->refresh());
    }

    public static void applyRules(Rules rules){
        Team old=rules.waveTeam;
        if(old!=NormaTeam.team&&old!=rules.defaultTeam){
            rules.tags.put(previousEnemy,Integer.toString(old.id));
            JsonIO.copy(rules.teams.get(old),rules.teams.get(NormaTeam.team));
            for(var spawn:rules.spawns)if(spawn.team==old)spawn.team=NormaTeam.team;
        }
        rules.waveTeam=NormaTeam.team;
        rules.lighting=true;
        rules.ambientLight=Color.valueOf("1c2d3bd1");
        if(overcast!=null){
            Weather.WeatherEntry entry=rules.weather.find(e->e.weather==overcast);
            if(entry==null){entry=new Weather.WeatherEntry(overcast);rules.weather.add(entry);}
            entry.always=true;entry.intensity=1f;entry.cooldown=0f;
        }
    }

    public static void refresh(){
        if(Vars.state==null||(Vars.net!=null&&Vars.net.client()))return;
        Rules rules=Vars.state.rules;
        Planet planet=rules.sector==null?rules.planet:rules.sector.planet;
        if(planet==null||!planet.name.equals("cryon-arcadia"))return;
        applyRules(rules);
        int id=arc.util.Strings.parseInt(rules.tags.get(previousEnemy,""),-1);
        if(id>=0&&id<Team.all.length){
            Team old=Team.get(id);
            if(old!=NormaTeam.team&&old!=rules.defaultTeam){
                for(var tile:Vars.world.tiles)if(tile.isCenter()&&tile.build!=null&&tile.team()==old)tile.build.changeTeam(NormaTeam.team);
                for(var unit:Groups.unit.copy())if(unit.team==old)unit.team(NormaTeam.team);
                for(var spawn:rules.spawns)if(spawn.team==old)spawn.team=NormaTeam.team;
                Vars.state.teams.updateTeamStats();
            }
            rules.tags.remove(previousEnemy);
        }
    }
    public static final String[] names={
        "verdant-carpet","blue-moss","waxleaf-mat","violet-rootbed","river-felt",
        "fan-frond","cup-flower","ribbon-shrub","folded-crown","wax-branch","mirror-rosette",
        "foliage-wall","blue-moss-wall","root-wall"
    };
    public static void configure(){
        Planet planet=Vars.content.planet("cryon-arcadia");
        if(planet==null)return;
        for(String name:names){
            Block block=Vars.content.block("cryon-arcadia-"+name);
            if(block==null)continue;
            block.shownPlanets.add(planet);
            block.databaseTabs.add(planet);
            block.allDatabaseTabs=false;
        }
        wall("verdant-carpet","foliage-wall");
        wall("waxleaf-mat","foliage-wall");
        wall("blue-moss","blue-moss-wall");
        wall("river-felt","blue-moss-wall");
        wall("violet-rootbed","root-wall");
        decorate("verdant-carpet","fan-frond");
        decorate("blue-moss","cup-flower");
        decorate("waxleaf-mat","mirror-rosette");
        decorate("violet-rootbed","ribbon-shrub");
        decorate("river-felt","ribbon-shrub");
    }
    private static void wall(String floor,String wall){
        Block ground=Vars.content.block("cryon-arcadia-"+floor),obstacle=Vars.content.block("cryon-arcadia-"+wall);
        if(ground!=null&&obstacle!=null)ground.asFloor().wall=obstacle;
    }
    private static void decorate(String floor,String plant){
        Block ground=Vars.content.block("cryon-arcadia-"+floor),decoration=Vars.content.block("cryon-arcadia-"+plant);
        if(ground!=null&&decoration!=null)ground.asFloor().decoration=decoration;
    }
}
