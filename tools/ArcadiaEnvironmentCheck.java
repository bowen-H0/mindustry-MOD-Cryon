import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.weather.ParticleWeather;
import mindustry.world.Tile;

public class ArcadiaEnvironmentCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-arcadia-environment-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();Core.settings.setJson(mindustry.io.JsonIO.json);
        var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Content errors");var loader=mod.main.getClass().getClassLoader();
        var env=loader.loadClass("cryon.Content.ArcadiaEnvironment");env.getMethod("install").invoke(null);
        Team norma=(Team)loader.loadClass("cryon.Features.NormaTeam").getField("team").get(null);
        var planet=Vars.content.planet("cryon-arcadia");var fog=(ParticleWeather)Vars.content.weather("cryon-arcadia-overcast");
        Rules fresh=new Rules();fresh.teams.get(Team.crux).rtsAi=true;fresh.spawns.add(new SpawnGroup(UnitTypes.dagger));fresh.spawns.peek().team=Team.crux;
        planet.ruleSetter.get(fresh);planet.ruleSetter.get(fresh);
        check(fresh.waveTeam==norma&&fresh.defaultTeam==Team.sharded&&fresh.teams.get(norma).rtsAi,"Faction rules failed");
        check(fresh.spawns.peek().team==norma,"Explicit wave group kept old team");
        check(fresh.lighting&&fresh.ambientLight.a>.8f&&fresh.ambientLight.r<.15f&&!planet.updateLighting,"Gloomy lighting missing");
        check(fresh.weather.count(e->e.weather==fog)==1&&fresh.weather.find(e->e.weather==fog).always,"Persistent overcast duplicates/missing");
        check(!fog.drawParticles&&fog.drawNoise&&fog.noiseLayers==3&&fog.force==0&&fog.status==StatusEffects.none,"Fog affects combat");
        check(planet.atmosphereColor.r<.2f&&planet.atmosphereColor.g<.3f&&planet.atmosphereRadOut>=.24f,"Atmosphere not subdued");
        Vars.logic=new Logic();Vars.logic.reset();
        Vars.world.loadGenerator(80,60,tiles->{for(int x=0;x<80;x++)for(int y=0;y<60;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));});
        Vars.state.rules=fresh;fresh.planet=planet;fresh.unitCap=100;Vars.state.set(mindustry.core.GameState.State.playing);
        Vars.world.tile(40,30).setBlock(Blocks.copperWall,Team.crux);Vars.world.tile(42,30).setBlock(Blocks.copperWall,Team.sharded);Vars.world.tile(44,30).setBlock(Blocks.copperWall,Team.green);
        Unit enemy=UnitTypes.dagger.spawn(Team.crux,300,300),friend=UnitTypes.dagger.spawn(Team.sharded,320,300),ally=UnitTypes.dagger.spawn(Team.green,340,300);
        Events.fire(new mindustry.game.EventType.WorldLoadEvent());
        check(enemy.team==norma&&Vars.world.tile(40,30).team()==norma,"Map enemies did not become Norma after planet rules: unit="+enemy.team.id+" building="+Vars.world.tile(40,30).team().id+" tags="+fresh.tags+" wave="+fresh.waveTeam.id+" sector="+fresh.sector);
        check(friend.team==Team.sharded&&ally.team==Team.green&&Vars.world.tile(42,30).team()==Team.sharded&&Vars.world.tile(44,30).team()==Team.green,"Friendly/other factions changed");
        Rules saved=new Rules();saved.planet=planet;saved.waveTeam=Team.malis;Vars.state.rules=saved;enemy.team(Team.malis);Vars.world.tile(40,30).build.changeTeam(Team.malis);
        Events.fire(new mindustry.game.EventType.SaveLoadEvent(false));
        check(saved.waveTeam==norma&&enemy.team==norma&&Vars.world.tile(40,30).team()==norma&&saved.lighting,"Save-load migration failed");
        Rules foreign=new Rules();foreign.planet=Planets.serpulo;Vars.state.rules=foreign;enemy.team(Team.crux);Events.fire(new mindustry.game.EventType.WorldLoadEvent());
        check(foreign.waveTeam==Team.crux&&!foreign.lighting&&foreign.weather.isEmpty()&&enemy.team==Team.crux,"Foreign planet changed");
        System.out.println("ARCADIA_ENVIRONMENT_PASS: Norma rules, waves/buildings/units migrated on load, allied factions preserved, foreign worlds untouched, dim steady lighting, persistent visual-only overcast, dark atmosphere");System.exit(0);
    }
}
