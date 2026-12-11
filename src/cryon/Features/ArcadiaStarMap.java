package cryon.Features;

import arc.Core;
import arc.Events;
import arc.scene.ui.TextButton;
import arc.scene.ui.layout.Table;
import arc.util.Log;
import cryon.Content.ArcadiaPlanets;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.Trigger;
import mindustry.gen.Icon;
import mindustry.gen.Tex;
import mindustry.graphics.g3d.PlanetParams;
import mindustry.type.Planet;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;

/** Keep Arcadia in the normal selector, including older libraries that omit gridless worlds. */
public final class ArcadiaStarMap{
    private static boolean installed;
    public static void install(){
        if(installed||Vars.headless)return;
        installed=true;
        Events.on(ClientLoadEvent.class,event->{
            attach(Vars.ui.planet);
            var library=Vars.mods.locateMod("unitlanuch");
            if(library!=null&&library.main!=null){
                try{
                    Class<?> vars=library.main.getClass().getClassLoader().loadClass("ul.CVars");
                    Object ui=vars.getField("cui").get(null);
                    attach((BaseDialog)ui.getClass().getField("cplanet").get(ui));
                }catch(ReflectiveOperationException error){Log.err("[Cryon] Cannot include Arcadia in star map",error);}
            }
        });
    }
    private static PlanetParams state(BaseDialog dialog)throws ReflectiveOperationException{
        return (PlanetParams)dialog.getClass().getField("state").get(dialog);
    }
    private static boolean looking(BaseDialog dialog){
        try{return dialog.getClass().getField("mode").get(dialog).toString().equals("look");}
        catch(ReflectiveOperationException error){return false;}
    }
    private static void view(BaseDialog dialog){
        try{dialog.getClass().getMethod("viewPlanet",Planet.class,boolean.class).invoke(dialog,ArcadiaPlanets.arcadia,false);}
        catch(ReflectiveOperationException error){Log.err("[Cryon] Cannot select Arcadia",error);}
    }
    private static void attach(BaseDialog dialog){
        dialog.shown(()->Core.app.post(()->{
            ensure(dialog);
            // Native selectors omit gridless worlds when validating the last selection.
            // Restore the ordinary saved selection after their setup, without adding gameplay sectors.
            if(looking(dialog)&&Core.settings.getString("lastplanet","").equals(ArcadiaPlanets.arcadia.name))view(dialog);
        }));
        Events.run(Trigger.uiDrawBegin,()->{if(dialog.isShown())ensure(dialog);});
    }
    private static void ensure(BaseDialog dialog){
        if(!looking(dialog)||dialog.find("cryon-arcadia-map-entry")!=null)return;
        TextButton existing=dialog.find(element->element instanceof TextButton button
            && ArcadiaPlanets.arcadia.localizedName.equals(button.getText().toString()));
        if(existing!=null){existing.name="cryon-arcadia-map-entry";return;}
        TextButton sibling=dialog.find(element->element instanceof TextButton button
            && Vars.content.planets().contains(p->p!=ArcadiaPlanets.arcadia&&p.localizedName.equals(button.getText().toString())));
        if(sibling==null||!(sibling.parent instanceof Table planetTable)||!(planetTable.parent instanceof Table stars))return;
        // Use the existing selector's own hierarchy, dimensions, style and system heading.
        stars.add(ArcadiaPlanets.caerion.localizedName).padLeft(10f).padBottom(10f).padTop(10f).left().width(190f)
            .get().name="cryon-caerion-map-header";
        stars.row();
        Table entry=new Table();entry.margin(4f);stars.add(entry).left().row();
        TextButton button=entry.button(ArcadiaPlanets.arcadia.localizedName,Icon.commandRallySmall,Styles.flatTogglet,()->view(dialog))
            .width(200f).height(40f).update(b->{
                try{b.setChecked(state(dialog).planet==ArcadiaPlanets.arcadia);}
                catch(ReflectiveOperationException ignored){}
            }).get();
        button.marginLeft(10f);
        button.name="cryon-arcadia-map-entry";
        button.setColor(ArcadiaPlanets.arcadia.iconColor);
        if(button.getChildren().size>1)button.getChildren().get(1).setColor(ArcadiaPlanets.arcadia.iconColor);
        entry.background(Tex.pane).row();
    }
}
