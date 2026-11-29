package cryon.Features;

import arc.Core;
import arc.Events;
import arc.graphics.Color;
import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Align;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.ui.Styles;

/** Small, non-interactive footer; remote lookup runs on Arc's HTTP executor. */
public final class MainMenuReleaseStatus{
    public static final String actorName = "cryon-menu-release-status";
    private static final String cachePrefix = "cryon-release-type-v1-";
    private static boolean installed, cached;
    private static String version = "";
    private static ReleaseTypeLookup.Type type;

    private MainMenuReleaseStatus(){}

    public static void install(){
        if(installed || Vars.headless) return;
        installed = true;
        Events.on(ClientLoadEvent.class, event -> Core.app.post(() -> {
            var mod = Vars.mods.locateMod("cryon");
            if(mod == null) return;
            version = ReleaseTypeLookup.normalize(mod.meta.version);
            readCache();
            attach();
            ReleaseTypeLookup.query(version, result -> Core.app.post(() -> complete(result)));
        }));
    }

    private static void readCache(){
        try{
            type = ReleaseTypeLookup.Type.valueOf(Core.settings.getString(cachePrefix + version, ""));
            if(type == ReleaseTypeLookup.Type.unavailable) type = null;
        }catch(IllegalArgumentException missing){ type = null; }
        cached = type != null;
    }

    private static void complete(ReleaseTypeLookup.Type result){
        if(result == ReleaseTypeLookup.Type.unavailable){
            if(!cached) type = result;
            return;
        }
        type = result;
        cached = false;
        Core.settings.put(cachePrefix + version, result.name());
    }

    public static String displayText(){
        String state = Core.bundle.get("cryon.menu-release." + (type == null ? "checking" : type.name()));
        if(cached) state = Core.bundle.format("cryon.menu-release.cached", state);
        return Core.bundle.format("cryon.menu-release.text", version, state);
    }

    private static void attach(){
        if(Vars.ui.menuGroup.find(actorName) != null) return;
        Table footer = new Table();
        footer.name = actorName;
        footer.touchable = Touchable.disabled;
        footer.setFillParent(true);
        footer.bottom().margin(10f);
        footer.visible(() -> Vars.state.isMenu() && !Vars.ui.editor.isShown());
        Label label = new Label("", Styles.outlineLabel);
        label.setText(MainMenuReleaseStatus::displayText);
        label.name = actorName + "-label";
        label.setFontScale(0.75f);
        label.setColor(Color.lightGray);
        label.setAlignment(Align.center);
        label.setWrap(true);
        label.touchable = Touchable.disabled;
        footer.add(label).growX().maxWidth(700f).padLeft(Vars.mobile ? 4f : 90f).padRight(Vars.mobile ? 4f : 90f);
        Vars.ui.menuGroup.addChild(footer);
    }
}
