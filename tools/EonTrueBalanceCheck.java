import arc.*;
import arc.files.Fi;
import arc.math.Mathf;
import arc.mock.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.Team;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import java.nio.file.Files;

/** Isolated packaged-mod duel, including New Horizon's shields, statuses and reinforcement entities.
 * Usage: EonTrueBalanceCheck <new-horizon.zip | -> [seed] [separation] [swap]
 * '-' verifies independent loading and shared artwork without installing New Horizon.
 */
public class EonTrueBalanceCheck{
    static void check(boolean ok, String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        long seed=args.length>1?Long.parseLong(args[1]):1L;
        float distance=args.length>2?Float.parseFloat(args[2]):800f;
        boolean swap=args.length>3&&Boolean.parseBoolean(args[3]);
        Core.app=new MockApplication(); Core.files=new MockFiles(); Core.graphics=new MockGraphics(); Core.audio=new MockAudio();
        Core.settings=new Settings(); Core.settings.setDataDirectory(new Fi(Files.createTempDirectory("cryon-eon-true-").toFile()));
        Core.bundle=I18NBundle.createEmptyBundle();
        Core.atlas=new arc.graphics.g2d.TextureAtlas(){
            @Override public AtlasRegion find(String name){return new AtlasRegion();}
            @Override public boolean has(String name){return false;}
        };
        Fi mods=Core.settings.getDataDirectory().child("mods");
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(mods.child("cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(mods.child("unitlaunch.jar"));
        boolean duel=args.length>0&&!args[0].equals("-");
        if(duel)new Fi(args[0]).copyTo(mods.child("newhorizon.zip"));
        Vars.headless=true; Vars.loadLocales=false; Vars.net=new Net(null); Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init(); Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        Vars.netServer=new mindustry.core.NetServer(); Vars.netClient=new mindustry.core.NetClient();
        // Unit Launch's init creates desktop dialogs; its content still loads normally above.
        Vars.mods.eachClass(m->{if(!m.getClass().getName().startsWith("ul."))m.init();});
        for(var mod:Vars.mods.list())check(!mod.hasContentErrors(),"Content errors: "+mod.name);
        UnitType base=Vars.content.unit("cryon-eon"), enhanced=Vars.content.unit("cryon-eon-true");
        check(base!=null&&enhanced!=null,"Missing Eon variant");
        check(base.health==30000&&base.armor==45&&base.weapons.first().reload==600,"Original hull/main changed");
        check(enhanced.health==450000&&enhanced.armor==60,"Enhanced hull stats");
        check(base.weapons.size==7&&enhanced.weapons.size==7,"Battery count");
        check(java.util.Arrays.stream(enhanced.create(Team.crux).abilities).noneMatch(a->a.getClass().getSimpleName().equals("DimensionFoldAbility")),"Removed fold ability still installed");
        Unit retired=Vars.content.unit("cryon-dimension-projection").spawn(Team.sharded,0,0);
        retired.update();check(!retired.isAdded(),"Old-save projection did not retire");
        check(!base.immunities.contains(StatusEffects.disarmed)&&enhanced.immunities.contains(StatusEffects.disarmed),"Disarm immunity leaked or absent");
        for(int i=0;i<base.weapons.size;i++){
            Weapon a=base.weapons.get(i), b=enhanced.weapons.get(i);
            check(a!=b&&a.bullet!=b.bullet,"Variants share mutable weapon/bullet data");
            check(a.name.equals(b.name)&&a.x==b.x&&a.y==b.y&&a.recoil==b.recoil&&a.rotate==b.rotate,"Changed weapon appearance");
            if(a.name.endsWith("rail"))check(a.bullet.damage==600&&b.bullet.damage==1200&&b.reload==a.reload/3f,"Rail upgrade or original regression");
        }
        base.load();enhanced.load();base.loadIcon();enhanced.loadIcon();
        check(base.region==enhanced.region&&base.cellRegion==enhanced.cellRegion&&base.fullIcon==enhanced.fullIcon
            &&base.uiIcon==enhanced.uiIcon&&base.outlineRegion==enhanced.outlineRegion&&base.shadowRegion==enhanced.shadowRegion
            &&base.wreckRegions==enhanced.wreckRegions,"Artwork is not shared");
        Unit saved=enhanced.create(Team.crux);
        check(EntityMapping.map(saved.classId()).get().getClass()==saved.getClass(),"Save/network entity mapping");
        saved.rawDamage(1000);check(Math.abs(saved.health-(saved.maxHealth-100))<.1f,"Barrier reduction");
        if(!duel){System.out.println("EON_TRUE_STANDALONE_PASS: no New Horizon dependency, original stats, shared artwork, isolated weapons, barrier and entity mapping");System.exit(0);}
        for(String name:new String[]{"new-horizon-emp-1","new-horizon-emp-2","new-horizon-emp-3"})
            check(enhanced.immunities.contains(Vars.content.statusEffect(name)),"Missing optional EMP immunity");
        Vars.world.loadGenerator(500,300,tiles->{for(int x=0;x<500;x++)for(int y=0;y<300;y++)
            tiles.set(x,y,new mindustry.world.Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));});
        Vars.state.rules.waves=Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;
        Vars.state.set(mindustry.core.GameState.State.playing);
        Mathf.rand.setSeed(seed);Time.setDeltaProvider(()->1f);
        Unit boss=enhanced.spawn(swap?Team.sharded:Team.crux,2000+distance/2f,1200);boss.rotation=180;
        Unit target=Vars.content.unit("new-horizon-nucleoid").spawn(swap?Team.crux:Team.sharded,2000-distance/2f,1200);target.rotation=0;
        int ticks=0, peakUnits=2;
        for(;ticks<60*240&&!boss.dead&&!target.dead;ticks++){
            Time.update();Vars.state.teams.updateTeamStats();Vars.unitPhysics.begin();
            Groups.updatePooling();Groups.unit.updatePhysics();Groups.bullet.updatePhysics();
            Groups.all.update();Groups.unit.update();Groups.bullet.update();Groups.bullet.collide();
            peakUnits=Math.max(peakUnits,Groups.unit.size());
            if(ticks%1800==0)System.out.println("DUEL_PROGRESS seconds="+ticks/60+" eonHP="+boss.health+" nucleoidHP="+target.health+" shield="+target.shield+" units="+Groups.unit.size());
        }
        check(boss.dead||target.dead,"Duel stalled");
        check(boss.mounts[0].totalShots>0&&boss.mounts[1].totalShots>0,"Main/rail did not fire");
        System.out.println("EON_TRUE_DUEL_RESULT seed="+seed+" separation="+distance+" swap="+swap+" seconds="+ticks/60f
            +" eonHP="+Math.max(0,boss.health)+" eonDead="+boss.dead+" nucleoidHP="+Math.max(0,target.health)
            +" nucleoidShield="+Math.max(0,target.shield)+" nucleoidDead="+target.dead+" peakUnits="+peakUnits);
        System.exit(0);
    }
}
