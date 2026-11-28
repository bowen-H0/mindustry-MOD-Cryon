import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;
import mindustry.*;import mindustry.content.*;import mindustry.game.*;import mindustry.gen.*;import mindustry.net.Net;import mindustry.world.*;
public class StibnitePatrolMotionCheck{
 static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
 public static void main(String[] args){try{run();System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void run()throws Exception{
        Core.app = new MockApplication(); Core.files = new MockFiles();
        Core.graphics = new MockGraphics(); Core.audio = new MockAudio();
        Core.settings = new Settings();
        Core.settings.setDataDirectory(new Fi("/tmp/stibnite-patrol-motion-check"));
        Core.bundle = I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlaunch.jar"));
        Vars.headless = true; Vars.loadLocales = false;
        Vars.net = new Net(null); Vars.platform = new mindustry.core.Platform(){};
        mindustry.core.Version.init(); Vars.init();
        Vars.content.createBaseContent(); Vars.content.createModContent(); Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(), "Packaged content errors");

Vars.logic=new mindustry.core.Logic();Vars.state.rules=new Rules();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;
Vars.world.loadGenerator(100,100,tiles->{for(int x=0;x<100;x++)for(int y=0;y<100;y++)tiles.set(x,y,new Tile(x,y,Blocks.sand,Blocks.air,Blocks.air));});
Vars.state.set(mindustry.core.GameState.State.playing);
int[][] positions={{20,20},{80,20},{20,80}};Building[] sites=new Building[3];
for(int i=0;i<3;i++){Vars.world.tile(positions[i][0],positions[i][1]).setBlock(Blocks.vault,Team.sharded);sites[i]=Vars.world.build(positions[i][0],positions[i][1]);}
Vars.world.tile(80,80).setBlock(Blocks.coreShard,Team.crux);
Vars.world.tile(30,30).setBlock(Vars.content.block("cryon-java-processor"),Team.sharded);Building processor=Vars.world.build(30,30);
var type=Vars.content.unit("cryon-aravis-flak-car");Unit[] cars=new Unit[3];for(int i=0;i<3;i++)cars[i]=type.spawn(Team.sharded,160+i*18,200);
processor.configured(null,"stibnite-patrol");
Time.setDeltaProvider(()->1f);boolean[] covered=new boolean[3];
for(int tick=0;tick<3600;tick++){
 Time.update();Vars.state.teams.updateTeamStats();processor.updateTile();Vars.unitPhysics.begin();Groups.unit.updatePhysics();Groups.bullet.updatePhysics();Groups.unit.update();Groups.bullet.update();Groups.bullet.collide();
 for(int i=0;i<3;i++)for(Unit car:cars)if(car.within(sites[i],car.range()*0.85f))covered[i]=true;
 if(tick%600==599){System.out.println("MOTION "+(tick+1)+" "+cars[0].x+","+cars[0].y+" "+cars[1].x+","+cars[1].y+" "+cars[2].x+","+cars[2].y);}
 Thread.sleep(1);
}
for(int i=0;i<3;i++)check(covered[i],"Native movement never reached friendly building area "+i);
for(int i=0;i<3;i++)for(int j=i+1;j<3;j++)check(!cars[i].within(cars[j],160f),"Cars clumped instead of maintaining broad coverage");
System.out.println("STIBNITE_MOTION_PASS: 3600 real unit/physics ticks, all three remote building areas reached and vehicles remained dispersed");
}}
