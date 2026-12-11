package cryon.Type;

import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.gen.UnitEntity;

/** Compatibility decoder only: projections from old saves disappear without affecting their source. */
public class DimensionProjectionEntity extends UnitEntity{
    public static int entityId;
    private int sourceId=-1, fieldId=-1, sector=1;
    @Override public int classId(){return entityId;}
    @Override public void update(){if(!Vars.net.client())remove();}
    @Override public void draw(){}
    @Override public void write(Writes out){super.write(out);out.i(sourceId);out.i(fieldId);out.i(sector);}
    @Override public void read(Reads in){super.read(in);sourceId=in.i();fieldId=in.i();sector=in.i();}
    @Override public void writeSync(Writes out){super.writeSync(out);out.i(sourceId);out.i(fieldId);out.i(sector);}
    @Override public void readSync(Reads in){super.readSync(in);sourceId=in.i();fieldId=in.i();sector=in.i();}
}
