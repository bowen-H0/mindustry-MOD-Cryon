package cryon.Content;

import cryon.Type.PayloadCargoAI;
import cryon.Type.PayloadCargoPlatform;
import cryon.Type.PayloadNode;
import mindustry.Vars;
import mindustry.content.Items;
import mindustry.gen.BuildingTetherPayloadUnit;
import mindustry.type.Category;
import mindustry.type.UnitType;
import mindustry.world.meta.Env;
import static mindustry.type.ItemStack.with;

/** Cryon's payload-only replacement for the retired item cargo platforms. */
public final class PayloadCargoContent {
    public static UnitType harrier;
    public static PayloadCargoPlatform loader, unloadPoint;
    public static PayloadNode payloadNode;

    public static void load(){
        harrier = new UnitType("harrier");
        harrier.constructor = BuildingTetherPayloadUnit::create;
        harrier.controller = unit -> new PayloadCargoAI();
        harrier.flying = true;
        harrier.envEnabled |= Env.space;
        harrier.lowAltitude = false;
        harrier.health = 260f;
        harrier.armor = 1f;
        harrier.speed = 2.8f;
        harrier.accel = 0.08f;
        harrier.drag = 0.05f;
        harrier.rotateSpeed = 7f;
        harrier.hitSize = 10f;
        harrier.engineOffset = 5f;
        harrier.engineSize = 1.8f;
        harrier.payloadCapacity = 4f * Vars.tilePayload;
        harrier.itemCapacity = 0;
        harrier.useUnitCap = false;
        harrier.playerControllable = false;
        harrier.logicControllable = false;
        harrier.allowedInPayloads = false;
        harrier.isEnemy = false;
        harrier.drawCell = false;

        loader = new PayloadCargoPlatform("cargo-payload-loader", true);
        loader.unitType = harrier;
        loader.requirements(Category.distribution, with(Items.titanium, 80, CryonItems.aluminum, 40, CryonItems.quartz, 30));
        unloadPoint = new PayloadCargoPlatform("cargo-payload-unload-point", false);
        unloadPoint.requirements(Category.distribution, with(Items.titanium, 50, CryonItems.aluminum, 25, CryonItems.quartz, 20));
        payloadNode = new PayloadNode("payload-node");
        payloadNode.requirements(Category.distribution, with(Items.titanium, 60, Items.silicon, 45, CryonItems.aluminum, 50, CryonItems.quartz, 30));
    }
}
