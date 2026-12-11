package mindustry.editor;
import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.entities.Puddles;
import mindustry.entities.bullet.LiquidBulletType;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.Tile;

public class ContributedDecemberMapsCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);
        arc.util.Timer.instance().clear();
        var inject=Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.Injector.HeatBoostTurret").getMethod("inject",String.class,float.class,float.class);
        inject.invoke(null,"cryon-spiral",4f,1f);inject.invoke(null,"cryon-torrent",4f,1f);
        Vars.logic=new Logic();Vars.editor=new MapEditor();Vars.editor.renderer=new EditorClipboardCheck.NoGraphicsRenderer();
        String[][] definitions={{"endless-ice-valley","58","desolate-plain","400","600"},{"cloudbound-megastructure","70","industrial-ruins","600","600"}};
        for(var d:definitions){
            var preset=(mindustry.type.SectorPreset)Vars.content.getByName(mindustry.ctype.ContentType.sector,"cryon-"+d[0]);
            check(preset!=null&&preset.sector.id==Integer.parseInt(d[1])&&preset.planet.name.equals("cryon-cryon"),"Wrong sector slot/planet");
            check("LSK133".equals(preset.credit),"Contributor credit missing");
            check(preset.techNode!=null&&preset.techNode.parent.content.name.equals("cryon-"+d[2])&&preset.techNode.objectives.contains(o->o instanceof mindustry.game.Objectives.SectorComplete complete&&complete.preset.name.equals("cryon-"+d[2])),"Wrong sector unlock prerequisite");
            var map=preset.generator.map;check(map.width==Integer.parseInt(d[3])&&map.height==Integer.parseInt(d[4])&&map.author().equals("LSK133"),"Source metadata changed");
            check(map.rules().winWave==0&&map.rules().attackMode==d[0].equals("cloudbound-megastructure"),"Source endless/attack gameplay changed");
            mindustry.io.SaveIO.load(map.file);Vars.state.set(mindustry.core.GameState.State.menu);Vars.state.rules.editor=false;
            check(Vars.editor.width()==map.width&&Vars.editor.height()==map.height,"Native map cannot load");
            var image=cryon.Features.EditorSelectionImage.create(Vars.editor,0,0,map.width-1,map.height-1,new cryon.Features.EditorClipboard.Options());
            int colored=0;for(var tile:Vars.world.tiles)if(tile.floor()==Blocks.coloredFloor&&tile.block()==Blocks.air&&!tile.overlay().useColor){check(image.get(tile.x,map.height-1-tile.y)==tile.floor().minimapColor(tile),"Real contributed map lost configured floor color");colored++;}
            int coloredWalls=0;for(var tile:Vars.world.tiles)if(tile.block()==Blocks.coloredWall&&!tile.overlay().wallOre){check(image.get(tile.x,map.height-1-tile.y)==tile.block().minimapColor(tile),"Real map lost configured wall color");coloredWalls++;}
            new Fi("build/previews/contributed-december-maps/"+d[0]+".png").writeBytes(cryon.Features.EditorSelectionImage.encode(image),false);image.dispose();
            System.out.println("CONTRIBUTED_MAP_PASS: "+d[0]+", sector="+d[1]+", parent="+d[2]+", LSK133, native map loaded, configured floors="+colored+", configured walls="+coloredWalls);
        }
        System.exit(0);
    }
}
