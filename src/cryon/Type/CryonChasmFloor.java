package cryon.Type;

import arc.Core;
import arc.Events;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import cryon.Features.ChasmTerrainRenderer;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.EventType.DisposeEvent;
import mindustry.graphics.CacheLayer;
import mindustry.graphics.Shaders;
import mindustry.world.Tile;
import mindustry.world.blocks.environment.Floor;

/** Space-like collision with an independently masked, parallax geothermal landscape below it. */
public class CryonChasmFloor extends Floor{
    private static DepthLayer depths;

    public CryonChasmFloor(String name){
        super(name, 0);
        solid = true;
        placeableOn = false;
        canShadow = false;
        drawEdgeOut = false;
        supportsOverlay = false;
        allowCorePlacement = false;
        mapColor.set(Color.black);
        if(!Vars.headless){
            if(depths == null){
                depths = new DepthLayer();
                CacheLayer.add(CacheLayer.normal.id, depths);
            }
            cacheLayer = depths;
        }
    }

    @Override public void load(){
        super.load();
        region = Core.atlas.find(name + "-black");
        variantRegions = new TextureRegion[]{region};
        uiIcon = fullIcon = region;
        mapColor.set(Color.black);
    }

    @Override public void loadIcon(){
        super.loadIcon();
        uiIcon = fullIcon = Core.atlas.find(name + "-black");
    }

    @Override public TextureRegion[] icons(){
        return new TextureRegion[]{Core.atlas.find(name + "-black")};
    }

    @Override public void drawBase(Tile tile){
        // One solid mask, with no per-tile rock texture. The shader supplies the whole landscape.
        // If background loading fails, leave a quiet dark opening rather than a tiled icon.
        Draw.color(mapColor);
        Draw.rect(Core.atlas.white(), tile.worldx(), tile.worldy(), Vars.tilesize, Vars.tilesize);
        Draw.color();
    }

    private static class DepthLayer extends CacheLayer.ShaderLayer{
        private ChasmTerrainRenderer terrain;
        private boolean failed, buffering;

        DepthLayer(){
            // The same non-liquid shader cache used by native space.
            super(null, false);
            Events.on(DisposeEvent.class, event -> {
                if(shader != null){ shader.dispose(); shader = null; }
                if(terrain != null){ terrain.dispose(); terrain = null; }
            });
        }

        private boolean resources(){
            if(failed) return false;
            if(shader != null) return true;
            try{
                terrain = new ChasmTerrainRenderer();
                shader = new Shaders.SpaceShader("cryon-chasm"){
                    @Override public void apply(){
                        setUniformi("u_texture", 0);
                        setUniformi("u_depth", 1);
                        setUniformf("u_resolution", Vars.renderer.effectBuffer.getWidth(), Vars.renderer.effectBuffer.getHeight());
                        terrain.texture().bind(1);
                        Vars.renderer.effectBuffer.getTexture().bind(0);
                    }
                };
                return true;
            }catch(RuntimeException error){
                failed = true;
                if(terrain != null){ terrain.dispose(); terrain = null; }
                Log.err("[Cryon] Chasm background unavailable; retaining a dark opening.", error);
                return false;
            }
        }

        @Override public void begin(){
            buffering = Vars.renderer.animateWater && resources();
            if(buffering){
                terrain.render(Vars.renderer.effectBuffer.getWidth(), Vars.renderer.effectBuffer.getHeight());
                super.begin();
            }
        }

        @Override public void end(){
            if(buffering) super.end();
            buffering = false;
        }
    }
}
