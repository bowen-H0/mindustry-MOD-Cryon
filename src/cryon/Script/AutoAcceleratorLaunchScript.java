package cryon.Script;

import arc.Core;
import arc.Events;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.world.blocks.campaign.Accelerator;
import mindustry.world.blocks.campaign.Accelerator.AcceleratorBuild;

import static mindustry.Vars.*;

/** Same-team automatic departures, using the native camera/launch animation without planet travel. */
public final class AutoAcceleratorLaunchScript extends MapScript{
    public static final String id = "auto-accelerator-launch";
    private static final String packet = "cryon-auto-accelerator-launch";
    private static AutoAcceleratorLaunchScript owner;
    private static boolean installed;
    private static int visualPosition = -1;
    private static long visualToken;
    private AcceleratorBuild active;
    private int position = -1, launchTeam;
    private float elapsed;
    private long token;
    private boolean restore;

    public static void install(){
        if(installed) return;
        installed = true;
        Events.on(ResetEvent.class, event -> { owner = null; visualPosition = -1; visualToken = 0; });
        Events.on(WorldLoadEvent.class, event -> { owner = null; visualPosition = -1; visualToken = 0; });
        Events.on(ClientLoadEvent.class, event -> {
            if(headless) return;
            netClient.addPacketHandler(packet, message -> {
                String[] fields = message.split("\\|");
                if(fields.length != 2 || !state.isGame()) return;
                try{
                    int pos = Integer.parseInt(fields[0]);
                    long serial = Long.parseLong(fields[1]);
                    if(pos == visualPosition && serial == visualToken) return;
                    var target = world.build(pos);
                    if(target instanceof AcceleratorBuild accelerator && supported(accelerator)){
                        show(accelerator);
                        visualPosition = pos;
                        visualToken = serial;
                    }
                }catch(NumberFormatException ignored){}
            });
        });
    }

    private static boolean supported(AcceleratorBuild target){
        return target.block.name.equals("cryon-intergalactic-accelerator");
    }

    private static void show(AcceleratorBuild target){
        if(headless || renderer == null || !state.isGame()) return;
        // Renderer.showLaunch drives the native camera, rings, core and thrusters.
        // Unlike buildConfiguration(), it neither opens the star map nor changes sectors.
        Core.camera.position.set(target.x, target.y);
        target.progress = 0f;
        renderer.showLaunch(target);
    }

    private void announce(){
        if(!headless) show(active);
        if(net.server()) Call.clientPacketReliable(packet, position + "|" + token);
    }

    private boolean ready(AcceleratorBuild target){
        if(!supported(target) || target.team != team() || !target.isValid() || !target.enabled
                || target.launching || !target.isCoreBuilt() || target.efficiency <= 0f) return false;
        Accelerator block = (Accelerator)target.block;
        // Same construction/power requirements as canLaunch(); custom maps also work,
        // since this script has no destination planet or campaign transition.
        return target.power != null && target.power.graph.getBatteryStored() + 0.00001f >= block.powerBufferRequirement
                && (target.cheating() || target.items.has(block.launchBlock.requirements));
    }

    @Override public void update(){
        if(net.client() || !state.isGame() || state.isPaused() || state.isEditor() || state.gameOver) return;
        if(owner != null && (owner.build == null || !owner.build.isValid())) owner = null;
        if(position != -1){
            if(restore){
                if(owner != null && owner != this) return;
                var candidate = world.build(position);
                if(!(candidate instanceof AcceleratorBuild target) || !supported(target) || target.team.id != launchTeam){ clear(); return; }
                active = target;
                owner = this;
                // A resumed cutscene restarts visually, without consuming a second core.
                elapsed = 0f;
                active.launching = true;
                restore = false;
                announce();
            }
            if(active == null || !active.isValid() || active.team.id != launchTeam){ clear(); return; }
            elapsed += Time.delta;
            active.launchTime = elapsed;
            if(elapsed >= active.launchDuration()) clear();
            return;
        }
        if(!build.enabled || owner != null || !headless && renderer != null && renderer.getLandTime() > 0f) return;
        AcceleratorBuild target = (AcceleratorBuild)Groups.build.find(b -> b instanceof AcceleratorBuild a && ready(a));
        if(target == null) return;
        Accelerator block = (Accelerator)target.block;
        // This mirrors the native departure transaction, including the loaded cargo.
        target.consume();
        target.items.clear();
        target.power.graph.useBatteries(block.powerBufferRequirement);
        target.progress = 0f;
        target.launching = true;
        target.launchTime = 0f;
        active = target;
        position = target.pos();
        launchTeam = target.team.id;
        elapsed = 0f;
        token = Time.millis();
        owner = this;
        announce();
    }

    private void clear(){
        if(active != null && active.isValid()) active.endLaunch();
        if(owner == this) owner = null;
        active = null;
        position = -1;
        elapsed = 0f;
        restore = false;
    }

    @Override public void removed(){ clear(); }
    @Override public void write(Writes write){
        write.i(position);
        write.i(launchTeam);
        write.f(elapsed);
        write.l(token);
    }
    @Override public void read(Reads read){
        position = read.i();
        launchTeam = read.i();
        elapsed = read.f();
        token = read.l();
        restore = position != -1;
    }
    @Override public void buildUI(Table table){
        table.row();
        table.add(Core.bundle.get("script.auto-accelerator-launch.description")).wrap().width(320f);
    }
}
