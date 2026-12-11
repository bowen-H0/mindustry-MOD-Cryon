package cryon.Type;

import mindustry.world.blocks.defense.Wall;

/** A one-health lattice completely rejects individual damage applications below the threshold. */
public class PerfectLatticeWall extends Wall{
    public float absorptionThreshold = 50f;
    public PerfectLatticeWall(String name, int footprint){
        super(name);
        size = footprint;
        health = 1;
        armor = 0f;
        flashHit = true;
        buildType = PerfectLatticeWallBuild::new;
    }
    public class PerfectLatticeWallBuild extends WallBuild{
        @Override public void damage(float amount){
            if(amount < absorptionThreshold) return;
            super.damage(amount);
        }
    }
}
