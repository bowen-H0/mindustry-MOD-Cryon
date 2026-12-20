package cryon.Type;

/** Integrated powered toroidal-field coils. Power loss immediately removes the TF field. */
public class TFVacuumSegment extends VacuumSegment {
    public TFVacuumSegment(String name){
        super(name);
        toroidalField = 2f;
        hasPower = true;
        consumePower(3f);
    }
}
