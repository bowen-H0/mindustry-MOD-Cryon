import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.struct.FloatSeq;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.entities.bullet.BulletType;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.payloads.UnitPayload;
import mindustry.world.blocks.units.Reconstructor;
import mindustry.world.consumers.ConsumeItems;

/** Packaged T3->T4->T5 manufacture, research, native weapon volleys, damage and persistence. */
public class MolybdeniteCheck{
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void ticks(Building build,int count){
        for(int i=0;i<count;i++){Time.delta=1f;Time.time++;build.updateConsumption();build.updateTile();}
    }
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team:new Team[]{Team.sharded,Team.crux}){
            team.data().tree().clear();for(Unit unit:Groups.unit)if(unit.team==team)team.data().tree().insert(unit);
        }
    }
    public static void main(String[] args){try{test();System.exit(0);}catch(Throwable error){error.printStackTrace();System.exit(1);}}
    static void test()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi("/tmp/molybdenite-check"));Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        var mod=Vars.mods.locateMod("cryon");check(mod!=null&&!mod.hasContentErrors(),"Packaged content errors");
        ClassLoader loader=mod.main.getClass().getClassLoader();
        for(UnitType type:Vars.content.units())type.uiIcon=new arc.graphics.g2d.TextureRegion();
        loader.loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
        loader.loadClass("cryon.Features.PlanetTraits").getMethod("configure").invoke(null);
        UnitType t3=Vars.content.unit("cryon-nitrum"),t4=Vars.content.unit("cryon-hematites"),t5=Vars.content.unit("cryon-aravis-molybdenite");
        check(t5!=null&&t5.constructor.get() instanceof Mechc,"T5 not a native mech");
        check(t5.health>t4.health&&t5.armor>t4.armor&&t5.hitSize>t4.hitSize,"T5 durability/size does not advance");
        check(t5.techNode!=null&&t5.techNode.parent.content.name.equals("cryon-aravis-ultimate-mech-reconstructor"),"T5 research not attached to its production tier");
        check(t5.shownPlanets.contains(Vars.content.planet("cryon-aravis")),"T5 missing from Aravis");
        check(t5.supportsEnv(mindustry.world.meta.Env.terrestrial|mindustry.world.meta.Env.scorching),"T5 lacks native heat compatibility");
        StatusEffect heat=(StatusEffect)loader.loadClass("cryon.Content.PlanetEnvironmentStatuses").getField("heatStress").get(null);
        check(t5.immunities.contains(heat),"T5 lacks heat adaptation");
        check(t5.targetAir&&t5.targetGround,"T5 target layers incorrect");
        check(t5.weapons.size==2&&!t5.weapons.first().alternate,"T5 missing paired simultaneous cannons");
        BulletType pellet=t5.weapons.first().bullet;
        check(pellet.getClass().getSimpleName().equals("DragonBreathBulletType"),"Wrong projectile class");
        check(pellet.collidesAir&&pellet.collidesGround&&pellet.collidesTiles&&!pellet.collidesTeam,"Wrong pellet collision layers");
        check(pellet.status==StatusEffects.burning&&pellet.statusDuration>=300f&&!pellet.pierce&&!pellet.pierceBuilding,"Wrong burn/pierce behavior");
        float fullDps=0f;
        for(Weapon weapon:t5.weapons){
            check(weapon.rotate&&weapon.rotationLimit>0f,"Independent cannons cannot converge on a target");
            fullDps+=weapon.shoot.shots*(weapon.bullet.damage+weapon.bullet.splashDamage)*60f/weapon.reload;
        }
        check(pellet.damage==30f&&pellet.splashDamage==9f&&Math.abs(fullDps-936f)<0.001f&&pellet.range>=349f&&pellet.buildingDamageMultiplier<=1f,"T5 damage balance or retained range changed");
        FloatSeq angles=new FloatSeq();t5.weapons.first().shoot.shoot(0,(x,y,angle,delay,mover)->angles.add(angle),null);
        check(angles.size==10&&Math.min(angles.get(0),angles.get(9))<-10f&&Math.max(angles.get(0),angles.get(9))>10f,"Dragon Breath is not a broad pellet fan");
        Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.unitCap=100;Vars.state.rules.canGameOver=false;
        Vars.state.rules.fire=true;
        Vars.world.loadGenerator(150,120,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.setDeltaProvider(()->1f);Time.delta=1f;
        // Both new production steps must use their native recipes, including required materials.
        UnitType[] from={t3,t4},to={t4,t5};
        String[] buildings={"aravis-heavy-mech-reconstructor","aravis-ultimate-mech-reconstructor"};
        for(int i=0;i<2;i++){
            final int tier=i;
            Reconstructor factory=(Reconstructor)Vars.content.block("cryon-"+buildings[i]);
            check(factory!=null&&factory.techNode!=null,"Missing factory/research "+buildings[i]);
            check(factory.upgrades.contains(pair->pair[0]==from[tier]&&pair[1]==to[tier]),"Wrong native upgrade route");
            int x=25+i*35;Vars.world.tile(x,25).setBlock(factory,Team.sharded);
            var build=(Reconstructor.ReconstructorBuild)Vars.world.build(x,25);
            build.payload=new UnitPayload(from[i].create(Team.sharded));build.power.status=1f;
            ConsumeItems recipe=factory.findConsumer(c->c instanceof ConsumeItems);
            check(recipe!=null&&factory.hasLiquids,"Missing recipe or optional water cooling");
            ticks(build,120);check(build.progress==0f,"Factory progressed without required materials");
            for(var cost:recipe.items)build.items.add(cost.item,cost.amount);
            // A dry factory must operate; no water is needed for the baseline recipe.
            ticks(build,180);check(build.progress>0,"Factory cannot run without optional coolant");
            float dryProgress=build.progress;
            build.liquids.add(Liquids.water,30f);ticks(build,60);
            check(build.progress-dryProgress>80f,"Water did not speed up reconstruction");
            build.liquids.clear();
            for(int tick=0;tick<(int)factory.constructTime+10 && build.payload!=null && build.payload.unit.type==from[i];tick++) ticks(build,1);
            check(build.payload!=null&&build.payload.unit.type==to[i],"Native reconstruction failed "+buildings[i]);
            for(var cost:recipe.items)check(build.items.get(cost.item)==0,"Recipe failed to consume "+cost.item);
        }
        Unit shooter=t5.spawn(Team.sharded,400,500);shooter.rotation=0f;
        shooter.aimX=560f;shooter.aimY=500f;shooter.isShooting=true;
        Groups.bullet.clear();
        for(var mount:shooter.mounts){mount.reload=0f;mount.shoot=true;mount.aimX=560f;mount.aimY=500f;mount.weapon.update(shooter,mount);}
        check(Groups.bullet.size()==20,"Twin native weapons did not emit 20 pellets: "+Groups.bullet.size());
        Unit enemy=UnitTypes.dagger.spawn(Team.crux,550,500);enemy.health=enemy.maxHealth=2000f;
        Unit friend=UnitTypes.dagger.spawn(Team.sharded,555,500);index();
        float enemyHealth=enemy.health,friendHealth=friend.health;
        Bullet bullet=pellet.create(shooter,shooter.team,enemy.x,enemy.y,0f);
        pellet.hitEntity(bullet,enemy,enemy.health);pellet.hit(bullet,enemy.x,enemy.y);Time.update();
        check(enemy.health<enemyHealth-25f&&enemy.hasEffect(StatusEffects.burning),"Pellet did not damage and burn enemy");
        check(friend.health==friendHealth,"Pellet splash damaged same-team unit");
        // Real native unit collisions must stop the pellet at its first target.
        Unit heavy=UnitTypes.reign.spawn(Team.crux,600,550);heavy.health=heavy.maxHealth=100000f;
        Unit second=UnitTypes.dagger.spawn(Team.crux,640,550);second.health=second.maxHealth=2000f;index();
        Bullet stopped=pellet.create(shooter,shooter.team,heavy.x,heavy.y,0f);
        stopped.collision(heavy,heavy.x,heavy.y);Time.update();
        check(!stopped.isAdded()&&heavy.health<100000f,"Pellet did not stop on first ground unit");
        check(second.health==2000f,"Pellet damaged a unit behind its first target outside splash range");

        Vars.world.tile(85,60).setBlock(Blocks.surgeWall,Team.crux);
        Vars.world.tile(89,60).setBlock(Blocks.surgeWall,Team.crux);
        Building wall=Vars.world.build(85,60),rearWall=Vars.world.build(89,60);
        float wallHealth=wall.health,rearHealth=rearWall.health;
        Bullet buildingRound=pellet.create(shooter,shooter.team,wall.x-24f,wall.y,0f);
        for(int tick=0;tick<12&&buildingRound.isAdded();tick++){
            buildingRound.lastX=buildingRound.x;buildingRound.lastY=buildingRound.y;buildingRound.update();Time.update();
        }
        check(wall.health<wallHealth&&!buildingRound.isAdded(),"Pellet did not stop on first building");
        check(rearWall.health==rearHealth,"Pellet pierced into the rear building");
        System.out.println("Molybdenite raw volley DPS="+fullDps+", projectile range="+pellet.range);

        SaveIO.write(new Fi("/tmp/molybdenite-check.msav"));SaveIO.load(new Fi("/tmp/molybdenite-check.msav"));
        check(Groups.unit.contains(unit->unit.type==t5&&unit.team==Team.sharded),"T5 did not survive native save/load");
        System.out.println("MOLYBDENITE_CHECK_OK: T5 mech, Aravis research/heat, complete upgrade recipes/cooling/resources, twin 20-pellet volley, balanced damage, no unit/building penetration, burning/friendly safety and save/load");
    }
}
