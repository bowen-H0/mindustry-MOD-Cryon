package cryon.Type;

import arc.graphics.g2d.Draw;
import arc.math.geom.Point2;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.gen.*;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.type.Item;
import mindustry.type.UnitType;
import mindustry.world.blocks.UnitTetherBlock;
import mindustry.world.blocks.payloads.*;
import mindustry.world.meta.Env;

/** A payload bay with one tethered carrier, or a directional payload receiving bay. */
public class PayloadCargoPlatform extends PayloadBlock {
    public final boolean loading;
    public UnitType unitType;
    public float unitBuildTime = 480f;
    public float payloadLimit = 2f * Vars.tilesize;

    public PayloadCargoPlatform(String name, boolean loading){
        super(name);
        this.loading = loading;
        size = 3;
        health = 420;
        solid = true;
        acceptsPayload = true;
        outputsPayload = !loading;
        rotate = !loading;
        rotateDraw = rotateDrawEditor = false;
        configurable = loading;
        saveConfig = loading;
        clearOnDoubleTap = loading;
        hasItems = false;
        hasLiquids = false;
        envEnabled |= Env.space;
        buildType = PayloadCargoBuild::new;
        if(loading){
            consumePower(1f);
            config(Point2.class, (PayloadCargoBuild build, Point2 offset) ->
                build.destination = Point2.pack(build.tileX() + offset.x, build.tileY() + offset.y));
            configClear((PayloadCargoBuild build) -> build.destination = -1);
        }
    }

    public class PayloadCargoBuild extends PayloadBlockBuild<Payload> implements UnitTetherBlock {
        public Unit drone;
        public int readUnitId = -1, destination = -1;
        public float buildProgress;

        public boolean isLoader(){ return loading; }

        public PayloadCargoBuild linked(){
            Building target = Vars.world.build(destination);
            return target instanceof PayloadCargoBuild && !((PayloadCargoBuild)target).isLoader()
                && target.team == team && target.isValid() ? (PayloadCargoBuild)target : null;
        }

        @Override public boolean acceptItem(Building source, Item item){ return false; }
        @Override public int acceptStack(Item item, int amount, Teamc source){ return 0; }
        @Override public boolean acceptPayload(Building source, Payload incoming){
            return enabled && payload == null && incoming != null && incoming.size() <= payloadLimit + 0.001f
                && source != null && source.team == team
                && (loading || source == this || source instanceof PayloadNode.PayloadNodeBuild);
        }
        @Override public Payload takePayload(){
            return !loading || hasArrived() ? super.takePayload() : null;
        }
        @Override public boolean shouldConsume(){ return loading && enabled && drone == null; }

        @Override public void updateTile(){
            super.updateTile();
            if(loading){
                if(readUnitId != -1){
                    drone = Groups.unit.getByID(readUnitId);
                    if(drone != null || !Vars.net.client()) readUnitId = -1;
                }
                if(drone != null && (!drone.isAdded() || drone.dead || drone.team != team)) drone = null;
                if(payload != null) moveInPayload();
                if(drone == null && efficiency > 0f){
                    buildProgress += edelta() / unitBuildTime;
                    if(buildProgress >= 1f && !Vars.net.client()){
                        drone = unitType.create(team);
                        ((BuildingTetherc)drone).building(this);
                        drone.set(x, y);
                        drone.rotation = 90f;
                        drone.add();
                        Call.unitTetherBlockSpawned(tile, drone.id);
                    }
                }
            }else if(enabled && payload != null){
                moveOutPayload();
            }
        }

        @Override public void spawned(int id){
            Fx.spawn.at(x, y);
            buildProgress = 0f;
            if(Vars.net.client()) readUnitId = id;
        }

        @Override public void draw(){
            float z = Draw.z();
            Draw.rect(block.region, x, y);
            drawPayload();
            Draw.z(z);
            if(loading && drone == null && buildProgress > 0f){
                // Construct switches shaders, so it must execute outside sorted vertex submission.
                float progress = buildProgress, warmup = efficiency, time = totalProgress();
                Draw.draw(Layer.blockOver, () ->
                    Drawf.construct(this, unitType.fullIcon, 0f, progress, warmup, time));
                Draw.z(z);
            }
        }

        @Override public boolean onConfigureBuildTapped(Building other){
            if(other == this){ configure(null); return false; }
            if(other instanceof PayloadCargoBuild && !((PayloadCargoBuild)other).isLoader() && other.team == team){
                if(destination == other.pos()) configure(null);
                else configure(new Point2(other.tileX() - tileX(), other.tileY() - tileY()));
                return false;
            }
            return true;
        }
        @Override public Point2 config(){
            return destination == -1 ? null : new Point2(Point2.x(destination) - tileX(), Point2.y(destination) - tileY());
        }
        @Override public void drawConfigure(){
            Drawf.square(x, y, block.size * Vars.tilesize / 2f + 1f, Pal.accent);
            PayloadCargoBuild target = linked();
            if(target != null){
                Drawf.square(target.x, target.y, target.block.size * Vars.tilesize / 2f + 1f, Pal.place);
                Drawf.dashLine(Pal.accent, x, y, target.x, target.y);
            }
        }

        @Override public void write(Writes write){
            super.write(write);
            write.i(drone == null ? readUnitId : drone.id);
            write.f(buildProgress);
            write.i(destination);
        }
        @Override public void read(Reads read, byte revision){
            super.read(read, revision);
            readUnitId = read.i();
            buildProgress = read.f();
            destination = read.i();
        }
    }
}
