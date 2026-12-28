package cryon.Type;

import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.gl.Shader;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Tmp;
import arc.util.Nullable;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.game.EventType.DisposeEvent;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.world.blocks.defense.turrets.TractorBeamTurret;

public class RepulsionTurret extends TractorBeamTurret{
    // Created lazily while drawing; content parsing must allow it to be absent.
    private @Nullable Shader inverse;

    public RepulsionTurret(String name){
        super(name);
        // Vec2.limit squares its argument, so a negative cap still pulls.
        force = scaledForce = 0f;
        buildType = RepulsionBuild::new;
    }

    private TractorBeamTurret parallax(){
        return (TractorBeamTurret)Blocks.parallax;
    }

    private void beginInverse(float amount){
        if(inverse == null){
            inverse = new Shader(Vars.tree.get("shaders/eon-barrier.vert"), Vars.tree.get("shaders/repulsion.frag"));
            Events.on(DisposeEvent.class, event -> inverse.dispose());
        }
        Draw.shader(inverse);
        inverse.bind();
        inverse.setUniformf("u_amount", amount);
        arc.graphics.Color tint = parallax().laserColor;
        inverse.setUniformf("u_tint", tint.r, tint.g, tint.b);
    }

    public class RepulsionBuild extends TractorBeamBuild{
        @Override
        public void updateTile(){
            boolean activating = activationTimer > 0f;
            super.updateTile();
            if(activating || !any || target == null) return;

            TractorBeamTurret source = parallax();
            float cap = source.force + (1f - target.dst(this) / range) * source.scaledForce;
            target.impulseNet(Tmp.v1.set(target).sub(this).limit(cap * efficiency * delta()));
        }

        @Override
        public void draw(){
            Draw.rect(baseRegion, x, y);
            Drawf.shadow(region, x - size / 2f, y - size / 2f, rotation - 90f);
            Draw.draw(Draw.z(), () -> {
                beginInverse(0f);
                Draw.rect(region, x, y, rotation - 90f);
                Draw.shader();
            });

            if(!any || isPayload()) return;
            Draw.draw(Layer.bullet, () -> {
                TractorBeamTurret source = parallax();
                float angle = angleTo(lastX, lastY);
                beginInverse(Mathf.absin(4f, 0.6f));
                Drawf.laser(source.laser, source.laserStart, source.laserEnd,
                    x + Angles.trnsx(angle, shootLength), y + Angles.trnsy(angle, shootLength),
                    lastX, lastY, strength * efficiency * laserWidth, false);
                Draw.shader();
            });
        }
    }
}
