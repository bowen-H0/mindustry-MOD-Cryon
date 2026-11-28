import arc.*;
import arc.files.Fi;
import arc.scene.Element;
import arc.scene.event.ChangeListener;
import arc.scene.ui.*;
import arc.scene.ui.layout.Table;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.GameState.State;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.ui.dialogs.BaseDialog;

/** Native processor picker: search, per-type counts, validation, cancel/apply, reopen and run lock. */
public class InitialUnitsPickerCheck{
    static Fi data;static Building processor;static BaseDialog panel;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void guarded(Runnable r){try{r.run();}catch(Throwable e){Log.err(e);System.exit(1);}}
    static Button button(String name){Button b=(Button)Core.scene.find(name);check(b!=null,"Missing button "+name);return b;}
    static TextField field(String name){TextField f=(TextField)Core.scene.find(name);check(f!=null,"Missing field "+name);return f;}
    static void set(TextField f,String text){f.setText(text);f.fire(new ChangeListener.ChangeEvent());Core.scene.act();}
    static Object script(){try{return processor.getClass().getField("script").get(processor);}catch(Exception e){throw new RuntimeException(e);}}
    static void capture(String name){
        for(Element e:Core.scene.root.getChildren().copy())if(e instanceof Dialog d&&d.isShown()){d.clearActions();d.color.a=1;}
        Core.scene.act();Core.scene.draw();ScreenUtils.saveScreenshot(data.child(name));
    }
    static void test(){
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"Packaged content errors");
        Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.state.rules.editor=true;
        Vars.world.loadGenerator(90,80,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
        Vars.world.tile(40,40).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);processor=Vars.world.build(40,40);
        processor.configured(null,"initial-units");
        panel=new BaseDialog("初始部队测试");Table content=new Table();processor.buildConfiguration(content);panel.cont.add(content);panel.show();
        button("cryon-initial-units-choose").fireClick();
        TextField search=field("cryon-initial-unit-search");set(search,"dagger");
        TextField dagger=field("cryon-initial-unit-count-dagger");set(dagger,"3");
        Label label=(Label)Core.scene.find("cryon-initial-unit-name-dagger");check(label!=null&&label.getHeight()>0&&!label.getText().toString().isEmpty(),"Unit name label missing");
        button("cryon-initial-unit-plus-dagger").fireClick();check(dagger.getText().equals("4"),"Plus count failed");
        button("cryon-initial-unit-minus-dagger").fireClick();check(dagger.getText().equals("3"),"Minus count failed");
        set(search,"flare");set(field("cryon-initial-unit-count-flare"),"2");
        set(search,"dagger");check(field("cryon-initial-unit-count-dagger").getText().equals("3"),"Search lost pending count");
        set(field("cryon-initial-unit-count-dagger"),"1000");Core.scene.act();
        check(button("cryon-initial-units-apply").isDisabled(),"Oversized army can be applied");
        set(field("cryon-initial-unit-count-dagger"),"1001");check(button("cryon-initial-units-apply").isDisabled(),"Invalid count accepted");
        set(field("cryon-initial-unit-count-dagger"),"3");Core.scene.act();check(!button("cryon-initial-units-apply").isDisabled(),"Valid army blocked");
        Timer.schedule(()->guarded(InitialUnitsPickerCheck::applyAndFinish),0.5f);
    }
    static void applyAndFinish(){
        Label name=(Label)Core.scene.find("cryon-initial-unit-name-dagger");
        Log.info("INITIAL_UNIT_LABEL: text=@, color=@, style=@, size=@x@",name.getText(),name.color,name.getStyle().fontColor,name.getWidth(),name.getHeight());
        capture("initial-unit-picker.png");button("cryon-initial-units-apply").fireClick();
        String config=(String)processor.config();check(config.startsWith("initial-units:")&&config.contains("\"dagger\":3")&&config.contains("\"flare\":2"),"UI did not configure both types");
        check(Groups.unit.isEmpty(),"Editing picker spawned troops in editor");
        button("cryon-initial-units-choose").fireClick();set(field("cryon-initial-unit-search"),"dagger");
        check(field("cryon-initial-unit-count-dagger").getText().equals("3"),"Reopen lost applied count");
        set(field("cryon-initial-unit-count-dagger"),"9");button("cryon-initial-units-cancel").fireClick();check(processor.config().equals(config),"Cancel changed roster");
        button("cryon-initial-units-choose").fireClick();button("cryon-initial-units-clear").fireClick();button("cryon-initial-units-apply").fireClick();
        check(processor.config().equals("initial-units:{}"),"Clear/apply did not remove roster");
        processor.configured(null,config);Vars.state.rules.editor=false;Vars.state.set(State.playing);
        for(int i=0;i<20;i++){Vars.state.teams.updateTeamStats();processor.updateTile();}
        check(Groups.unit.count(u->u.type==UnitTypes.dagger)==3&&Groups.unit.count(u->u.type==UnitTypes.flare)==2,"Configured UI roster not spawned");
        button("cryon-initial-units-choose").fireClick();set(field("cryon-initial-unit-search"),"dagger");
        check(field("cryon-initial-unit-count-dagger").isDisabled()&&button("cryon-initial-units-apply").isDisabled(),"Issued army remained reconfigurable in live game");
        capture("initial-unit-picker-issued.png");button("cryon-initial-units-cancel").fireClick();
        Log.info("INITIAL_UNIT_PICKER_PASS: native config panel, searchable unit types, independent quantities, +/- buttons, validation, apply/cancel/clear/reopen, editor no-spawn and issued-roster lock");Core.app.exit();
    }
    public static void main(String[] args){
        data=Fi.get(System.getProperty("mindustry.data.dir"));Fi repo=Fi.get(System.getProperty("cryon.repo","."));
        repo.child("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));repo.child("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        Events.on(ClientLoadEvent.class,e->Timer.schedule(()->guarded(()->{
            for(Element el:Core.scene.root.getChildren().copy())if(el instanceof Dialog d){d.clearActions();d.hide(null);}
            Core.graphics.setFullscreen(false);arc.backend.sdl.jni.SDL.SDL_RestoreWindow(((arc.backend.sdl.SdlApplication)Core.app).getWindow());Core.graphics.setWindowSize(1100,800);
            Timer.schedule(()->guarded(InitialUnitsPickerCheck::test),1f);
        }),3f));mindustry.desktop.DesktopLauncher.main(args);
    }
}
