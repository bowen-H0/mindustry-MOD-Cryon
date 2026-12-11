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

public class BlastCompoundSynthesizerCheck{
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void index(){Vars.state.teams.updateTeamStats();Groups.unit.updatePhysics();}
    public static void main(String[]args)throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Core.bundle=I18NBundle.createEmptyBundle();
        Fi data=new Fi(Files.createTempDirectory("cryon-ichor-check-").toFile());Core.settings.setDataDirectory(data);
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Content errors");
        var item=Items.blastCompound;check(Vars.content.item("cryon-blast-compound")==null,"Must reuse vanilla blast compound");var red=Vars.content.item("cryon-av-red-sand");
        var type=(mindustry.world.blocks.production.GenericCrafter)Vars.content.block("cryon-blast-compound-synthesizer");
        check(item!=null&&type.size==2&&type.outputItem.item==item&&type.outputItem.amount==1&&type.craftTime==60,"Incorrect item/machine/output");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(60,60,tiles->{for(int x=0;x<60;x++)for(int y=0;y<60;y++)tiles.set(x,y,new Tile(x,y,Blocks.stone,Blocks.air,Blocks.air));tiles.get(8,8).setBlock(Blocks.coreShard,Team.sharded);});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);
        Vars.world.tile(30,30).setBlock(type,Team.sharded);
        var machine=(mindustry.world.blocks.production.GenericCrafter.GenericCrafterBuild)Vars.world.build(30,30);machine.power.status=1;
        check(machine.acceptItem(null,Items.pyratite)&&machine.acceptItem(null,Items.coal)&&machine.acceptItem(null,red)&&!machine.acceptItem(null,Items.sand),"Wrong input filter; must use Aravis red sand");
        for(var missing:new Item[]{Items.pyratite,Items.coal,red}){
            machine.items.set(Items.pyratite,10);machine.items.set(Items.coal,10);machine.items.set(red,10);machine.items.set(missing,0);
            for(int i=0;i<70;i++){machine.updateConsumption();machine.updateTile();Time.update();}
            check(machine.items.get(item)==0,"Crafts with missing input "+missing.name);
        }
        machine.items.set(Items.pyratite,10);machine.items.set(Items.coal,10);machine.items.set(red,10);
        for(int i=0;i<61;i++){machine.updateConsumption();machine.updateTile();Time.update();}
        check(machine.items.get(item)==1&&machine.items.get(Items.pyratite)==9&&machine.items.get(Items.coal)==9&&machine.items.get(red)==9,"Recipe is not 1 pyratite + 1 coal + 1 red sand = 1 blast compound");
        machine.enabled=false;for(int i=0;i<70;i++){machine.updateConsumption();machine.updateTile();Time.update();}check(machine.items.get(item)==1,"Disabled machine crafts");
        machine.enabled=true;machine.power.status=0;for(int i=0;i<70;i++){machine.updateConsumption();machine.updateTile();Time.update();}check(machine.items.get(item)==1,"Unpowered machine crafts");
        machine.power.status=1;machine.items.set(item,20);for(int i=0;i<70;i++){machine.updateConsumption();machine.updateTile();Time.update();}
        check(machine.items.get(Items.pyratite)==9&&machine.items.get(Items.coal)==9&&machine.items.get(red)==9,"Full output wastes inputs");
        System.out.println("BLAST_COMPOUND_SYNTHESIZER_PASS: vanilla blast compound and packaged 2x2 crafter, exact pyratite/coal/red-sand recipe, native production, all missing-input guards, disabled/unpowered/full-output safety");System.exit(0);
    }
}
