package cryon.Content;

import cryon.Type.GammaCrystalWall;
import cryon.Type.PerfectLatticeWall;
import mindustry.type.*;

public final class CrystalDefense{
    public static GammaCrystalWall gammaWall, gammaWallLarge;
    public static PerfectLatticeWall latticeWall, latticeWallLarge;
    public static void load(){
        gammaWall = new GammaCrystalWall("gamma-crystal-wall", 1);
        gammaWall.requirements(Category.defense, ItemStack.with(CryonItems.gammaCrystal, 8));
        gammaWallLarge = new GammaCrystalWall("gamma-crystal-wall-large", 2);
        gammaWallLarge.requirements(Category.defense, ItemStack.with(CryonItems.gammaCrystal, 32));
        latticeWall = new PerfectLatticeWall("perfect-lattice-wall", 1);
        latticeWall.requirements(Category.defense, ItemStack.with(CryonItems.perfectLattice, 6));
        latticeWallLarge = new PerfectLatticeWall("perfect-lattice-wall-large", 2);
        latticeWallLarge.requirements(Category.defense, ItemStack.with(CryonItems.perfectLattice, 24));
    }
}
