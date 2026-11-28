import arc.*;
import arc.files.Fi;
import arc.scene.ui.*;
import arc.scene.ui.layout.Table;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Tile;

/** Actual Java processor picker clicks, multi-selection and configuration application. */
public class PatrolUnitPickerCheck{
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static Button button(String name){Button b=(Button)Core.scene.find(name);check(b!=null,"Missing control: "+name);return b;}
    static void test(){
        for(var e:Core.scene.root.getChildren().copy())if(e instanceof Dialog d)d.hide(null);
        Vars.logic.reset();Vars.state.rules.canGameOver=false;
        Vars.world.loadGenerator(60,60,tiles->{for(int x=0;x<60;x++)for(int y=0;y<60;y++)tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));});
        Vars.player.team(Team.sharded);
        Vars.world.tile(20,20).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);
        Building build=Vars.world.build(20,20);build.configured(null,"stibnite-patrol");
        BaseDialog panel=new BaseDialog("Patrol test");Table contents=new Table();build.buildConfiguration(contents);panel.cont.add(contents);panel.show();
        button("cryon-patrol-choose-units").fireClick();
        Dialog picker=(Dialog)Core.scene.find("cryon-patrol-unit-picker");check(picker!=null,"Picker did not open");
        check(button("cryon-patrol-type-cryon-aravis-flak-car").isChecked(),"Default Stibnite selection missing");
        button("cryon-patrol-type-flare").fireClick();
        button("cryon-patrol-type-cryon-aravis-light-tank").fireClick();
        button("cryon-patrol-units-apply").fireClick();picker.hide(null);
        String config=(String)build.config();
        check(config.startsWith("patrol-units:")&&config.contains("flare")&&config.contains("cryon-aravis-light-tank")&&config.contains("cryon-aravis-flak-car"),"Picker did not apply multiple unit types");
        button("cryon-patrol-choose-units").fireClick();picker=(Dialog)Core.scene.find("cryon-patrol-unit-picker");
        check(button("cryon-patrol-type-flare").isChecked()&&button("cryon-patrol-type-cryon-aravis-light-tank").isChecked(),"Picker did not retain selection");
        button("cryon-patrol-type-flare").fireClick();
        button("cryon-patrol-units-apply").fireClick();picker.hide(null);
        check(!((String)build.config()).contains("flare")&&((String)build.config()).contains("cryon-aravis-light-tank"),"Picker deselection failed");
        Log.info("PATROL_PICKER_PASS: native processor configuration UI, multiselect, flying/ground options, apply, reopen and deselect");
        Core.app.exit();
    }
    public static void main(String[]args){
        Fi data=new Fi(System.getProperty("mindustry.data.dir"));
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->{try{test();}catch(Throwable t){Log.err(t);System.exit(1);}},4f));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
