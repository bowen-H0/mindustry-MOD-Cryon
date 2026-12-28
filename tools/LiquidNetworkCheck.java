import arc.*;
import arc.files.Fi;
import arc.mock.*;
import arc.util.*;
import arc.util.io.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.Files;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.net.Net;
import mindustry.type.*;
import mindustry.world.*;

/** Packaged-content integration test; uses isolated settings, never the player's campaign. */
public class LiquidNetworkCheck{
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void close(float a,float b,String message){check(Math.abs(a-b)<0.02f,message+": "+a+" != "+b);}
    static Class<?> ledger;
    static float available(Sector sector,Team team,Liquid liquid)throws Exception{
        return (float)ledger.getMethod("available",Sector.class,Team.class,Liquid.class).invoke(null,sector,team,liquid);
    }
    static float send(Sector sector,Team team,Liquid liquid,float amount)throws Exception{
        return (float)ledger.getMethod("send",Sector.class,Team.class,Liquid.class,float.class).invoke(null,sector,team,liquid,amount);
    }
    static float receive(Sector sector,Team team,Liquid liquid,float amount)throws Exception{
        return (float)ledger.getMethod("receive",Sector.class,Team.class,Liquid.class,float.class).invoke(null,sector,team,liquid,amount);
    }
    static byte[] save(Building building)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();building.writeAll(Writes.get(new DataOutputStream(bytes)));return bytes.toByteArray();
    }
    static void restore(Building building,byte[] bytes){building.readAll(Reads.get(new DataInputStream(new ByteArrayInputStream(bytes))),building.version());}
    public static void main(String[]args){try{run();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
    static void run()throws Exception{
        Core.app=new MockApplication();Core.files=new MockFiles();Core.graphics=new MockGraphics();Core.audio=new MockAudio();
        Core.settings=new Settings();Core.settings.setDataDirectory(new Fi(Files.createTempDirectory("cryon-liquid-network-test-").toFile()));
        Core.settings.load();
        Core.bundle=I18NBundle.createEmptyBundle();
        new Fi("build/libs/mindustry-MOD-JavaDesktop.jar").copyTo(Core.settings.getDataDirectory().child("mods/cryon.jar"));
        new Fi("单位发射台library.jar").copyTo(Core.settings.getDataDirectory().child("mods/unitlanuch.jar"));
        Vars.headless=true;Vars.loadLocales=false;Vars.net=new Net(null);Vars.platform=new mindustry.core.Platform(){};
        mindustry.core.Version.init();Vars.init();Vars.content.createBaseContent();Vars.content.createModContent();Vars.content.init();
        check(!Vars.mods.locateMod("cryon").hasContentErrors(),"packaged content errors");
        Vars.mods.locateMod("cryon").main.getClass().getClassLoader().loadClass("cryon.TechTree.CryonTechTree").getMethod("load").invoke(null);
        Block senderBlock=Vars.content.block("cryon-liquid-network-sender"),receiverBlock=Vars.content.block("cryon-liquid-network-receiver");
        check(senderBlock!=null&&receiverBlock!=null,"missing blocks");
        for(Block block:new Block[]{senderBlock,receiverBlock}){
            check(block.size==3&&block.category==Category.liquid&&block.hasLiquids&&!block.hasPower,"block parameters");
            check(block.techNode!=null,"missing research node");
        }
        Vars.logic=new mindustry.core.Logic();Vars.logic.reset();
        Vars.world.loadGenerator(50,50,tiles->{tiles.fill();for(var tile:tiles)tile.setFloor(Blocks.stone.asFloor());});
        Vars.state.set(mindustry.core.GameState.State.playing);Time.delta=1f;
        Sector origin=Planets.serpulo.sectors.get(1),destination=Planets.serpulo.sectors.get(2),other=Planets.serpulo.sectors.get(3);
        Core.assets=new arc.assets.AssetManager();
        Saves saves=new Saves();
        destination.save=saves.new SaveSlot(Core.settings.getDataDirectory().child("test-destination.msav"));destination.info.hasCore=true;
        origin.save=saves.new SaveSlot(Core.settings.getDataDirectory().child("test-origin.msav"));origin.info.hasCore=true;
        Vars.state.rules.sector=origin;
        Vars.world.tile(6,6).setBlock(senderBlock,Team.sharded,0);
        Vars.world.tile(20,20).setBlock(receiverBlock,Team.sharded,0);
        Building sender=Vars.world.build(6,6),receiver=Vars.world.build(20,20);
        ledger=sender.getClass().getClassLoader().loadClass("cryon.Features.CampaignLiquidNetwork");
        check(sender.acceptLiquid(receiver,Liquids.water)&&sender.acceptLiquid(receiver,Liquids.oil),"unconfigured input rejected");
        sender.liquids.add(Liquids.water,120);sender.liquids.add(Liquids.oil,70);
        sender.updateTile();close(sender.liquids.get(Liquids.water),120,"disconnected buffer changed");
        sender.configured(null,origin.id);check(sender.config()==null,"self-sector accepted");
        sender.configured(null,other.id);check(sender.config()==null,"unowned sector accepted");
        sender.configured(null,destination.id);check(sender.config().equals(destination.id),"destination configuration failed");
        for(int i=0;i<30;i++)sender.updateTile();
        close(available(destination,Team.sharded,Liquids.water),120,"water not exported");
        close(available(destination,Team.sharded,Liquids.oil),70,"mixed oil not exported");
        close(available(other,Team.sharded,Liquids.water),0,"wrong destination");
        close(available(destination,Team.crux,Liquids.water),0,"team leakage");
        sender.liquids.add(Liquids.water,5);sender.enabled=false;sender.updateTile();close(sender.liquids.get(Liquids.water),5,"disabled sender moved liquid");sender.enabled=true;
        byte[] senderSave=save(sender);sender.configured(null,null);sender.liquids.clear();restore(sender,senderSave);
        check(sender.config().equals(destination.id),"destination serialization");close(sender.liquids.get(Liquids.water),5,"buffer serialization");
        Vars.state.rules.sector=destination;
        receiver.updateTile();close(receiver.liquids.get(Liquids.water),0,"unselected receiver imported");
        receiver.configured(null,Liquids.water);
        for(int i=0;i<20;i++)receiver.updateTile();
        close(receiver.liquids.get(Liquids.water),120,"selected water not received");
        close(available(destination,Team.sharded,Liquids.oil),70,"unselected oil consumed");
        check(!receiver.acceptLiquid(sender,Liquids.water),"receiver accepted ordinary input");
        receiver.configured(null,Liquids.oil);for(int i=0;i<10;i++)receiver.updateTile();
        close(receiver.liquids.get(Liquids.water),120,"changing selection discarded water");close(receiver.liquids.get(Liquids.oil),70,"oil selection failed");
        byte[] receiverSave=save(receiver);receiver.configured(null,null);receiver.liquids.clear();restore(receiver,receiverSave);
        check(receiver.config()==Liquids.oil,"receiver selection serialization");close(receiver.liquids.get(Liquids.oil),70,"receiver buffer serialization");
        send(destination,Team.sharded,Liquids.oil,1100);receiver.liquids.clear();receiver.liquids.add(Liquids.water,990);
        receiver.updateTile();close(receiver.liquids.get(Liquids.oil),10,"receiver overfilled");float held=available(destination,Team.sharded,Liquids.oil);receiver.updateTile();close(available(destination,Team.sharded,Liquids.oil),held,"full receiver consumed arrivals");
        receiver.liquids.clear();receiver.configured(null,Liquids.water);
        Vars.world.tile(23,20).setBlock(Blocks.liquidTank,Team.sharded,0);
        receiver.liquids.add(Liquids.water,500);for(int i=0;i<60;i++)receiver.updateTile();check(Vars.world.build(23,20).liquids.get(Liquids.water)>0,"no adjacent output");
        float sent=send(destination,Team.sharded,Liquids.cryofluid,1000100);close(sent,1000000,"pending capacity");close(send(destination,Team.sharded,Liquids.cryofluid,10),0,"queue overflow accepted");
        ledger.getMethod("flush").invoke(null);
        Settings reloaded=new Settings();reloaded.setDataDirectory(Core.settings.getDataDirectory());reloaded.load();Core.settings=reloaded;
        Field data=ledger.getDeclaredField("data");data.setAccessible(true);data.set(null,null);
        close(available(destination,Team.sharded,Liquids.cryofluid),1000000,"pending settings reload");
        close(receive(destination,Team.sharded,Liquids.cryofluid,100),100,"persisted arrival unavailable");
        System.out.println("PASS: content/research, unrestricted mixed input, sector/team isolation, filtering, conservation, storage limits, pipe output, endpoint serialization and persistent cross-sector arrivals");
    }
}
