import arc.*;
import arc.files.Fi;
import arc.scene.ui.Dialog;
import arc.util.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.world.*;

/** Real sorted desktop rendering of the Harrier construction shader and idle platform. */
public class PayloadCargoRenderCheck {
    static Fi data;
    static Building loader;
    static Building nodeA, nodeB, bridgeInput, bridgeOutput, impactWall;
    static Building constructorBuild, deconstructorBuild;
    static boolean delivered;
    static int frames;
    static boolean running;
    static void check(boolean value, String message){ if(!value) throw new AssertionError(message); }
    static void guarded(Runnable action){
        try{ action.run(); }catch(Throwable error){ Log.err(error); System.exit(1); }
    }
    public static void main(String[] args) throws Exception {
        data = new Fi(Files.createTempDirectory("cryon-payload-cargo-render-").toFile());
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));
        System.setProperty("mindustry.data.dir", data.absolutePath());
        Events.on(ClientLoadEvent.class, event -> Timer.schedule(() -> guarded(() -> {
            check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Content errors");
            Core.graphics.setFullscreen(false); Core.graphics.setWindowSize(1000,700);
            for(var actor : Core.scene.root.getChildren().copy())
                if(actor instanceof Dialog dialog){ dialog.clearActions(); dialog.hide(null); }
            Vars.logic.reset(); Vars.state.rules = new Rules();
            Vars.state.rules.canGameOver = false; Vars.state.rules.waves = false;
            Vars.state.rules.lighting = false;
            Vars.world.loadGenerator(90,90, tiles -> {
                tiles.fill(); for(Tile tile : tiles) tile.setFloor(Blocks.stone.asFloor());
                tiles.get(10,10).setBlock(Blocks.coreShard, Team.sharded);
            });
            Block platform = Vars.content.block("cryon-cargo-payload-loader");
            Block sink = Vars.content.block("cryon-cargo-payload-unload-point");
            check(platform.region.found() && sink.region.found() && Vars.content.unit("cryon-harrier").fullIcon.found(), "Missing cargo sprites");
            Vars.world.tile(45,50).setBlock(platform, Team.sharded);
            Vars.world.tile(55,50).setBlock(sink, Team.sharded);
            loader = Vars.world.build(45,50); loader.efficiency = 1f;
            Block node = Vars.content.block("cryon-payload-node");
            check(node.region.found(), "Missing payload-node sprite");
            Vars.world.tile(35,40).setBlock(node, Team.sharded);
            Vars.world.tile(55,40).setBlock(node, Team.sharded);
            Vars.world.tile(20,40).setBlock(Blocks.payloadConveyor, Team.sharded);
            Vars.world.tile(70,40).setBlock(Blocks.payloadConveyor, Team.sharded);
            nodeA = Vars.world.build(35,40); nodeB = Vars.world.build(55,40);
            bridgeOutput = Vars.world.build(70,40);
            nodeA.configureAny(new arc.math.geom.Point2[]{new arc.math.geom.Point2(-15,0),new arc.math.geom.Point2(20,0)});
            nodeB.configureAny(new arc.math.geom.Point2[]{new arc.math.geom.Point2(15,0)});
            bridgeInput = Vars.world.build(20,40);
            bridgeInput.handlePayload(bridgeInput, new mindustry.world.blocks.payloads.BuildPayload(Blocks.copperWallLarge, Team.sharded));
            Block constructor = Vars.content.block("cryon-cryo-constructor");
            var deconstructor = (mindustry.world.blocks.payloads.PayloadDeconstructor)Vars.content.block("cryon-cryo-deconstructor");
            check(deconstructor.region.found() && deconstructor.topRegion.found() && deconstructor.inRegion.found(), "Missing deconstructor layers");
            Vars.world.tile(35,60).setBlock(constructor, Team.sharded);
            Vars.world.tile(55,60).setBlock(deconstructor, Team.sharded);
            constructorBuild = Vars.world.build(35,60); deconstructorBuild = Vars.world.build(55,60);
            constructorBuild.configureAny(Blocks.siliconSmelter);
            var producer = (mindustry.world.blocks.payloads.Constructor.ConstructorBuild)constructorBuild;
            check(producer.recipe() == Blocks.siliconSmelter, "Arbitrary 2x2 recipe rejected in desktop client");
            producer.progress = Blocks.siliconSmelter.buildTime * 0.5f; producer.heat = 0.8f; producer.time = 30f;
            var recycler = (mindustry.world.blocks.payloads.PayloadDeconstructor.PayloadDeconstructorBuild)deconstructorBuild;
            recycler.deconstructing = new mindustry.world.blocks.payloads.BuildPayload(Blocks.siliconSmelter, Team.sharded);
            recycler.progress = 0.45f; recycler.time = 80f;
            try{ loader.getClass().getField("buildProgress").setFloat(loader, 0.5f); }
            catch(Exception error){ throw new RuntimeException(error); }
            Vars.player.team(Team.sharded); Vars.logic.play();
            Vars.state.set(mindustry.core.GameState.State.paused);
            Vars.ui.hudfrag.shown = false; Vars.renderer.setScale(3f); running = true;
        }), 3f));
        Events.run(Trigger.update, () -> {
            if(running){
                Core.camera.position.set(400,370); Core.camera.update();
                guarded(() -> {
                    float delta = Time.delta;
                    try{
                        Time.delta = 1f;
                        nodeA.efficiency = nodeB.efficiency = 1f;
                        nodeA.updateTile(); nodeB.updateTile();
                    }finally{ Time.delta = delta; }
                });
            }
        });
        Events.run(Trigger.draw, () -> {
            if(!running) return;
            guarded(() -> {
                frames++;
                try{
                    var sorting = arc.graphics.g2d.SpriteBatch.class.getDeclaredField("sort");
                    sorting.setAccessible(true);
                    check(sorting.getBoolean(Core.batch), "Render regression must run with sorting enabled");
                }catch(ReflectiveOperationException error){ throw new RuntimeException(error); }
                // Exercise the draw entry point even if normal world culling changes.
                arc.graphics.g2d.Draw.z(mindustry.graphics.Layer.block);
                loader.draw();
                nodeA.draw(); nodeB.draw();
                arc.graphics.g2d.Draw.z(mindustry.graphics.Layer.block);
                constructorBuild.draw();
                arc.graphics.g2d.Draw.z(mindustry.graphics.Layer.block);
                deconstructorBuild.draw();
                arc.graphics.g2d.Draw.reset();
                if(frames == 170 || frames == 220 || frames == 312){
                    final String imageName = frames == 170 ? "driver-charge.png" : frames == 220 ? "driver-flight.png" : "driver-impact.png";
                    Events.run(Trigger.postDraw, new Runnable(){
                        boolean captured;
                        @Override public void run(){
                            if(captured) return;
                            captured = true;
                            guarded(() -> {
                                ScreenUtils.saveScreenshot(data.child(imageName));
                                try{ loader.getClass().getField("buildProgress").setFloat(loader, 0f); }
                                catch(Exception error){ throw new RuntimeException(error); }
                            });
                        }
                    });
                }
                if(frames == 250){
                    check(bridgeOutput.getPayload() != null, "Live energy bridge chain did not deliver payload");
                    delivered = true;
                    bridgeOutput.takePayload();
                }
                if(frames == 260){
                    Vars.world.tile(25,40).setBlock(Blocks.copperWallLarge, Team.crux);
                    impactWall = Vars.world.build(25,40);
                    impactWall.health = impactWall.maxHealth = 2000f;
                    bridgeInput.handlePayload(bridgeInput, new mindustry.world.blocks.payloads.BuildPayload(Blocks.copperWallLarge, Team.sharded));
                }
                if(frames == 400){
                    check(delivered && impactWall.health < 2000f && bridgeOutput.getPayload() == null,
                        "Live collision failed or delivered destroyed cargo");
                    Log.info("PAYLOAD_CARGO_GL_PASS: constructor/deconstructor work shaders and sprites, sorted cargo construction/idle, driver-gold charge/flight/impact, native delivery and collision; screenshots @", data);
                    Core.app.exit();
                }
            });
        });
        mindustry.desktop.DesktopLauncher.main(args);
    }
}
