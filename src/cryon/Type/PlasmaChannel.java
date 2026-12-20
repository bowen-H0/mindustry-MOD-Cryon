package cryon.Type;

import arc.math.geom.Vec2;
import mindustry.Vars;
import mindustry.gen.Building;
import cryon.Type.VacuumSegment.VacuumSegmentBuild;

/** Physical centerline through one chamber, ending exactly at shared footprint boundaries. */
public final class PlasmaChannel {
    public final VacuumSegmentBuild owner;
    public VacuumSegmentBuild entry, exit;
    public final Vec2 start = new Vec2(), end = new Vec2();
    public final float[] ports = new float[16];
    public int portCount;

    public PlasmaChannel(VacuumSegmentBuild owner, VacuumSegmentBuild entry, VacuumSegmentBuild exit){
        this.owner = owner;
        this.entry = entry; this.exit = exit;
        start.set(owner.x, owner.y); end.set(owner.x, owner.y);
        if(entry != null) port(owner, entry, start);
        if(exit != null) port(owner, exit, end);
        Vec2 point = new Vec2();
        for(Building other : owner.proximity) if(owner.connects(other) && portCount < ports.length / 2){
            port(owner, other, point);
            ports[portCount * 2] = point.x - owner.x;
            ports[portCount * 2 + 1] = point.y - owner.y;
            portCount++;
        }
    }

    public static Vec2 port(Building a, Building b, Vec2 out){
        int direction = VacuumSegment.connectionDirection(a.tileX(), a.tileY(), a.block.size,
                b.tileX(), b.tileY(), b.block.size);
        int xmin = Math.max(a.tileX() - (a.block.size - 1) / 2, b.tileX() - (b.block.size - 1) / 2);
        int xmax = Math.min(a.tileX() + a.block.size / 2, b.tileX() + b.block.size / 2);
        int ymin = Math.max(a.tileY() - (a.block.size - 1) / 2, b.tileY() - (b.block.size - 1) / 2);
        int ymax = Math.min(a.tileY() + a.block.size / 2, b.tileY() + b.block.size / 2);
        float half = a.block.size * Vars.tilesize / 2f;
        if(direction == 0 || direction == 2)
            return out.set(a.x + (direction == 0 ? half : -half), (ymin + ymax) * Vars.tilesize / 2f);
        return out.set((xmin + xmax) * Vars.tilesize / 2f, a.y + (direction == 1 ? half : -half));
    }

    /** A quadratic bend is straight for opposite ports and smoothly rounds a corner. */
    public Vec2 sample(float t, Vec2 out){
        float u = 1f - t;
        return out.set(u * u * start.x + 2f * u * t * owner.x + t * t * end.x,
                u * u * start.y + 2f * u * t * owner.y + t * t * end.y);
    }

    /** Same boundary state from both sides, based on actual local particle amount and energy. */
    public float intensity(float t){
        float center = strength(owner.plasma);
        float first = entry == null ? center : boundaryStrength(center, strength(entry.plasma));
        float last = exit == null ? center : boundaryStrength(center, strength(exit.plasma));
        return t < 0.5f ? first + (center - first) * t * 2f : center + (last - center) * (t - 0.5f) * 2f;
    }

    private static float boundaryStrength(float a, float b){
        // A hot neighbor must not draw plasma inside a cell that contains none.
        return a + b > 0f ? 2f * a * b / (a + b) : 0f;
    }

    public static float strength(PlasmaCore core){
        return Math.min(1f, Math.max(0f, (core.temperature - 0.5f) / 14.5f)) * Math.min(1f, core.amount() / 4f);
    }

    public float temperature(float t){
        float center = owner.plasma.temperature;
        float first = entry == null ? center : boundaryTemperature(owner.plasma, entry.plasma);
        float last = exit == null ? center : boundaryTemperature(owner.plasma, exit.plasma);
        return t < 0.5f ? first + (center - first) * t * 2f : center + (last - center) * (t - 0.5f) * 2f;
    }

    private static float boundaryTemperature(PlasmaCore a, PlasmaCore b){
        float amount = a.amount() + b.amount();
        return amount > 0f ? (a.energy() + b.energy()) / amount : 0f;
    }
}
