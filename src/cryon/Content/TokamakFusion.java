package cryon.Content;

import cryon.Type.*;
import mindustry.content.Items;
import mindustry.type.Category;
import mindustry.world.meta.Env;
import mindustry.world.meta.BuildVisibility;
import static mindustry.type.ItemStack.with;

/** Modular fusion chamber, intentionally separate from the existing deuterium reactor. */
public final class TokamakFusion {
    public static VacuumSegment vacuumSegment;
    public static TFVacuumSegment tfVacuumSegment;
    public static DivertorSegment divertorSegment;
    public static FusionMagnet pfCoil, centralSolenoid;
    public static VacuumFuelInjector fuelInjector;
    public static RadiofrequencyHeater radiofrequencyHeater;

    private static void build(FusionBlock block, int alloy, int nickel, int silicon){
        block.disabled = true;
        block.envEnabled |= Env.space;
        block.requirements(Category.power, BuildVisibility.hidden, with(CryonItems.cryoAlloy, alloy,
                CryonItems.nickel, nickel, Items.silicon, silicon));
    }
    public static void load(){
        vacuumSegment = new VacuumSegment("vacuum-segment");
        build(vacuumSegment, 8, 12, 5);
        tfVacuumSegment = new TFVacuumSegment("tf-vacuum-segment");
        build(tfVacuumSegment, 15, 20, 15);
        pfCoil = new FusionMagnet("pf-field-coil", FusionMagnet.Kind.pf);
        build(pfCoil, 30, 40, 30);
        centralSolenoid = new FusionMagnet("central-solenoid", FusionMagnet.Kind.cs);
        build(centralSolenoid, 50, 60, 50);
        fuelInjector = new VacuumFuelInjector("vacuum-fuel-injector");
        build(fuelInjector, 15, 20, 20);
        radiofrequencyHeater = new RadiofrequencyHeater("radiofrequency-heater");
        build(radiofrequencyHeater, 40, 30, 50);
        divertorSegment = new DivertorSegment("divertor-segment");
        build(divertorSegment, 20, 30, 15);
    }
}
