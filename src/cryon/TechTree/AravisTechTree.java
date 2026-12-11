package cryon.TechTree;

import arc.Core;
import cryon.Content.CryonItems;
import cryon.Features.CryonContent;
import mindustry.Vars;
import arc.struct.Seq;
import mindustry.game.Objectives.Objective;
import mindustry.game.Objectives.Research;
import mindustry.world.consumers.ConsumeLiquid;
import mindustry.world.consumers.ConsumeLiquids;
import mindustry.type.SectorPreset;
import mindustry.type.*;
import mindustry.world.Block;

public class AravisTechTree extends ModPlanetTechTree {

    public AravisTechTree(){
        super("cryon");
    }

    @Override
    protected void registerEntries(){
        // 按克莱恩的功能分支、生产阶级和占领门槛组织；保留内容 ID 与已有解锁。
        addAuto(Kind.BLOCK, "core-conquest", null);
        addAuto(Kind.BLOCK, "core-dominion", "core-conquest");
        addAuto(Kind.BLOCK, "core-hegemony", "core-dominion");
        addAuto(Kind.BLOCK, "intergalactic-accelerator", "core-hegemony");

        // ---- 物流 ----
        addAuto(Kind.BLOCK, "anti-wind-conveyor", "core-conquest");
        addAuto(Kind.BLOCK, "stack-router", "anti-wind-conveyor");
        addAuto(Kind.BLOCK, "ferrum-unloader", "anti-wind-conveyor");
        addAuto(Kind.BLOCK, "manganese-duct", "anti-wind-conveyor");
        addAuto(Kind.BLOCK, "manganese-crosser", "anti-wind-conveyor");
        addAuto(Kind.BLOCK, "manganese-bridge", "anti-wind-conveyor");

        addAuto(Kind.BLOCK, "manganese-router", "anti-wind-conveyor");

        addAuto(Kind.BLOCK, "manganese-sorter", "manganese-router");
        addAuto(Kind.BLOCK, "manganese-inverted-sorter", "manganese-sorter");

        addAuto(Kind.BLOCK, "manganese-overflow-gate", "manganese-router");
        addAuto(Kind.BLOCK, "manganese-underflow-gate", "manganese-overflow-gate");

        // ---- 采掘、液体与加工 ----
        addAuto(Kind.BLOCK, "aeolian-drill", "core-conquest");
        addAuto(Kind.BLOCK, "extension-drill", "aeolian-drill");
        addAuto(Kind.BLOCK, "aravis-impact-drill", "extension-drill");
        addAuto(Kind.BLOCK, "aeolian-pump", "aeolian-drill");
        addAuto(Kind.BLOCK, "aravis-deep-water-pump", "aeolian-pump");
        addAuto(Kind.BLOCK, "aeolian-conduit", "aeolian-pump");
        addAuto(Kind.BLOCK, "fire-sprinkler", "aeolian-conduit");
        addAuto(Kind.BLOCK, "aeolian-liquid-router", "aeolian-conduit");
        addAuto(Kind.BLOCK, "aeolian-liquid-junction", "aeolian-conduit");
        addAuto(Kind.BLOCK, "aeolian-liquid-bridge", "aeolian-conduit");
        // ---- 电力与辅助显示 ----
        addAuto(Kind.BLOCK, "aeolian-node", "core-conquest");
        addAuto(Kind.BLOCK, "aravis-text-display", "aeolian-node");
        addAuto(Kind.BLOCK, "large-team-flag-projector", "aeolian-node");
        addAuto(Kind.BLOCK, "planet-projector", "large-team-flag-projector");
        addAuto(Kind.BLOCK, "wind-turbine", "aeolian-node");
        addAuto(Kind.BLOCK, "coal-burner", "wind-turbine");
        addAuto(Kind.BLOCK, "aeolian-turbine-generator", "coal-burner");
        addAuto(Kind.BLOCK, "aravis-oil-generator", "aeolian-turbine-generator");
        addAuto(Kind.BLOCK, "infestation-reactor", "aravis-oil-generator");
        addAuto(Kind.LIQUID, "ichor", "infestation-reactor");
        addAuto(Kind.BLOCK, "ichor-neutralizer", "infestation-reactor");
        addAuto(Kind.LIQUID, "arkycite", "ichor-neutralizer");
        addAuto(Kind.BLOCK, "aravis-slag-generator", "aeolian-turbine-generator");
        addAuto(Kind.BLOCK, "aravis-fission-reactor", "aravis-slag-generator");
        sectorGate("dunes", "aravis-fission-reactor");
        addAuto(Kind.BLOCK, "aeolian-solar-panel", "wind-turbine");
        addAuto(Kind.BLOCK, "aeolian-large-solar-panel", "aeolian-solar-panel");

        addAuto(Kind.BLOCK, "metallurgical-furnace", "aeolian-drill");
        addAuto(Kind.BLOCK, "sulfide-synthesizer", "metallurgical-furnace");
        addAuto(Kind.ITEM, "pyratite", "sulfide-synthesizer");
        addAuto(Kind.BLOCK, "blast-compound-synthesizer", "sulfide-synthesizer");
        addAuto(Kind.ITEM, "blast-compound", "blast-compound-synthesizer");
        addAuto(Kind.BLOCK, "advanced-alloy-furnace", "metallurgical-furnace");
        addAuto(Kind.BLOCK, "aravis-regen-projector", "iron-wall");

        // ---- 防御：实弹、对空、火焰与墙体 ----
        addAuto(Kind.BLOCK, "fusillade", "core-conquest");
        addAuto(Kind.BLOCK, "chisel", "fusillade");
        addAuto(Kind.BLOCK, "saxum", "chisel");
        addAuto(Kind.BLOCK, "afterglow-cannon", "saxum");
        addAuto(Kind.BLOCK, "purge", "afterglow-cannon");
        addAuto(Kind.BLOCK, "terra", "saxum");
        addAuto(Kind.BLOCK, "fractura", "chisel");
        addAuto(Kind.BLOCK, "volans", "fusillade");
        addAuto(Kind.BLOCK, "aravis-skyguard", "fusillade");

        addAuto(Kind.BLOCK, "arche", "fusillade");
        addAuto(Kind.BLOCK, "emberglow", "arche");
        addAuto(Kind.BLOCK, "incineration", "emberglow");

        addAuto(Kind.BLOCK, "iron-wall", "fusillade");
        addAuto(Kind.BLOCK, "iron-wall-large", "iron-wall");
        addAuto(Kind.BLOCK, "steel-wall", "iron-wall");
        addAuto(Kind.BLOCK, "steel-wall-large", "steel-wall");
        addAuto(Kind.BLOCK, "armor-alloy-wall", "steel-wall");
        addAuto(Kind.BLOCK, "armor-alloy-wall-large", "armor-alloy-wall");
        addAuto(Kind.BLOCK, "depleted-uranium-wall", "armor-alloy-wall");
        addAuto(Kind.BLOCK, "depleted-uranium-wall-large", "depleted-uranium-wall");

        // ---- 单位：机甲按对应工厂分阶；指挥部单位保留各自升级链 ----
        addAuto(Kind.UNIT_BLOCK, "mech-unit-factory", "core-conquest");
        addAuto(Kind.UNIT_BLOCK, "aravis-army-headquarters", "mech-unit-factory");
        addAuto(Kind.UNIT_BLOCK, "aravis-air-headquarters", "mech-unit-factory");
        // 攻城线使用五座独立直产工厂，与机甲重构线并列。
        for(int tier = 1; tier <= 5; tier++){
            addAuto(Kind.UNIT_BLOCK, "aravis-siege-factory-" + tier,
                    tier == 1 ? "core-conquest" : "aravis-siege-factory-" + (tier - 1));
        }
        add(Kind.UNIT, "aravis-abrade", "aravis-siege-factory-1", r(CryonItems.ferrum, 180, CryonItems.steel, 100, CryonContent.item("silicon"), 80));
        add(Kind.UNIT, "aravis-rattle", "aravis-siege-factory-2", r(CryonItems.hardSteel, 220, CryonItems.armorAlloy, 160, CryonContent.item("silicon"), 180));
        add(Kind.UNIT, "aravis-usurp", "aravis-siege-factory-3", r(CryonItems.hardSteel, 450, CryonItems.armorAlloy, 320, CryonItems.nickel, 220));
        add(Kind.UNIT, "aravis-deter", "aravis-siege-factory-4", r(CryonItems.armorAlloy, 800, CryonContent.item("tungsten"), 500, CryonContent.item("silicon"), 600));
        add(Kind.UNIT, "aravis-overbear", "aravis-siege-factory-5", r(CryonItems.armorAlloy, 1800, CryonContent.item("tungsten"), 1200, CryonContent.item("silicon"), 1400));
        for(String name : new String[]{"light-tank", "flak-car", "field-artillery", "hover-tank", "shorekeeper"}){
            addAuto(Kind.UNIT, "aravis-" + name, "aravis-army-headquarters");
        }
        for(String name : new String[]{"needlewing", "violet-falcon", "ash-kite"}){
            addAuto(Kind.UNIT, "aravis-" + name, "aravis-air-headquarters");
        }
        addAuto(Kind.BLOCK, "aravis-unit-repairer", "mech-unit-factory");
        addAuto(Kind.BLOCK, "aravis-advanced-unit-repairer", "aravis-unit-repairer");
        addAuto(Kind.BLOCK, "aravis-force-projector", "aravis-regen-projector");
        addAuto(Kind.UNIT_BLOCK, "mech-unit-reconstructor", "mech-unit-factory");
        addAuto(Kind.UNIT_BLOCK, "advanced-mech-reconstructor", "mech-unit-reconstructor");
        addAuto(Kind.UNIT_BLOCK, "aravis-heavy-mech-reconstructor", "advanced-mech-reconstructor");
        addAuto(Kind.UNIT_BLOCK, "aravis-ultimate-mech-reconstructor", "aravis-heavy-mech-reconstructor");

        add(Kind.UNIT, "jaspis", "mech-unit-factory",r(CryonItems.hardSteel, 60, CryonContent.item("silicon"), 100, CryonItems.ferrum, 100));
        add(Kind.UNIT, "nitrum", "advanced-mech-reconstructor",r(CryonItems.hardSteel, 60, CryonContent.item("silicon"), 100, CryonItems.ferrum, 100));
        add(Kind.UNIT, "obsidianum", "mech-unit-reconstructor",r(CryonItems.armorAlloy, 160, CryonContent.item("silicon"), 200, CryonContent.item("lead"), 200));
        add(Kind.UNIT, "hematites", "aravis-heavy-mech-reconstructor",r(CryonItems.armorAlloy, 160, CryonContent.item("silicon"), 200, CryonContent.item("lead"), 200));
        add(Kind.UNIT, "aravis-molybdenite", "aravis-ultimate-mech-reconstructor", r(CryonItems.armorAlloy, 1600, CryonItems.hardSteel, 1200, CryonItems.ashesAlloy, 800, CryonContent.item("silicon"), 1800, CryonItems.nickel, 1000));

        // ---- ITEM ----
        addAuto(Kind.ITEM, "ferrum", "core-conquest");
        addAuto(Kind.ITEM, "copper", "ferrum");
        addAuto(Kind.ITEM, "lead", "copper");

        addAuto(Kind.ITEM, "manganese", "ferrum");
        addAuto(Kind.ITEM, "steel", "ferrum");
        addAuto(Kind.ITEM, "hard-steel", "steel");

        addAuto(Kind.ITEM, "armor-alloy", "steel");
        addAuto(Kind.ITEM, "ashes-alloy", "armor-alloy");

        addAuto(Kind.ITEM, "sand", "ferrum");
        addAuto(Kind.ITEM, "av-red-sand", "sand");

        addAuto(Kind.ITEM, "coal", "ferrum");
        addAuto(Kind.ITEM, "silicon", "coal");

        addAuto(Kind.ITEM, "nickel", "manganese");
        addAuto(Kind.ITEM, "tungsten", "nickel");
        addAuto(Kind.ITEM, "uranium", "nickel");

        // 液体资源与物品归为同一资源分支，独立于抽取和运输建筑。
        addAuto(Kind.LIQUID, "water", "ferrum");
        addAuto(Kind.LIQUID, "oil", "water");
        addAuto(Kind.LIQUID, "slag", "oil");

        // ---- SECTOR ----
        addAuto(Kind.SECTOR, "landing", "core-conquest");
        sectorReq("landing", findSector("desolate-plain"));
        addAuto(Kind.SECTOR, "extension", "landing");
        addAuto(Kind.SECTOR, "ridge", "extension");
        addAuto(Kind.SECTOR, "checkpoint", "ridge");
        addAuto(Kind.SECTOR, "dunes", "checkpoint");
        addAuto(Kind.SECTOR, "ashes", "dunes");
        addAuto(Kind.SECTOR, "aravis-aegis", "ashes");
        addAuto(Kind.SECTOR, "terminus", "aravis-aegis");

        // 前置关卡由父节点保证；不强制玩家投资某种兵种或指定炮塔才能进关。
        // landing 保留跨星球入口条件，其余科技通过占领门槛逐阶段开放。

        // 完成关卡后开放下一阶段，终阶单位可用于倒数第二关与最终关。
        sectorGate("landing", "chisel", "steel-wall", "steel-wall-large", "mech-unit-factory", "aravis-siege-factory-1");
        sectorGate("extension", "extension-drill", "manganese-duct", "mech-unit-reconstructor", "aravis-siege-factory-2",
                "aravis-army-headquarters", "aravis-air-headquarters", "advanced-alloy-furnace",
                "armor-alloy-wall", "armor-alloy-wall-large");
        sectorGate("ridge", "advanced-mech-reconstructor", "aravis-impact-drill", "aravis-siege-factory-3");
        sectorGate("checkpoint", "core-dominion", "saxum", "fractura", "terra",
                "aeolian-turbine-generator", "aravis-oil-generator", "aravis-slag-generator");
        sectorGate("dunes", "aravis-heavy-mech-reconstructor", "aravis-siege-factory-4", "afterglow-cannon",
                "incineration", "aravis-advanced-unit-repairer");
        sectorGate("ashes", "aravis-ultimate-mech-reconstructor", "aravis-siege-factory-5", "core-hegemony",
                "depleted-uranium-wall", "depleted-uranium-wall-large", "aravis-force-projector");
        sectorGate("aravis-aegis", "purge");
        sectorGate("terminus", "intergalactic-accelerator");

    }

    @Override
    protected float depthMultiplier(){
        // Layout depth should not turn late branches into an unbounded resource tax.
        return Math.min(6f, 1f + nextDepth() * 0.75f);
    }

    @Override
    protected Seq<Objective> autoObjectives(Block block){
        Seq<Objective> objectives = super.autoObjectives(block);
        objectives.removeAll(objective -> {
            if(!(objective instanceof Research research) || !(research.content instanceof Liquid liquid)) return false;
            boolean optional = false;
            for(var consumer : block.consumers){
                boolean uses = consumer instanceof ConsumeLiquid single && single.liquid == liquid
                        || consumer instanceof ConsumeLiquids multiple && arc.util.Structs.contains(multiple.liquids, stack -> stack.liquid == liquid);
                if(!uses) continue;
                if(!consumer.optional) return false;
                optional = true;
            }
            return optional;
        });
        return objectives;
    }

    @Override protected Item findItem(String name){ return CryonContent.item(name); }
    @Override protected Liquid findLiquid(String name){ return CryonContent.liquid(name); }
    @Override protected Block findBlock(String name){ return CryonContent.block(name); }
    @Override protected UnitType findUnit(String name){ return CryonContent.unit(name); }
    @Override protected SectorPreset findSector(String name){ return CryonContent.sector(name); }
    @Override
    protected String rootNodeName(){
        return Core.bundle.get("planet.cryon-aravis.name");
    }

    @Override protected Block rootBlock(){ return CryonContent.block("core-conquest"); }
    @Override protected Planet rootPlanet(){ return Vars.content.planet("cryon-aravis"); }

    @Override
    protected void afterLoad(mindustry.content.TechTree.TechNode root, Planet planet){
        SectorPreset dunes = findSector("dunes");
        if(dunes != null){
            var mapRules = dunes.rules;
            dunes.rules = rules -> {
                mapRules.get(rules);
                rules.attackMode = false;
                rules.waves = true;
                rules.winWave = 50;
            };
        }
    }

    public static void load(){
        new AravisTechTree().run();
    }
}
