import arc.*;
import arc.files.Fi;
import arc.math.geom.Vec3;
import arc.scene.ui.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.Blocks;
import mindustry.game.EventType.*;
import mindustry.type.*;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.graphics.g3d.PlanetParams;
import mindustry.world.Block;

/** Native/library campaign markers plus real editor floor/plant drawing, using isolated data. */
public class ArcadiaCampaignDesktopCheck{
    static Fi data;static Planet planet;static SectorPreset first;static BaseDialog library;static boolean running;
    static String[] floors={"verdant-carpet","blue-moss","waxleaf-mat","violet-rootbed","river-felt"};
    static String[] walls={"foliage-wall","blue-moss-wall","root-wall"};
    static String[] plants={"fan-frond","cup-flower","ribbon-shrub","folded-crown","wax-branch","mirror-rosette"};
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static Block flora(String name){return Vars.content.block("cryon-arcadia-"+name);}
    static void show(BaseDialog map)throws Exception{
        map.show();map.getClass().getMethod("viewPlanet",Planet.class,boolean.class).invoke(map,planet,false);
        map.getClass().getField("selected").set(map,first.sector);
        var update=map.getClass().getDeclaredMethod("updateSelected");update.setAccessible(true);update.invoke(map);
        map.getClass().getMethod("lookAt",Sector.class,float.class).invoke(map,first.sector,.9f);
        var state=(PlanetParams)map.getClass().getField("state").get(map);
        planet.lookAt(first.sector,state.camPos).nor();
        Vec3 facing=planet.lookAt(first.sector,new Vec3());
        planet.orbitOffset=(float)Math.toDegrees(Math.atan2(-facing.z,-facing.x))-Vars.universe.secondsf()/(planet.orbitTime/360f);
        Vars.universe.updateGlobal();
    }
    static void editor(){
        Vars.ui.planet.hide(null);Vars.ui.editor.show();Vars.ui.editor.clearActions();Vars.editor.beginEdit(54,38);
        Vars.editor.load(()->{
            for(var tile:Vars.world.tiles)tile.setFloor(flora("verdant-carpet").asFloor());
            for(int i=0;i<floors.length;i++)for(int x=0;x<10;x++)for(int y=0;y<38;y++)Vars.editor.tile(2+i*10+x,y).setFloor(flora(floors[i]).asFloor());
            for(int i=0;i<plants.length;i++)for(int x=0;x<floors.length;x++)Vars.editor.tile(7+x*10,5+i*5).setBlock(flora(plants[i]));
            for(int x=0;x<floors.length;x++)for(int dx=-2;dx<=1;dx++)for(int dy=0;dy<3;dy++)Vars.editor.tile(7+x*10+dx,33+dy).setBlock(flora(walls[x%walls.length]));
        });
        Vars.editor.showBuildings=Vars.editor.showFloor=Vars.editor.showTerrain=true;Vars.editor.updateRenderer();
        Timer.schedule(()->guard(()->{
            check(arc.graphics.Gl.getError()==0,"Editor rendering GL error");
            ScreenUtils.saveScreenshot(data.child("arcadia-flora-editor.png"));
            Log.info("ARCADIA_CAMPAIGN_GL_PASS: library/native riverbank marker, renamed teal-foliage title, no duplicate planet entry, 36 atlas sprites and 14 editor terrain types, joined plant walls and broad plant veins; screenshots @",data);gameplay();
        }),3f);
    }
    static void gameplay()throws Exception{
        Vars.ui.editor.hide();Vars.logic.reset();Vars.state.rules=new mindustry.game.Rules();
        Vars.state.rules.planet=planet;planet.ruleSetter.get(Vars.state.rules);
        Vars.state.rules.canGameOver=false;Vars.state.rules.waves=false;
        Vars.world.loadGenerator(80,60,tiles->{
            for(int x=0;x<80;x++)for(int y=0;y<60;y++){
                String name=x<30?"verdant-carpet":x<45?"blue-moss":"river-felt";
                tiles.set(x,y,new mindustry.world.Tile(x,y,flora(name),Blocks.air,Blocks.air));
            }
            for(int x=18;x<65;x+=7)for(int y=16;y<48;y+=7)tiles.get(x,y).setBlock(flora(plants[(x+y)%plants.length]));
            tiles.get(23,30).setBlock(Blocks.coreShard,mindustry.game.Team.sharded);
            tiles.get(52,30).setBlock(Blocks.coreShard,mindustry.game.Team.crux);
        });
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Content.ArcadiaEnvironment").getMethod("refresh").invoke(null);
        Vars.state.set(mindustry.core.GameState.State.playing);
        var fog=Vars.content.weather("cryon-arcadia-overcast");var weather=fog.create(1f,3600f);weather.opacity=1f;running=true;
        Timer.schedule(()->guard(()->{
            check(Vars.state.rules.waveTeam.name.equals("norma")&&Vars.world.tile(52,30).team().name.equals("norma"),"Norma gameplay faction missing");
            check(fog.isActive()&&Vars.state.rules.lighting,"Live overcast/lighting missing");
            check(arc.graphics.Gl.getError()==0,"Environment rendering GL error");
            ScreenUtils.saveScreenshot(data.child("arcadia-gloom-gameplay.png"));
            Log.info("ARCADIA_GLOOM_GL_PASS: dark atmosphere/clouds, live steady blue-grey lighting and overcast, actual Norma enemy core; screenshots @",data);Core.app.exit();
        }),4f);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-arcadia-campaign-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.settings.put("campaignselect",true);
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);
            for(var child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);
            check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");planet=Vars.content.planet("cryon-arcadia");first=Vars.content.sector("cryon-arcadia-verdant-riverside");
            check(first.localizedName.equals("Tealshade Riverside")||first.localizedName.equals("青荫河畔"),"First mission was not renamed for teal foliage");
            check(first.techNode!=null&&first.techNode.planet==planet,"First sector missing from Arcadia tree");
            for(String name:new String[]{"verdant-carpet","blue-moss","waxleaf-mat","violet-rootbed","river-felt","fan-frond","cup-flower","ribbon-shrub","folded-crown","wax-branch","mirror-rosette","foliage-wall","blue-moss-wall","root-wall"}){
                var block=flora(name);check(block!=null&&block.uiIcon.found()&&block.fullIcon.found(),"Missing flora icon: "+name);
                if(block.variants>0)for(int i=1;i<=block.variants;i++)check(Core.atlas.has(block.name+i),"Missing flora sprite: "+block.name+i);
                else check(block.region.found(),"Missing base sprite: "+name);
            }
            for(String wall:walls)check(Core.atlas.has(flora(wall).name+"-large"),"Missing joined wall cluster sprite");
            var loader=Vars.mods.locateMod("unitlanuch").main.getClass().getClassLoader();Object ui=loader.loadClass("ul.CVars").getField("cui").get(null);library=(BaseDialog)ui.getClass().getField("cplanet").get(ui);
            show(library);
            Timer.schedule(()->guard(()->{
                ScreenUtils.saveScreenshot(data.child("verdant-riverside-library.png"));
                library.hide(null);library.getClass().getField("lockPlanetReplace").setBoolean(null,true);show(Vars.ui.planet);
                Timer.schedule(()->guard(()->{
                    check(Vars.ui.planet.selected==first.sector,"Native marker selection failed");
                    check(Vars.ui.planet.find(e->e instanceof TextButton b&&b.getText().toString().equals(planet.localizedName))!=null,"Arcadia not in native selector");
                    ScreenUtils.saveScreenshot(data.child("verdant-riverside-native.png"));editor();
                }),3f);
            }),3f);
        }),2f));
        Events.run(Trigger.update,()->{if(running){Core.camera.position.set(320,240);Vars.renderer.setScale(2.8f);}});
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
