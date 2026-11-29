package cryon.Features;

import arc.graphics.Pixmap;
import arc.graphics.PixmapIO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.editor.MapEditor;
import mindustry.game.Team;
import mindustry.io.MapIO;
import mindustry.world.Block;

/** One tile per PNG pixel, using native minimap colors and top-to-bottom image rows. */
public final class EditorSelectionImage{
    private static final int maxPixels = 4194304;
    private EditorSelectionImage(){}

    private static Pixmap image(int width, int height){
        if(width <= 0 || height <= 0 || (long)width * height > maxPixels) throw new IllegalArgumentException("Invalid image size");
        return new Pixmap(width, height);
    }
    private static int color(Block wall, Block floor, Block overlay, Team team){
        if(wall == Blocks.air && floor == Blocks.empty && overlay == Blocks.air) return 0;
        return MapIO.colorFor(wall, floor, overlay, team);
    }

    public static byte[] encode(Pixmap image) throws IOException{
        PixmapIO.PngWriter writer = new PixmapIO.PngWriter();
        try{
            writer.setFlipY(false);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            writer.write(bytes, image);
            return bytes.toByteArray();
        }finally{ writer.dispose(); }
    }

    public static Pixmap create(MapEditor editor, int x1, int y1, int x2, int y2, EditorClipboard.Options layers){
        if(editor == null || Vars.state.isGame()) throw new IllegalStateException("Not editing a map");
        int left = Math.max(0, Math.min(x1, x2)), bottom = Math.max(0, Math.min(y1, y2));
        int right = Math.min(editor.width() - 1, Math.max(x1, x2)), top = Math.min(editor.height() - 1, Math.max(y1, y2));
        Pixmap result = image(right - left + 1, top - bottom + 1);
        for(int y = bottom; y <= top; y++) for(int x = left; x <= right; x++){
            var tile = editor.tile(x, y);
            Block wall = tile.block();
            if(layers.excluded.contains(wall) || !(wall.isStatic() ? layers.terrain : layers.blocks)) wall = Blocks.air;
            Block floor = layers.floors && !layers.excluded.contains(tile.floor()) ? tile.floor() : Blocks.empty;
            Block overlay = layers.floors && !layers.excluded.contains(tile.overlay()) ? tile.overlay() : Blocks.air;
            result.set(x - left, top - y, color(wall, floor, overlay, tile.team()));
        }
        return result;
    }

    public static Pixmap create(EditorClipboard.Plan plan, int anchorX, int anchorY){
        Pixmap result = image(plan.width, plan.height);
        for(var cell : plan.cells){
            Block wall = plan.wallVisible(cell.source.wall) ? cell.source.wall : Blocks.air;
            Block floor = plan.copiesFloor(cell) ? cell.source.floor : Blocks.empty;
            Block overlay = plan.copiesOverlay(cell) ? cell.source.overlay : Blocks.air;
            result.set(cell.x - anchorX, plan.height - 1 - (cell.y - anchorY), color(wall, floor, overlay, Team.derelict));
        }
        for(var building : plan.buildings){
            int low = -(building.block.size - 1) / 2, high = building.block.size / 2;
            int pixel = color(building.block, Blocks.empty, Blocks.air, building.team());
            for(int dy = low; dy <= high; dy++) for(int dx = low; dx <= high; dx++){
                int x = building.x + dx - anchorX, y = building.y + dy - anchorY;
                if(x >= 0 && y >= 0 && x < plan.width && y < plan.height) result.set(x, plan.height - 1 - y, pixel);
            }
        }
        return result;
    }
}
