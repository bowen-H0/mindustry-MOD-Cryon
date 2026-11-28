package cryon.Content;

import arc.Events;
import arc.graphics.Color;
import mindustry.Vars;
import mindustry.game.EventType.SaveLoadEvent;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.type.Planet;
import arc.util.Time;
import mindustry.content.Weathers;
import mindustry.game.Rules;
import mindustry.game.Team;
import mindustry.gen.Sounds;
import mindustry.type.Weather;
import mindustry.type.weather.ParticleWeather;
import mindustry.world.meta.Attribute;
import mindustry.world.meta.Env;
import cryon.Type.SandstormWeather;
import cryon.Type.MalisMetalFloor;
import mindustry.content.Blocks;

public class AravisEnvironment {
    public static ParticleWeather sandstorm;
    public static Attribute groundwater;

    public static void load(){
        groundwater=Attribute.exists("cryon-aravis-groundwater")?Attribute.get("cryon-aravis-groundwater"):Attribute.add("cryon-aravis-groundwater");
        new MalisMetalFloor(Blocks.metalTiles6.asFloor());
        new MalisMetalFloor(Blocks.metalTiles12.asFloor());
        new MalisMetalFloor(Blocks.metalTiles4.asFloor());
        sandstorm = new SandstormWeather("aravis-sandstorm"){{
            color = Color.valueOf("d5b486");
            noiseColor = Color.valueOf("b79365");
            particleRegion = "particle";
            drawNoise = true;
            useWindVector = true;
            sizeMin = 40f;
            sizeMax = 100f;
            minAlpha = 0f;
            maxAlpha = 0.18f;
            // Native density is area per particle: larger values mean fewer particles.
            density = 7200f;
            baseSpeed = 5.4f;
            opacityMultiplier = 0.28f;
            force = 0.08f;
            attrs.set(Attribute.light, -0.12f);
            attrs.set(Attribute.water, -0.1f);
            sound = Sounds.wind;
            soundVol = 0.6f;
            duration = 90f * Time.toSeconds;
        }};
    }

    public static void init(){
        Events.on(WorldLoadEvent.class, event -> refreshLoadedWorld());
        Events.on(SaveLoadEvent.class, event -> refreshLoadedWorld());
    }

    private static boolean isAravis(Rules rules){
        Planet planet = rules.sector == null ? rules.planet : rules.sector.planet;
        return planet != null && planet.name.equals("cryon-aravis");
    }

    public static void applyWeather(Rules rules){
        if(sandstorm == null) return;
        Weather.WeatherEntry entry = rules.weather.find(weather -> weather.weather == sandstorm);
        // Replace the old intermittent schedule and remove duplicate/vanilla storms.
        rules.weather.removeAll(weather -> weather.weather == Weathers.sandstorm
                || weather.weather == sandstorm);
        if(entry == null) entry = new Weather.WeatherEntry(sandstorm);
        entry.always = true;
        entry.intensity = 1f;
        entry.cooldown = 0f;
        rules.weather.add(entry);
    }

    /** Enemy buildings must obey their normal ammo, liquid and power consumers. */
    public static void applyResourceRules(Rules rules){
        for(Team team : Team.all){
            if(team != rules.defaultTeam && team != Team.derelict){
                rules.teams.get(team).cheat = false;
            }
        }
    }

    public static void refreshLoadedWorld(){
        if(Vars.state == null || !isAravis(Vars.state.rules)
                || (Vars.net != null && Vars.net.client())) return;
        applyWeather(Vars.state.rules);
        // Aravis supports combustion; migrate older sectors with only the terrestrial bit.
        Vars.state.rules.env |= Env.oxygen;
        applyResourceRules(Vars.state.rules);
        var core = Vars.state.rules.defaultTeam.core();
        if(core != null) AravisLiquidResources.ensure(Vars.world.tiles, core.tile);
        // Older saves may also contain an already active vanilla sandstorm.
        Weathers.sandstorm.remove();
    }
}
