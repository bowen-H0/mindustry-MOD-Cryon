import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.I18NBundle;
import arc.util.io.*;
import java.io.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.Building;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.logic.MessageBlock;

/** Integration check of packaged content, native editing, saves and schematic text. */
public class ScrollingTextDisplayCheck{
    static void check(boolean value, String message){if(!value) throw new AssertionError(message);}

    public static void main(String[] args) throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/scrolling-text-display-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        Block block = Vars.content.block("cryon-aravis-text-display");
        check(block instanceof MessageBlock && block.size == 2, "Missing 2x2 editable display");
        check(block.rotate && block.getClass().getField("displayWidth").getFloat(block) >= 64f,
                "Missing long rotating decorative panel");
        for(Block entry : Vars.content.blocks()) entry.uiIcon = new arc.graphics.g2d.TextureRegion();
        ClassLoader loader = Vars.mods.locateMod("cryon").main.getClass().getClassLoader();
        loader.loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);
        check(block.techNode != null && block.techNode.parent.content.name.equals("cryon-aeolian-node"), "Missing research parent");
        check(block.shownPlanets.contains(Vars.content.planet("cryon-aravis")), "Missing Aravis ownership");

        Vars.logic = new Logic(); Vars.state.rules = new Rules();
        Vars.world.loadGenerator(40, 40, tiles -> {
            for(int x = 0; x < 40; x++) for(int y = 0; y < 40; y++)
                tiles.set(x, y, new Tile(x, y, Blocks.sand, Blocks.air, Blocks.air));
        });
        Vars.world.tile(20, 20).setBlock(block, Team.sharded);
        Building display = Vars.world.build(20, 20);
        String text = "阿拉维斯 [red] 前线\nAravis 123";
        display.configured(null, text);
        check(text.equals(display.config()), "Chinese, markup or multiline edit lost");
        for(int direction = 0; direction < 4; direction++){
            display.configured(null, direction);
            check(display.rotation == direction && text.equals(display.config()), "Rotation lost direction or text");
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        display.writeAll(Writes.get(new DataOutputStream(bytes)));
        display.configured(null, "changed");
        display.configured(null, 0);
        display.readAll(Reads.get(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))), display.version());
        check(text.equals(display.config()) && display.rotation == 3, "Save roundtrip lost text or direction");
        display.changeTeam(Team.crux);
        check(display.team == Team.crux && text.equals(display.config()), "Team change lost text");
        display.wasVisible = true; block.unlock();
        Vars.schematics = new Schematics();
        Schematic schematic = Schematics.readBase64(Vars.schematics.writeBase64(Vars.schematics.create(20, 20, 21, 21)));
        check(schematic.tiles.size == 1 && text.equals(schematic.tiles.first().config), "Schematic lost text");
        check(schematic.tiles.first().rotation == 3, "Schematic lost direction");
        display.configured(null, "");
        check("".equals(display.config()), "Cannot clear display");
        System.out.println("SCROLLING_TEXT_DISPLAY_PASS: packaged content, Aravis research, editing, saves, team changes and schematics");
    }
}
