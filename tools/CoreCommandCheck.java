import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.math.geom.Vec2;
import arc.util.*;
import mindustry.*;
import mindustry.ai.types.*;
import mindustry.content.*;
import mindustry.core.Logic;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.SaveIO;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

/** Integration regression against the packaged mod and native v157 entities. */
public class CoreCommandCheck{
    static Building processor, backup;
    static ClassLoader modLoader;
    static void check(boolean ok, String message){ if(!ok) throw new AssertionError(message); }
    static void index(){
        Vars.state.teams.updateTeamStats();
        for(Team team : new Team[]{Team.sharded, Team.crux, Team.green}){
            team.data().tree().clear();
            for(Unit unit : Groups.unit) if(unit.team == team) team.data().tree().insert(unit);
        }
    }
    static void run(int ticks){
        for(int i = 0; i < ticks; i++){
            Time.delta = 1f; Time.time += 1f;
            processor.updateTile(); if(backup != null && backup.isValid()) backup.updateTile();
        }
    }
    static boolean engineer(Unit unit){ return unit.team == Team.sharded && unit.flag >= 7300000000000d && unit.isValid() && !unit.dead; }
    static int engineers(){ int count = 0; for(Unit unit : Groups.unit) if(engineer(unit)) count++; return count; }
    static Unit engineer(String name){
        for(Unit unit : Groups.unit) if(engineer(unit) && unit.type.name.equals("cryon-" + name)) return unit;
        throw new AssertionError("Missing engineer " + name);
    }
    static boolean soldier(Unit unit){ return unit.controller().getClass().getSimpleName().equals("SoldierAI"); }
    public static void main(String[] args){
        try{ test(); System.out.println("CORE_COMMAND_CHECK_OK"); System.exit(0); }
        catch(Throwable error){ error.printStackTrace(); System.exit(1); }
    }
    static void test() throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio(); Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/core-command-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false; Vars.net = new Net(null);
        Vars.platform = new mindustry.core.Platform(){}; mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");
        modLoader = Vars.mods.locateMod("cryon").loader;
        Class<?> traits = modLoader.loadClass("cryon.Features.PlanetTraits");
        traits.getMethod("configure").invoke(null);
        Class<?> statuses = modLoader.loadClass("cryon.Content.PlanetEnvironmentStatuses");
        StatusEffect heat = (StatusEffect)statuses.getField("heatStress").get(null);
        Rules hot = new Rules(); hot.planet = Vars.content.planet("cryon-aravis");
        int nativeCount = 0;
        for(UnitType type : Vars.content.units()){
            if(type.name.startsWith("cryon-aravis-") || java.util.Arrays.asList("cryon-jaspis", "cryon-obsidianum", "cryon-nitrum", "cryon-hematites", "cryon-vindex", "cryon-imperator").contains(type.name)){
                nativeCount++;
                check(type.supportsEnv(mindustry.world.meta.Env.terrestrial | mindustry.world.meta.Env.scorching), "Native heat compatibility missing: " + type.name);
                Unit unit = type.create(Team.sharded);
                traits.getMethod("apply", Unit.class, Rules.class).invoke(null, unit, hot);
                check(!unit.hasEffect(heat), "Native heat stress: " + type.name);
            }
        }
        check(nativeCount >= 19, "Native unit coverage incomplete");
        Unit foreign = Vars.content.unit("cryon-expedition").create(Team.sharded);
        traits.getMethod("apply", Unit.class, Rules.class).invoke(null, foreign, hot);
        check(foreign.hasEffect(heat), "Foreign cold unit lost heat penalty");
        Core.settings.setJson(mindustry.io.JsonIO.json);
        Vars.logic = new Logic(); Vars.state.rules = new Rules();
        Vars.state.rules.unitCap = 100; Vars.state.rules.logicUnitControl = true; Vars.state.rules.canGameOver = false;
        Vars.world.loadGenerator(200, 200, tiles -> {
            for(int x=0;x<200;x++) for(int y=0;y<200;y++) tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));
        });
        Vars.state.set(mindustry.core.GameState.State.playing);
        Block java = Vars.content.block("cryon-java-processor");
        Vars.world.tile(30,30).setBlock(java,Team.sharded); processor=Vars.world.build(30,30);
        Vars.world.tile(35,35).setBlock(java,Team.sharded); backup=Vars.world.build(35,35);
        Vars.world.tile(50,50).setBlock(Vars.content.block("cryon-core-conquest"),Team.sharded);
        Vars.world.tile(100,100).setBlock(Vars.content.block("cryon-core-dominion"),Team.sharded);
        check(Vars.world.build(100,100) instanceof CoreBuild,"Advanced core name mismatch");
        Vars.world.tile(180,180).setBlock(Blocks.coreShard,Team.crux);
        UnitType tank = Vars.content.unit("cryon-aravis-light-tank");
        Unit idle = tank.spawn(Team.sharded,400,400);
        Unit ordered = tank.spawn(Team.sharded,420,400); CommandAI manual=new CommandAI();ordered.controller(manual);manual.commandPosition(new Vec2(1000,1000));
        Unit occupied = tank.spawn(Team.sharded,440,400); LogicAI logic=new LogicAI();logic.controller=backup;occupied.controller(logic);
        Unit flagged = tank.spawn(Team.sharded,460,400); flagged.flag=123;
        Unit piloted = tank.spawn(Team.sharded,480,400);Player player=Player.create();player.team(Team.sharded);player.unit(piloted);
        index(); processor.configured(null,"core-command"); backup.configured(null,"core-command"); run(61); index();
        check(engineers()==2,"Multiple processors duplicated or omitted engineers");
        Unit lower=engineer("vindex"), upper=engineer("imperator");
        check(!lower.spawnedByCore && lower.controller() instanceof BuilderAI,"Engineer lifecycle/controller invalid");
        lower.update(); check(lower.isValid(),"Engine despawned autonomous core unit");
        check(soldier(idle),"Idle combat unit not recruited");
        check(ordered.controller()==manual && occupied.controller()==logic && !soldier(flagged) && piloted.isPlayer(),"Stole existing controls");
        ((CommandAI)idle.controller()).commandPosition(new Vec2(1100,1000)); run(31);
        check(((CommandAI)idle.controller()).targetPos.within(1100,1000,1f),"Overwrote player command");
        // Rebuild through native build logic, with actual core resource consumption.
        CoreBuild home=(CoreBuild)Vars.world.build(50,50);
        home.items.add(Items.copper,100);
        Team.sharded.data().plans.addLast(new Teams.BlockPlan(53,50,(short)0,Blocks.copperWall,null));
        lower.set(424,400);
        for(int i=0;i<240;i++){
            Time.delta=1f;Time.time+=1f;lower.controller().updateUnit();lower.updateBuildLogic();
        }
        check(Vars.world.tile(53,50).block()==Blocks.copperWall,"Engineer did not rebuild destroyed building");
        check(home.items.get(Items.copper)<100,"Reconstruction did not consume resources");
        Building wall=Vars.world.build(53,50);wall.health=wall.maxHealth/2f;index();run(31);
        for(int i=0;i<60;i++){Time.time+=1f;lower.controller().updateUnit();}
        check(lower.isShooting && lower.mounts[0].aimX==wall.x,"Engineer did not aim repair weapons at damaged building");
        // Threat defense: hold the engagement even while hurt or tempted by a closer target.
        Unit defender=tank.spawn(Team.sharded,440,400);
        Unit enemy=UnitTypes.dagger.spawn(Team.crux,480,400);index();run(31);
        check(((CommandAI)defender.controller()).attackTarget==enemy,"Did not defend threatened buildings");
        defender.health=defender.maxHealth*0.2f;run(31);
        check(((CommandAI)defender.controller()).attackTarget==enemy,"Damaged defender abandoned the engagement");
        Unit tempting=UnitTypes.dagger.spawn(Team.crux,441,400);index();run(91);
        check(((CommandAI)defender.controller()).attackTarget==enemy,"Closer target repeatedly switched the engagement");
        enemy.remove();index();run(31);
        check(((CommandAI)defender.controller()).attackTarget==tempting,"Dead target was not replaced");
        tempting.remove();
        enemy.remove();index();
        // Delay death replacement and persist both living assignment and respawn timer.
        lower.remove();index();run(31);check(engineers()==1,"Immediate replacement bypassed delay");
        Fi save=new Fi("/tmp/core-command-check.msav"); SaveIO.write(save); SaveIO.load(save);
        processor=Vars.world.build(30,30);backup=Vars.world.build(35,35);index();run(31);
        check(engineers()==1,"Load duplicated living engineer or reset respawn delay");
        run(650);index();check(engineers()==2,"Dead engineer did not respawn after save/load");
        // Strong groups attack while reserving defenders; native AI updates do not count as manual orders.
        for(int i=0;i<12;i++) tank.spawn(Team.sharded,400+i,420);
        index();run(31);
        int attackers=0,reserves=0;
        for(Unit unit:Team.sharded.data().units){
            if(soldier(unit) && ((CommandAI)unit.controller()).attackTarget instanceof CoreBuild) attackers++;
            else if(soldier(unit)) reserves++;
        }
        check(attackers>0 && reserves>0,"Strong army failed to attack with a defensive reserve");
        idle=Team.sharded.data().units.find(unit -> soldier(unit) && ((CommandAI)unit.controller()).attackTarget instanceof CoreBuild);
        for(int i=0;i<3;i++){idle.controller().updateUnit();Time.time+=1f;}
        run(31);
        check(((CommandAI)idle.controller()).attackTarget instanceof CoreBuild,"Native AI updates relinquished command ownership");
        CoreBuild committed=(CoreBuild)((CommandAI)idle.controller()).attackTarget;
        idle.health=idle.maxHealth*0.1f;
        for(Unit other:Groups.unit.copy())if(other!=idle&&soldier(other))other.remove();
        Unit reinforcement=UnitTypes.reign.spawn(Team.crux,committed.x-30f,committed.y);
        idle.set(1000,1000);index();run(121);
        check(((CommandAI)idle.controller()).attackTarget==committed,"Casualties, low health or a broken local group reversed the assault");
        reinforcement.remove();
        Vars.world.tile(170,150).setBlock(Blocks.coreShard,Team.crux);
        CoreBuild nextObjective=(CoreBuild)Vars.world.build(170,150);
        committed.tile.setAir();index();run(61);
        check(((CommandAI)idle.controller()).attackTarget==nextObjective,"Fleet abandoned its mission after the first core fell");
        Unit replacement=tank.spawn(Team.sharded,420,420);index();run(61);
        check(soldier(replacement)&&((CommandAI)replacement.controller()).attackTarget==nextObjective,"Replacement split away from the fleet objective");
        ((CommandAI)idle.controller()).commandQueue(new Vec2(1200,1200));run(31);
        check(!((CommandAI)idle.controller()).commandQueue.isEmpty(),"Overwrote queued player order");
        // Core upgrade replaces the assigned type rather than adding a second engineer.
        Vars.world.tile(50,50).setBlock(Vars.content.block("cryon-core-dominion"),Team.sharded);
        index();run(700);index();
        check(engineers()==2,"Core upgrade changed one-per-core limit");
        for(Unit unit:Groups.unit)if(engineer(unit))check(unit.type.name.equals("cryon-imperator"),"Core upgrade kept the wrong engineer type");
        Vars.world.tile(100,100).setBlock(Blocks.air);index();run(31);
        check(engineers()==1,"Destroyed core retained an orphan engineer");
        // Removal hands off coordination, disabled rules release combat control.
        processor.configured(null,"");run(61);check(engineers()==1,"Leader handoff duplicated engineers");
        Vars.state.rules.logicUnitControl=false;run(31);
        for(Unit unit:Groups.unit) if(unit.controller().getClass().getSimpleName().equals("EngineerAI"))throw new AssertionError("Disabled rules retained engineer controller");
        // Patrol priority is independent of processor startup/update order.
        Vars.state.rules.logicUnitControl=true;
        UnitType flak=Vars.content.unit("cryon-aravis-flak-car");
        Unit patrolUnit=flak.spawn(Team.sharded,400,400);
        Unit manualPatrolType=flak.spawn(Team.sharded,410,400);
        index();run(61);
        check(soldier(patrolUnit) && soldier(manualPatrolType),"Core did not initially recruit patrol type");
        ((CommandAI)manualPatrolType.controller()).commandPosition(new Vec2(1000,900));
        Vars.world.tile(40,30).setBlock(java,Team.sharded);
        Building patrol=Vars.world.build(40,30);index();patrol.configured(null,"stibnite-patrol");
        // Patrol updates first: it must take a unit already executing an automatic core order.
        patrol.updateTile();
        check(patrolUnit.controller() instanceof LogicAI ai && ai.controller==patrol,"Patrol did not preempt active core order");
        var patrolController=patrolUnit.controller();run(91);
        check(patrolUnit.controller()==patrolController,"Core reclaimed patrol unit");
        check(manualPatrolType.controller() instanceof CommandAI command && command.targetPos.within(1000,900,1),"Patrol stole manual player order");
        // Core updates first: configured patrol types are reserved before patrol's first scan.
        patrol.configured(null,"");run(61);
        check(soldier(patrolUnit),"Core did not resume after patrol removal");
        patrol.configured(null,"stibnite-patrol");
        Unit newlyIdle=flak.spawn(Team.sharded,430,400);index();run(61);
        check(!soldier(patrolUnit) && !soldier(newlyIdle),"Core ignored patrol reservation before recruitment");
        patrol.updateTile();
        check(newlyIdle.controller() instanceof LogicAI ai && ai.controller==patrol,"Reserved idle unit did not join patrol");
        backup.configured(null,"");
        check(newlyIdle.controller() instanceof LogicAI ai && ai.controller==patrol,"Core removal reset patrol controller");
        backup.configured(null,"core-command");patrol.enabled=false;patrol.updateTile();run(61);
        check(soldier(newlyIdle),"Disabled patrol left stale reservation");
        patrol.enabled=true;patrol.updateTile();run(61);
        check(newlyIdle.controller() instanceof LogicAI ai && ai.controller==patrol,"Reenabled patrol did not regain priority");
        Fi prioritySave=new Fi("/tmp/core-command-priority-check.msav");SaveIO.write(prioritySave);SaveIO.load(prioritySave);
        processor=Vars.world.build(30,30);backup=Vars.world.build(35,35);patrol=Vars.world.build(40,30);index();run(61);
        for(Unit unit:Groups.unit)if(unit.team==Team.sharded && unit.type==flak)check(!soldier(unit),"Load gave patrol type to core command");
        patrol.updateTile();run(61);
        check(engineers()==1,"Patrol priority disturbed core engineer assignment");
        System.out.println("Patrol priority checked: core-first, patrol-first, manual commands, removal, disable/enable, save/load");
        System.out.println("Native heat units checked: "+nativeCount);
    }
}
