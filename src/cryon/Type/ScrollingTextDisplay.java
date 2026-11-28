package cryon.Type;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.geom.Rect;
import arc.scene.ui.layout.Scl;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import mindustry.graphics.Layer;
import mindustry.graphics.Drawf;
import mindustry.gen.Icon;
import mindustry.ui.Fonts;
import mindustry.ui.Styles;
import mindustry.entities.units.BuildPlan;
import arc.util.Eachable;
import mindustry.world.blocks.logic.MessageBlock;

/** An editable marquee using the native message editor, networking and serialization. */
public class ScrollingTextDisplay extends MessageBlock{
    public float scrollSpeed = 0.22f;
    public float displayWidth = 64f, displayHeight = 10f;

    public ScrollingTextDisplay(String name){
        super(name);
        size = 2;
        rotate = true;
        // The narrow panel overhangs a small central mounting footprint.
        clipSize = 96f;
        fullOverride = this.name + "-bar";
        saveConfig = copyConfig = true;
        buildType = ScrollingTextDisplayBuild::new;
        config(Integer.class, (ScrollingTextDisplayBuild build, Integer direction) -> {
            if(accessible()) build.rotation = Math.floorMod(direction, 4);
        });
    }

    @Override
    public void load(){
        super.load();
        region = Core.atlas.find(name + "-bar");
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        Draw.rect(region, plan.drawx(), plan.drawy(), displayWidth, displayHeight, plan.rotation * 90f);
    }

    private void drawTrim(float x, float y, float angle, Color color){
        float dx = Mathf.cosDeg(angle), dy = Mathf.sinDeg(angle);
        float stroke = Lines.getStroke();
        Draw.color(color, 0.8f);
        Lines.stroke(0.28f);
        for(int side = -1; side <= 1; side += 2){
            float cx = x - dy * side * 3.4f, cy = y + dx * side * 3.4f;
            float half = displayWidth / 2f - 5f;
            Lines.line(cx - dx * half, cy - dy * half, cx + dx * half, cy + dy * half);
        }
        Draw.color(color);
        Fill.circle(x - dx * (displayWidth / 2f - 2f), y - dy * (displayWidth / 2f - 2f), 0.45f);
        Lines.stroke(stroke);
        Draw.reset();
    }

    public class ScrollingTextDisplayBuild extends MessageBuild{
        private final Rect clip = new Rect();
        private final GlyphLayout layout = new GlyphLayout();
        private final Color savedColor = new Color();
        private FontCache textCache;
        private String sourceText = "", line = "";

        @Override
        public void draw(){
            float z = Draw.z();
            Draw.z(Layer.block);
            Drawf.shadow(region, x - 0.65f, y - 0.8f, displayWidth, displayHeight, rotdeg());
            Draw.rect(region, x, y, displayWidth, displayHeight, rotdeg());
            drawTrim(x, y, rotdeg(), team.color);
            Draw.draw(Layer.blockOver, this::drawMarquee);
            Draw.z(z);
        }

        @Override
        public void buildConfiguration(Table table){
            super.buildConfiguration(table);
            table.button(Icon.rotate, Styles.cleari, () -> configure((rotation + 1) % 4)).size(40f);
        }

        private void drawMarquee(){
            if(message.length() == 0) return;
            if(!sourceText.contentEquals(message)){
                sourceText = message.toString();
                line = sourceText.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
            }

            float width = displayWidth - 10f, height = 5.5f;
            float clipWidth = rotation % 2 == 0 ? width : height;
            float clipHeight = rotation % 2 == 0 ? height : width;
            clip.set(x - clipWidth / 2f, y - clipHeight / 2f, clipWidth, clipHeight);
            if(!ScissorStack.pushWorld(clip)) return;

            Font font = Fonts.def;
            float scaleX = font.getData().scaleX, scaleY = font.getData().scaleY;
            boolean integer = font.usesIntegerPositions(), markup = font.getData().markupEnabled;
            savedColor.set(font.getColor());
            try{
                // Disable markup so user text cannot override the owning team's color.
                font.getData().markupEnabled = false;
                font.getData().setScale(0.18f / Scl.scl(1f));
                font.setUseIntegerPositions(false);
                font.setColor(team.color);
                layout.setText(font, line);
                float travel = layout.width + width + 3f;
                float offset = Mathf.mod(Time.time * scrollSpeed, travel);
                if(textCache == null) textCache = new FontCache(font, false);
                textCache.setText(layout, width / 2f - offset, layout.height / 2f);
                // Rotate glyph geometry as well as the panel, without changing the shared batch transform.
                float cos = Mathf.cosDeg(rotdeg()), sin = Mathf.sinDeg(rotdeg());
                for(int page = 0; page < font.getRegions().size; page++){
                    float[] vertices = textCache.getVertices(page);
                    for(int i = 0; i < textCache.getVertexCount(page); i += 6){
                        float vx = vertices[i], vy = vertices[i + 1];
                        vertices[i] = x + vx * cos - vy * sin;
                        vertices[i + 1] = y + vx * sin + vy * cos;
                    }
                }
                textCache.draw();
            }finally{
                Draw.flush();
                font.getData().setScale(scaleX, scaleY);
                font.getData().markupEnabled = markup;
                font.setUseIntegerPositions(integer);
                font.setColor(savedColor);
                ScissorStack.pop();
                Draw.reset();
            }
        }

        @Override
        public void drawSelect(){
            // The text is displayed on the screen itself; keep selection free of a second label.
        }
    }
}
