import arc.*;
import arc.files.Fi;
import arc.scene.*;
import arc.scene.ui.*;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.game.EventType.ClientLoadEvent;

public class SuperphaseOverdriveDesktopCheck{
    static Fi data;
    interface Checked{void run()throws Exception;}
    static void guard(Checked code){try{code.run();}catch(Throwable error){Log.err(error);System.exit(1);}}
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static void labels(Element element,StringBuilder out){
        if(element instanceof Label label)out.append(label.getText()).append('\n');
        if(element instanceof Group group)for(Element child:group.getChildren())labels(child,out);
    }
    public static void main(String[]args)throws Exception{
        data=new Fi(Files.createTempDirectory("cryon-overdrive-panel-gl-").toFile());new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));System.setProperty("mindustry.data.dir",data.absolutePath());
        Events.on(ClientLoadEvent.class,event->Timer.schedule(()->guard(()->{
            Core.graphics.setFullscreen(false);Core.graphics.setWindowSize(1200,850);
            for(Element child:Core.scene.root.getChildren().copy())if(child instanceof Dialog dialog)dialog.hide(null);
            var block=Vars.content.block("cryon-overdrive-tower");check(block.getClass().getSimpleName().equals("SuperphaseOverdriveProjector"),"Old panel type still loaded");
            Vars.ui.content.show(block);
            Timer.schedule(()->guard(()->{
                StringBuilder text=new StringBuilder();labels(Vars.ui.content,text);
                check(text.toString().contains("+50%")&&text.toString().contains("+400%"),"Panel missing normal/boosted rate: "+text);
                check(text.toString().contains("5 tiles")||text.toString().contains("5格"),"Panel missing boosted radius: "+text);
                check(text.toString().contains("3 units/second")||text.toString().contains("3单位/秒"),"Panel missing continuous liquid rate: "+text);
                check(arc.graphics.Gl.getError()==0,"Panel GL error");
                ScreenUtils.saveScreenshot(data.child("superphase-overdrive-panel.png"));
                Log.info("SUPERPHASE_OVERDRIVE_PANEL_GL_PASS: actual content panel shows 1.5x/+50%, 5x/+400%, five-tile boosted radius and three liquid/second; screenshots @",data);Core.app.exit();
            }),3f);
        }),2f));
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
