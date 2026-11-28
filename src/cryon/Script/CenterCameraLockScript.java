package cryon.Script;

import arc.Core;
import arc.Events;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import mindustry.game.EventType.*;
import mindustry.input.InputHandler;

import static mindustry.Vars.*;

/** Processor-owned, local camera lock. No permanent changes to player/unit rules. */
public final class CenterCameraLockScript extends MapScript{
    public static final String id = "center-camera-lock";
    private static final Seq<CenterCameraLockScript> instances = new Seq<>();
    private static boolean installed;
    private static InputHandler lockedInput;
    private static boolean previousCutscene;
    private static float previousSpeed;
    private static final Vec2 previousPan = new Vec2();

    public static void install(){
        if(installed) return;
        installed = true;
        // Logic update also runs while paused; preDraw pins the final camera position
        // after normal camera controls and shake, before the projection is updated.
        Events.run(Trigger.update, CenterCameraLockScript::refresh);
        Events.run(Trigger.preDraw, CenterCameraLockScript::refresh);
        Events.on(ResetEvent.class, event -> reset());
        Events.on(WorldLoadBeginEvent.class, event -> reset());
    }

    @Override protected void init(){
        install();
        if(!instances.contains(this, true)) instances.add(this);
    }

    @Override public void update(){ refresh(); }

    @Override public void removed(){
        instances.remove(this, true);
        refresh();
    }

    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("script.center-camera-lock.description")).width(280f).wrap();
    }

    private boolean active(){
        return build != null && build.script == this && build.enabled && build.isValid();
    }

    private static void refresh(){
        if(headless || state == null || !state.isGame() || state.isEditor()
                || control == null || control.input == null || Core.camera == null
                || !instances.contains(CenterCameraLockScript::active)){
            release();
            return;
        }
        InputHandler input = control.input;
        if(lockedInput != input){
            release();
            lockedInput = input;
            previousCutscene = input.logicCutscene;
            previousSpeed = input.logicCamSpeed;
            previousPan.set(input.logicCamPan);
        }
        float centerX = world.unitWidth() * 0.5f;
        float centerY = world.unitHeight() * 0.5f;
        // Native cutscene input lock covers desktop movement, panning and mobile gestures.
        input.logicCutscene = true;
        input.logicCamSpeed = 1f;
        input.logicCamPan.set(centerX, centerY);
        Core.camera.position.set(centerX, centerY);
        if(player != null && player.unit() != null) player.unit().vel.setZero();
    }

    private static void release(){
        if(lockedInput == null) return;
        lockedInput.logicCutscene = previousCutscene;
        lockedInput.logicCamSpeed = previousSpeed;
        lockedInput.logicCamPan.set(previousPan);
        lockedInput = null;
    }

    private static void reset(){
        release();
        instances.clear();
    }
}
