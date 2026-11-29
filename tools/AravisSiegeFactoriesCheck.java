import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.*;import java.nio.file.Files;import mindustry.*;import mindustry.content.*;import mindustry.core.Logic;import mindustry.core.GameState.State;import mindustry.ctype.UnlockableContent;import mindustry.game.Team;import mindustry.gen.*;import mindustry.io.SaveIO;import mindustry.net.Net;import mindustry.type.*;import mindustry.world.*;import mindustry.world.blocks.units.UnitFactory;

/** Five dedicated direct recipes, actual production, optional cooling, native output and saved work. */
public class AravisSiegeFactoriesCheck{
 static final String[] units={"abrade","rattle","usurp","deter","overbear"};
 static final String[] sprites={"mech-unit-factory","mech-unit-reconstructor","advanced-mech-reconstructor","aravis-heavy-mech-reconstructor","aravis-ultimate-mech-reconstructor"};
 static final String[] stages={"landing","extension","ridge","dunes","ashes"};
 static final int[] sizes={3,3,5,7,9};
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void tick(Building build,int count){for(int i=0;i<count;i++){Time.delta=1;Time.time++;build.power.status=1;build.updateConsumption();build.updateTile();}}
 public static void main(String[] args){try{test();System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void test()throws Exception{
  Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();Core.settings=new Settings();Fi data=new Fi(Files.createTempDirectory("aravis-siege-factories-").toFile());Core.settings.setDataDirectory(data);Core.bundle=I18NBundle.createEmptyBundle();
  new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(data.child("mods/cryon.jar"));new Fi("单位发射台library.jar").copyTo(data.child("mods/unitlaunch.jar"));Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};mindustry.core.Version.init();Vars.init();Core.settings.setJson(mindustry.io.JsonIO.json);Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
  var mod=Vars.mods.locateMod("cryon");check(!mod.hasContentErrors(),"Packaged content errors");
  for(var seq:Vars.content.getContentMap())for(var content:seq)if(content instanceof UnlockableContent u)u.uiIcon=new arc.graphics.g2d.TextureRegion();
  mod.main.getClass().getClassLoader().loadClass("cryon.TechTree.AravisTechTree").getMethod("load").invoke(null);Timer.instance().clear();
  Vars.logic=new Logic();Vars.logic.reset();Vars.state.rules.canGameOver=false;Vars.state.rules.unitCap=100;Vars.world.loadGenerator(150,110,tiles->{tiles.fill();for(Tile tile:tiles)tile.setFloor(Blocks.stone.asFloor());});Vars.state.set(State.playing);
  int count=0;float previousTime=0;int previousCost=0;
  for(int i=0;i<5;i++){
   UnitFactory factory=(UnitFactory)Vars.content.block("cryon-aravis-siege-factory-"+(i+1));UnitType unit=Vars.content.unit("cryon-aravis-"+units[i]);
   check(factory!=null&&factory.plans.size==1&&factory.size==sizes[i]&&factory.hasLiquids,"Invalid tier factory "+i);count++;
   check(factory.getClass().getField("spriteSource").get(factory).equals("cryon-"+sprites[i]),"Wrong artwork source");
   check(unit.techNode!=null&&unit.techNode.parent.content==factory,"Unit detached from own factory");
   check(factory.techNode.parent.content.name.equals(i==0?"cryon-core-conquest":"cryon-aravis-siege-factory-"+i),"Factory progression incorrect");
   final int tier=i;check(factory.techNode.objectives.contains(o->o instanceof mindustry.game.Objectives.SectorComplete c&&c.preset.name.equals("cryon-"+stages[tier])),"Wrong campaign gate");
   UnitFactory.UnitPlan plan=factory.plans.first();check(plan.unit==unit&&plan.time>previousTime,"Incorrect output or production time progression");previousTime=plan.time;
   int cost=0;for(ItemStack stack:plan.requirements){cost+=stack.amount;check(factory.capacities[stack.item.id]>=stack.amount,"Insufficient native input capacity");}
   check(cost>previousCost,"Resource tiers do not progress");previousCost=cost;
   int recipes=0;for(Block block:Vars.content.blocks())if(block instanceof UnitFactory f)for(var p:f.plans)if(p.unit==unit)recipes++;
   check(recipes==1,"Siege unit has multiple production buildings");
   factory.unlock();unit.unlock();int x=20+i*25;Vars.world.tile(x,30).setBlock(factory,Team.sharded,1);var build=(UnitFactory.UnitFactoryBuild)Vars.world.build(x,30);build.configured(null,0);
   tick(build,120);check(build.progress==0&&build.payload==null,"Factory produces without resources");
   for(ItemStack stack:plan.requirements)build.items.add(stack.item,stack.amount);
   tick(build,60);float dry=build.progress;check(dry>0,"Dry production requires optional water");
   build.liquids.add(Liquids.water,30);tick(build,60);check(build.progress-dry>dry*1.4f,"Cooling does not speed up production");build.liquids.clear();
   float saved=build.progress;int stored=build.items.total();SaveIO.write(data.child("factory-"+i+".msav"));SaveIO.load(data.child("factory-"+i+".msav"));Vars.state.set(State.playing);build=(UnitFactory.UnitFactoryBuild)Vars.world.build(x,30);
   check(build.currentPlan==0&&Math.abs(build.progress-saved)<0.001f&&build.items.total()==stored,"Production state lost on save/load");
   for(int frame=0;frame<(int)plan.time+10&&build.payload==null;frame++)tick(build,1);check(build.payload!=null&&build.payload.unit.type==unit,"Native direct manufacture failed T"+(i+1));
   for(ItemStack stack:plan.requirements)check(build.items.get(stack.item)==0,"Recipe did not consume material");
   tick(build,360);check(Groups.unit.contains(u->u.type==unit&&u.team==Team.sharded),"Produced tank did not leave factory");
   Vars.world.tile(x,30).remove();System.out.println("SIEGE_FACTORY_OK: T"+(i+1)+" "+unit.name+", "+(plan.time/60)+"s dry, direct manufacture/cooling/save/native exit");
  }
  check(count==5,"Not five factories");System.out.println("ARAVIS_SIEGE_FACTORIES_PASS: five unique factories, tiered research/gates/costs, direct native production, optional water, material consumption, saved progress and payload output");
 }
}
