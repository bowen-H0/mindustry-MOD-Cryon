package cryon.Type;

import cryon.Features.OrbitalTargeting;
import mindustry.world.blocks.defense.turrets.PowerTurret;

/** Native power turret with explicit access to orbital aircraft as well as ordinary targets. */
public class OrbitalPowerTurret extends PowerTurret{
    public OrbitalPowerTurret(String name){super(name);buildType=OrbitalPowerTurretBuild::new;}
    @Override public void setStats(){super.setStats();stats.add(OrbitalItemTurret.targetsOrbit,true);}
    public class OrbitalPowerTurretBuild extends PowerTurretBuild{
        @Override protected void findTarget(){OrbitalTargeting.run(super::findTarget);}
        @Override protected boolean validateTarget(){return OrbitalTargeting.test(super::validateTarget);}
    }
}
