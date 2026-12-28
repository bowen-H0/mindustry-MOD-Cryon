package cryon;

import arc.*;
import arc.files.Fi;
import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.scene.style.TextureRegionDrawable;
import arc.util.*;
import arc.struct.Seq;
import cryon.Content.CryonItems;
import cryon.Content.AravisEnvironment;
import cryon.Content.CryonEnvironment;
import cryon.Content.CryonSectors;
import cryon.Content.PorphyraEnvironment;
import cryon.Content.DestroyerUnit;
import cryon.Content.OblivionUnit;
import cryon.Features.*;
import cryon.Fx.CryonFx;
import cryon.Generator.CryonPlanetGenerator;
import cryon.Generator.AravisPlanetGenerator;
import cryon.Generator.PorphyraPlanetGenerator;
import cryon.Injector.DeuteriumReactorInjector;
import cryon.Injector.HeatBoostTurret;
import cryon.Injector.MeltingDrillInjector;
import cryon.Script.*;
import cryon.TechTree.AravisTechTree;
import cryon.TechTree.PorphyraTechTree;
import cryon.TechTree.CryonTechTree;
import cryon.TechTree.ModPlanetTechTree;
import cryon.Type.*;
import cryon.Type.Constructor.*;
import mindustry.Vars;
import mindustry.ai.types.BuilderAI;
import mindustry.ai.types.FlyingAI;
import mindustry.content.*;
import mindustry.ctype.Content;
import mindustry.ctype.UnlockableContent;
import mindustry.entities.abilities.ShieldRegenFieldAbility;
import mindustry.entities.units.WeaponMount;
import mindustry.game.EventType.*;
import mindustry.content.TechTree.TechNode;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.type.weapons.PointDefenseWeapon;
import mindustry.type.weapons.RepairBeamWeapon;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.world.Block;
import mindustry.world.blocks.campaign.Accelerator;
import mindustry.world.blocks.heat.HeatConductor;
import mindustry.world.blocks.heat.HeatProducer;
import mindustry.world.blocks.payloads.Constructor;
import mindustry.world.blocks.units.UnitFactory;
import mindustry.world.meta.*;
import arc.math.*;
import arc.struct.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.entities.effect.*;
import mindustry.entities.part.DrawPart.*;
import mindustry.entities.part.*;
import mindustry.entities.pattern.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.power.*;
import mindustry.world.blocks.production.*;
import mindustry.world.draw.*;

import java.io.IOException;

import static arc.graphics.g2d.Lines.stroke;
import static arc.math.Angles.randLenVectors;
import static arc.math.Mathf.rand;
import static arc.scene.actions.Actions.color;
import static mindustry.Vars.tilePayload;
import static mindustry.graphics.Layer.plans;
import static mindustry.type.ItemStack.*;
import static mindustry.world.meta.StatValues.ammo;

//This project was developed using AI.
public class CryonJavaMod extends Mod {



    public CryonJavaMod() {
        // Set the faction name before team emblem regions are collected from the atlas.
        NormaTeam.init();
        AllianceTeam.init();
        PioneerTeam.init();
        DisasterFactions.init();
        UnitDisplayOrder.install();
        DatabaseSections.install();
        cryon.Features.ExtinctionStrike.install();
        cryon.Features.ReinforcementArrival.install();
        cryon.Features.ReinforcementCaps.install();
    }

    public static FluxBarrier fluxBarrier;
    public static FluxBarrier    aegisBarrier;


    public static AgitatorBlock agitatorTower;
    public static UniversalUnitAssembler t3universalAssembler;
    public static UniversalUnitAssembler t4universalAssembler;
    public static UniversalUnitAssembler t5universalAssembler;
    public static ConstructorSource constructorSource;
    public static ConstructorSink constructorSink;
    public static ConstructorNode constructorNode;
    public static GenericConstructorSource waveEmitter;
    public static GenericConstructorSource waveReactor;

    public static JavaProcessor javaProcessor;


    public static GenericCrafter cryoElectrolyzer;


    public static ConstructorDrill constructorDrill;

    public static PowerTurret abyss;
    public static PowerTurret themis;
    public static ConstructorTurret kismet;
    public static PowerTurret beacon;
    public static ConstructorTurret aurora;
    public static ConstructorTurret quantum;
    public static ConsumeGenerator piezoGenerator;
    public static NanoWall nanoWallLarge;


    public static StackRouter stackRouter;
    public static WindTurbine windTurbine;
    public static MultiRecipeCrafter metallurgicalFurnace;
    public static MultiRecipeCrafter advancedAlloyFurnace;



    public static UnitType exotic;
    public static UnitType libration;
    public static UnitType lagrange;
    public static UnitType roche;
    public static UnitType threshold;

    public static RBMKReactor.ReactorPart fuelRod;
    public static RBMKReactor.ReactorPart moderator;
    public static RBMKReactor.ReactorPart reflector;
    public static RBMKReactor.ReactorPart neutronAbsorber;
    public static RBMKReactor.ReactorPart control;
    public static RBMKReactor.ReactorPart source;
    public static RBMKReactor.StirlingGenerator stirling;
    public static RBMKReactor.ReactorFeeder reactorFeeder;
    public static RBMKReactor.ReactorController reactorController;








    // ══════════════════════════════════════════════════════════════
    //  loadContent
    // ══════════════════════════════════════════════════════════════
    @Override
    public void loadContent() {
        LoadTiming.measure("loadContent total", this::loadContentTimed);
    }

    private void loadContentTimed() {
        SpaceJump.loadCommands();
        cryon.Story.IntrusionContent.load();
        CryonItems.load();
        cryon.Content.TokamakFusion.load();
        cryon.Content.PlasmaDefense.load();
        cryon.Content.FaultDefense.load();
        cryon.Content.TerraDefense.load();
        cryon.Content.EmberglowDefense.load();
        cryon.Content.PurgeDefense.load();
        cryon.Content.IncinerationDefense.load();
        new MagnesiumWaterGenerator("magnesium-water-generator");
        cryon.Content.SodiumChemistry.load();
        cryon.Content.CryoAlloyProduction.load();
        cryon.Content.NanoEnvironment.load();
        cryon.Content.NanoColonyContent.load();
        CryonCampaignLayers.load();
        cryon.Content.CryonDepthsEnvironment.load();
        UnderwaterEditor.load();
        cryon.Content.PlanetEnvironmentStatuses.load();
        cryon.Content.SubmarineContent.load();
        cryon.Content.OrbitalUnits.load();
        CrystalStatueBlock.loadContent();
        AravisEnvironment.load();
        new AravisDeepWaterPump("aravis-deep-water-pump");
        cryon.Content.AravisRtsUnits.load();
        cryon.Content.AravisSiegeTanks.load();
        PorphyraEnvironment.load();
        new PorphyraTradeTower("porphyra-trade-tower");
        cryon.Content.BioCrawlerUnits.load();
        cryon.Content.SacredRemains.load();
        cryon.Content.MissileTruckUnits.load();
        cryon.Content.ShadowMech.load();
        cryon.Content.MiniQuad.load();
        cryon.Content.PayloadCargoContent.load();
        new TeamFlagProjector("team-flag-projector");
        new TeamFlagProjector("large-team-flag-projector", 4, 2.5f);
        new cryon.Type.PlanetProjector("planet-projector");
        // Keep native accelerator behavior; resolve the HJSON core before native intake capacities are initialized.
        Accelerator originalAccelerator = (Accelerator)Blocks.interplanetaryAccelerator;
        Accelerator accelerator = new Accelerator("intergalactic-accelerator"){
            @Override
            public void init(){
                launchBlock = CryonContent.block("core-hegemony");
                super.init();
            }
        };
        accelerator.requirements(originalAccelerator.category, originalAccelerator.buildVisibility, originalAccelerator.requirements);
        accelerator.researchCostMultiplier = originalAccelerator.researchCostMultiplier;
        accelerator.powerBufferRequirement = originalAccelerator.powerBufferRequirement;
        accelerator.size = 15;
        accelerator.consumePower(originalAccelerator.consPower.usage);
        accelerator.buildCostMultiplier = originalAccelerator.buildCostMultiplier;
        accelerator.scaledHealth = originalAccelerator.scaledHealth;
        new NuclearArbiter("disarmament");
        new UnityTurret("unity");
        new cryon.Type.QuantumCommunicationComputer("quantum-communication-computer");


        new Drill("melting-drill") {{ }};
        new Drill("shattering-drill") {{ }};
        new Drill("coagulation-drill") {{ }};


        fluxBarrier = new FluxBarrier("flux-barrier") {{
            size             = 3;
            category         = Category.effect;
            buildVisibility  = BuildVisibility.shown;

        }};
        aegisBarrier = new FluxBarrier("aegis-barrier") {{
            health=1000;
            size             = 4;
            category         = Category.effect;
            buildVisibility  = BuildVisibility.shown;
            maxShieldHeat =1000f;
            heatDissipationRate = 600f;
            radius = 200f;
            heatCooldownImmuneTime = 150f;

        }
            @Override
            public void init() {
                super.init();
                requirements(Category.effect, with(Items.graphite, 50, Items.phaseFabric, 50, Items.silicon, 120, CryonContent.item("cryo-alloy"),200));
            }
        };

        agitatorTower = new AgitatorBlock("agitator-tower") {{
            size             = 2;
            category         = Category.effect;
            buildVisibility  = BuildVisibility.shown;
            range            = 100f;
            healthThreshold  = 0.30f;
            convertCooldown  = 120f;
            effectColor      = Color.valueOf("f4ba6e");
            hasPower         = true;
            consumePower(3f);
            health           = 600;
            armor            = 4f;
        }};

        t3universalAssembler = new UniversalUnitAssembler("t3universal-assembler") {{
            size             = 5;
            areaSize         = 13;
            category         = Category.units;
            buildVisibility  = BuildVisibility.hidden;
            placeablePlayer  = false;

            hasPower = true;
            consumePower(2.5f);

            researchCostMultiplier = 0.4f;
        }};
        t4universalAssembler=new UniversalUnitAssembler("t4universal-assembler") {{
            size             = 5;
            areaSize         = 13;
            category         = Category.units;
            buildVisibility  = BuildVisibility.hidden;
            placeablePlayer  = false;
            constructorUse  = 50;
            hasPower = true;
            consumePower(5.5f);
            researchCostMultiplier = 0.4f;
        }};
        t5universalAssembler = new UniversalUnitAssembler("t5universal-assembler") {{
            size             = 5;
            areaSize         = 15;
            category         = Category.units;
            buildVisibility  = BuildVisibility.hidden;
            placeablePlayer  = false;
            constructorUse   = 120;
            hasPower         = true;
            consumePower(9f);
            consumeLiquid(Liquids.cryofluid, 3f);
            researchCostMultiplier = 0.3f;
        }};
        constructorSource = new ConstructorSource("constructor-source") {{
            size            = 1;
            production      = 1000000f / 60f;
            category        = Category.power;
            buildVisibility = BuildVisibility.sandboxOnly;
            health          = 200;
        }};

        constructorSink = new ConstructorSink("constructor-sink") {{
            size            = 1;
            consumption     = 1000000f / 60f;
            category        = Category.power;
            buildVisibility = BuildVisibility.sandboxOnly;
            health          = 200;
        }};

        constructorNode = new ConstructorNode("constructor-node") {{
            size            = 1;
            range           = 16;
            category        = Category.power;
            buildVisibility = BuildVisibility.shown;
            health          = 80;
        }};

        waveEmitter = new GenericConstructorSource("construct-wave-emitter") {{
            size = 2;
            health = 300;
            production = 600f;
            craftTime = 90f;
            consumeItem(Items.phaseFabric, 1);

            consumePower(3f);
        }};
        waveReactor = new GenericConstructorSource("wave-reactor") {{
            size = 3;
            health = 300;
            production = 1200f;
            craftTime = 60f;
            consumeItems(new ItemStack[]{
                    new ItemStack(Items.phaseFabric, 1),
                    new ItemStack(Items.silicon, 2)
            });


            consumePower(3f);
        }
            @Override
            public void init() {
                super.init();
                requirements(Category.power, with(Items.surgeAlloy, 60, Items.phaseFabric, 40, Items.graphite, 40,CryonContent.item("aluminum"),120));
            }
        };
        nanoWallLarge = new NanoWall("nano-wall-large") {{
            category = Category.defense;
            buildVisibility = BuildVisibility.shown;
            absorbLasers=true;
        }};

        constructorDrill = new ConstructorDrill("constructor-drill") {{
            requirements(Category.production, new ItemStack[]{
                    new ItemStack(Items.phaseFabric, 20),
                    new ItemStack(Items.graphite,    20),
                    new ItemStack(Items.silicon,     30),
            });
            tier        = 3;
            drillTime   = 150;
            size        = 3;
            constructorConsumption = 4f;
        }};
        piezoGenerator = new ConsumeGenerator("piezo-generator") {{

            size = 2;
            powerProduction = 900f / 60f;
            itemDuration = 60 * 14f;
            envEnabled = Env.any;
            generateEffect = Fx.generatespark;
            drawer = new DrawMulti(new DrawDefault());

            consume(new ConsumeItemCharge(0.1f));
        }
            @Override
            public void init() {
                super.init();
                requirements(Category.power, with(
                        Items.silicon, 75,
                        Items.titanium, 25,
                        Items.graphite, 75,
                        CryonContent.item("neutronite"), 50
                ));
            }};
        new AttributeCrafter("titanium-drill") {{ }};
        new AttributeCrafter("nickel-drill") {{ }};
        new Pump("aluminum-pump") {{ }};

        new SolidPump("cryon-water-extractor") {{ }};
        new AttributeCrafter("slag-extractor") {{ }};






        //Abyss
        abyss = new PowerTurret("abyss"){{


            size = 5;

            var arrayProgress = PartProgress.warmup;
            Color arrayColor = Color.valueOf("6ea8ff");
            float arrayY = -18f, arrayRotSpeed = 1.2f;

            shootSound = Sounds.shootSmite;
            loopSound = Sounds.loopSmelter;
            loopSoundVolume = 1.4f;
            shoot = new ShootPattern(){{
                shots = 1;
                firstShotDelay = 90f;
            }};
            shootWarmupSpeed = 0.04f;
            shootType = new AbyssLightningBulletType();

            drawer = new DrawTurret("cryon-"){{
                parts.addAll(
                        new ShapePart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            sides = 8; hollow = true;
                            stroke = 0f; strokeTo = 2.8f;
                            radius = 32f;
                            layer = Layer.effect;
                            y = arrayY;
                        }},

                        new ShapePart(){{
                            progress = arrayProgress;
                            rotateSpeed = arrayRotSpeed;
                            color = arrayColor;
                            sides = 8; hollow = true;
                            stroke = 0f; strokeTo = 2.0f;
                            radius = 28f;
                            layer = Layer.effect;
                            y = arrayY;
                        }},

                        new ShapePart(){{
                            progress = arrayProgress;
                            rotateSpeed = -arrayRotSpeed * 1.5f;
                            color = arrayColor;
                            sides = 6; hollow = true;
                            stroke = 0f; strokeTo = 2.4f;
                            radius = 20f;
                            layer = Layer.effect;
                            y = arrayY;
                        }},

                        new ShapePart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            circle = true; hollow = true;
                            stroke = 0f; strokeTo = 2.4f;
                            radius = 14f;
                            layer = Layer.effect;
                            y = arrayY;
                        }},

                        new HaloPart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            tri = true; shapes = 8;
                            triLength = 0f; triLengthTo = 14f;
                            radius = 10f;
                            haloRadius = 32f;
                            haloRotateSpeed = arrayRotSpeed * 0.8f;
                            layer = Layer.effect;
                            y = arrayY;
                        }},

                        new HaloPart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            tri = true; shapes = 6;
                            triLength = 0f; triLengthTo = 8f;
                            radius = 7f;
                            haloRadius = 18f;
                            haloRotateSpeed = -arrayRotSpeed * 1.2f;
                            shapeRotation = 180f;
                            layer = Layer.effect;
                            y = arrayY;
                        }},

                        new HaloPart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            sides = 4; hollow = true;
                            stroke = 0f; strokeTo = 2.0f;
                            radius = 4f;
                            haloRadius = 10f;
                            haloRotateSpeed = arrayRotSpeed * 2f;
                            layer = Layer.effect;
                            y = arrayY;
                        }}

                );
            }
                @Override
                public void load(Block block){
                    super.load(block);
                    // The user-supplied abyss.png is the complete body and preview.
                    preview = block.region;
                }
            };

            heatRequirement = 8f;
            maxHeatEfficiency = 1f;
            consumePower(10f);
            unitSort = UnitSorts.strongest;
            recoil = 3f;
            shootY = 3f;
            reload = 300f;
            range = 300;
            shootCone = 15f;
            ammoUseEffect = Fx.casing1;
            health = 12500;
            inaccuracy = 2f;
            rotateSpeed = 10f;
            researchCostMultiplier = 0.05f;
            depositCooldown = 2.0f;

            limitRange(5f);
        }};

        themis = new ThemisTurret("themis");

        kismet = new ConstructorTurret("kismet") {{
            size = 3;
            shootSound = Sounds.shootForeshadow;
            loopSound = Sounds.none;
            shoot = new ShootPattern() {{
                shots = 1;
                firstShotDelay = 0f;
            }};
            shootWarmupSpeed = 0.03f;
            shootType = new KismetBulletType(4.5f, 4f) {{
                width = 10f;
                height = 14f;
                lifetime = 60f;
                linkRange = 110f;
                shareFraction = 1.0f;
                linkColor = Color.valueOf("ff2b2b");
            }};
            drawer = new DrawTurret("reinforced-"){{
                var arrayProgress = PartProgress.recoil;
                Color arrayColor = Color.valueOf("ffb3b3");
                parts.addAll(
                        new HaloPart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            sides = 4; hollow = true;
                            stroke = 0f; strokeTo = 2.2f;
                            radius = 6f;
                            shapes = 1;
                            haloRadius = 0f;
                            haloRotateSpeed = 2f; // 方块本身自转
                            layer = Layer.effect;
                        }},
                        new HaloPart(){{
                            progress = arrayProgress;
                            color = arrayColor;
                            tri = false;
                            shapes = 10;
                            radius = 1.6f;
                            haloRadius = 14f;
                            haloRotateSpeed = -1.2f;
                            layer = Layer.effect;
                        }}
                );
            }};
            reload = 90f;
            range = 220f;
            inaccuracy = 1f;
            rotateSpeed = 6f;
            recoil = 2f;
            shootCone = 20f;
            health = 900;
            armor = 6f;
            hasPower = true;
            hasLiquids=false;

            consumePower(4f);
            consumeConstructor(4f);
            unitSort = (unit, x, y) -> {
                if (KismetBulletType.unitGroup.containsKey(unit)) {
                    return 10000f;
                }
                if (KismetBulletType.markedUnits.contains(unit)) {
                    return 5000f;
                }
                return unit.dst(x, y);
            };
            targetGround = true;
            targetAir = true;
            category = Category.turret;
            buildVisibility = BuildVisibility.shown;
            researchCostMultiplier = 0.3f;
        }
            @Override
            public void init() {
                super.init();
                requirements(Category.turret, with(
                        Items.graphite, 250,
                        Items.phaseFabric, 200,
                        CryonContent.item("neutronite"), 200

                ));
            }
        };
        beacon = new PowerTurret("beacon") {{
            size = 3;

            shootSound = Sounds.none;
            loopSound  = Sounds.none;
            shootEffect = Fx.none;
            smokeEffect = Fx.none;

            shoot = new ShootPattern() {{
                shots = 1;
                firstShotDelay = 0f;
            }};

            shootType = new BeaconBulletType(5f, 0f) {{
                lifetime     = 20f;   // 落点确定前的极短过渡,弹体不可见
                strikeDelay  = 90f;   // 标记后 1.5 秒光束落下
                strikeRadius = 80f;
                strikeDamage = 220f;
                markColor = Color.valueOf("57c2ff");
                beamColor = Color.valueOf("bfe9ff");
            }};

            targetGround = true;  // 直接选定地面坐标点,而不是跟踪单位
            targetAir    = false;
            shootCone    = 360f;

            range      = 260f;
            reload     = 180f;
            inaccuracy = 0f;
            rotateSpeed = 6f;

            hasPower = true;
            consumePower(6f);

            health = 700;
            armor  = 5f;
            recoil=0;
            category        = Category.turret;
            buildVisibility = BuildVisibility.shown;
            hasLiquids=false;

            researchCostMultiplier = 0.3f;


        }
            @Override
            public void init() {
                super.init();
                requirements(Category.turret, with(
                        Items.silicon, 150,
                        Items.phaseFabric, 150,
                        CryonContent.item("farstar-alloy"), 200

                ));
            }};
        Effect auroraTrail = new Effect(28f, e -> {
            // 多层光带叠加，制造极光的层次感
            for(int i = 0; i < 3; i++){
                float offset = i * 6f - 6f; // 三层轨迹左右微微错开
                float widthMul = 1f - i * 0.25f;

                // 用噪声让颜色随时间、随位置流动，制造"飘动"的极光感
                float colorShift = Mathf.absin(e.time + i * 30f, 12f, 1f);
                Draw.color(
                        Color.valueOf("ffffff"),
                        Color.valueOf("d94dff"),
                        Mathf.clamp(e.fin() + colorShift * 0.3f)
                );
                Draw.alpha(e.fout() * (0.9f - i * 0.25f));

                stroke(3.2f * widthMul * e.fout());
                Tmp.v1.trns(e.rotation + 90f, offset);
                Lines.lineAngle(
                        e.x + Tmp.v1.x, e.y + Tmp.v1.y,
                        e.rotation, 9f + i * 2f
                );
            }

            // 中心一条更亮更细的白紫核心线，增加"华丽感"
            Draw.color(Color.white);
            Draw.alpha(e.fout());
            stroke(1.4f * e.fout());
            Lines.lineAngle(e.x, e.y, e.rotation, 10f);

            // 随机小光点点缀，像极光边缘的星芒闪烁
            Draw.color(Color.valueOf("d94dff"));
            Draw.alpha(e.fout() * 0.8f);
            randLenVectors(e.id, 2, 6f * e.fin(), e.rotation, 40f, (x, y) -> {
                Fill.circle(e.x + x, e.y + y, 1.1f * e.fout());
            });

            Drawf.light(e.x, e.y, 30f * e.fout(), Color.valueOf("d94dff"), 0.6f * e.fout());

            Draw.reset();
        });

        Effect auroraShoot = new Effect(18f, e -> {
            Draw.color(Color.white, Color.valueOf("d94dff"), e.fin());
            Draw.alpha(e.fout());

            // 中心闪光
            Fill.circle(e.x, e.y, 5f * e.fout());

            // 环形波纹向外扩散
            stroke(2f * e.fout());
            Lines.circle(e.x, e.y, 4f + 10f * e.fin());

            // 几道放射状光刺，模拟蓄能炮口的华丽感
            randLenVectors(e.id, 5, 14f * e.fin(), e.rotation, 50f, (x, y) -> {
                Lines.lineAngle(e.x, e.y, Mathf.angle(x, y), 3f * e.fout());
            });

            Drawf.light(e.x, e.y, 70f * e.fout(), Color.valueOf("d94dff"), 0.8f * e.fout());

            Draw.reset();
        });

        Effect auroraHit = new Effect(30f, e -> {
            // 白紫爆闪核心
            Draw.color(Color.white, Color.valueOf("d94dff"), e.fin());
            Draw.alpha(e.fout());
            Fill.circle(e.x, e.y, 6f * e.fout());

            // 多层扩散冲击环
            for(int i = 0; i < 2; i++){
                float delay = i * 0.15f;
                float fin = Mathf.clamp(e.fin() - delay);
                Draw.alpha(e.fout() * (1f - i * 0.4f));
                stroke(2.2f * (1f - i * 0.3f));
                Lines.circle(e.x, e.y, 3f + 22f * fin);
            }

            // 破碎光屑向外飞溅
            Draw.color(Color.valueOf("d94dff"));
            randLenVectors(e.id, 8, 4f + 20f * e.fin(), (x, y) -> {
                Draw.alpha(e.fout());
                Fill.circle(e.x + x, e.y + y, 1.3f * e.fout());
            });

            Drawf.light(e.x, e.y, 60f * e.fout(), Color.valueOf("d94dff"), 0.9f * e.fout());

            Draw.reset();
        });

        Effect auroraPierce = new Effect(16f, e -> {
            Draw.color(Color.white, Color.valueOf("d94dff"), e.fin());
            Draw.alpha(e.fout());

            // 较小的穿透闪光，不如命中特效那么夸张
            Fill.circle(e.x, e.y, 3f * e.fout());
            stroke(1.4f * e.fout());
            Lines.circle(e.x, e.y, 2f + 8f * e.fin());

            // 少量碎光点，表示能量泄漏
            randLenVectors(e.id, 3, 3f + 6f * e.fin(), e.rotation, 30f, (x, y) -> {
                Fill.circle(e.x + x, e.y + y, 0.9f * e.fout());
            });

            Drawf.light(e.x, e.y, 25f * e.fout(), Color.valueOf("d94dff"), 0.5f * e.fout());

            Draw.reset();
        });

        Effect auroraDespawn = new Effect(22f, e -> {
            Draw.color(Color.valueOf("d94dff"), Color.white, e.fout());
            Draw.alpha(e.fout());

            // 光束末端收缩成一点后消散
            Fill.circle(e.x, e.y, 4f * e.fout());
            stroke(1.6f * e.fout());
            Lines.circle(e.x, e.y, 6f * e.fin());

            Drawf.light(e.x, e.y, 20f * e.fout(), Color.valueOf("d94dff"), 0.4f * e.fout());

            Draw.reset();
        });
        aurora = new ConstructorTurret("aurora"){
            RailBulletType auroraBullet;

            {
                float brange = range = 380f;


                auroraBullet = new RailBulletType(){{
                    shootEffect   = auroraShoot;
                    hitEffect     = auroraHit;
                    pierceEffect  = auroraPierce;
                    despawnEffect = auroraDespawn;
                    pointEffect   = auroraTrail;
                    hitColor      = Color.valueOf("ffffff");
                    pointEffectSpace = 20f;
                    damage = 1200;
                    pierceDamageFactor = 1f;
                    length = brange;
                    hitShake = 5f;
                    ammoMultiplier = 1f;
                    statusDuration = 360f;
                }};

                ammo(ObjectMap.of(Items.surgeAlloy, auroraBullet));
                shootType = auroraBullet;

                maxAmmo = 40;
                ammoPerShot = 5;
                rotateSpeed = 2f;
                reload = 160f;
                ammoUseEffect = Fx.casing3Double;
                recoil = 5f;
                cooldownTime = reload;
                shake = 4f;
                size = 4;
                shootCone = 2f;
                shootSound = Sounds.shootForeshadow;
                unitSort = UnitSorts.strongest;
                envEnabled |= Env.space;

                scaledHealth = 150;
                hasLiquids=false;
                depositCooldown = 2.0f;

                hasPower = true;
                consumePower(28f);
                consumeConstructor(20f);
            }

            @Override
            public void init() {
                super.init();
                auroraBullet.status = Vars.content.statusEffect("cryon-imbalance");
                requirements(Category.turret, with(
                        Items.silicon, 700,
                        Items.surgeAlloy, 150,
                        Items.phaseFabric, 600,
                        CryonContent.item("aluminum"), 550
                ));
            }
        };
        quantum = new ConstructorTurret("quantum"){
            BasicBulletType quantumBullet;
            {
                float brange = range = 220f;

                quantumBullet = new BasicBulletType(11f, 65){{
                    width = 11f;
                    height = 16f;
                    lifetime = brange / speed;
                    hitEffect = Fx.hitBulletColor;
                    despawnEffect = Fx.hitBulletColor;
                    hitColor = Color.valueOf("ffffff");
                    backColor = Color.valueOf("fc7272");
                    frontColor = Color.valueOf("ffb7b7");

                    trailColor = Color.valueOf("fc7272");
                    trailWidth = 2.4f;
                    trailLength = 12;

                    ammoMultiplier = 4f;
                    pierceCap = 1;
                    reloadMultiplier = 1f;
                    knockback = 1.2f;
                    inaccuracy = 2f;

                    pierceArmor = true;
                    armorMultiplier = 0.3f;

                    splashDamage = 25f;
                    splashDamageRadius = 15f;
                    hitShake = 2f;
                    statusDuration = 30f;
                }};
                ammo(ObjectMap.of(Items.thorium, quantumBullet));
                shootType = quantumBullet;
                maxAmmo = 100;
                ammoPerShot = 1;
                rotateSpeed = 5f;
                reload = 5f;
                shootCone = 10f;
                recoil = 0.5f;
                cooldownTime = reload;
                shake = 3f;
                size = 4;
                shootSound = Sounds.shootAlpha;
                unitSort = UnitSorts.strongest;
                scaledHealth = 180;
                depositCooldown = 1.5f;
                hasLiquids=false;

                hasPower = true;
                consumePower(24f);
                consumeConstructor(28f);
            }
            @Override
            public void init() {
                super.init();
                quantumBullet.status = Vars.content.statusEffect("cryon-decay");
                requirements(Category.turret, with(
                        Items.silicon, 550,
                        Items.graphite, 550,
                        Items.surgeAlloy, 300,
                        Items.phaseFabric, 300,
                        CryonContent.item("farstar-alloy"), 500

                ));
            }
        };
        stackRouter = new StackRouter("stack-router") {{
            size             = 1;
            category         = Category.distribution;
            buildVisibility  = BuildVisibility.shown;
            health           = 90;
            itemCapacity     = 20;
            recharge         = 1.2f;
        }
            @Override
            public void init() {
                super.init();
                stackRouter.requirements(Category.distribution, with(
                        CryonItems.ferrum, 20,
                        Items.copper, 15
                ));
            }};

        metallurgicalFurnace = new MultiRecipeCrafter("metallurgical-furnace") {{
            waterCooling = new cryon.Type.WaterCooling(0.1f, 1.5f);
            size = 2;
            health = 400;
            category = Category.crafting;
            hasPower = true;
            hasItems = true;
            hasLiquids = false;
            itemCapacity = 20;
            consumePower(2f);

            requirements(Category.crafting, ItemStack.with(
                    Items.copper, 60,
                    CryonItems.ferrum, 80
            ));

            recipes.add(new CraftRecipe(
                    new ItemStack[]{
                            new ItemStack(Items.coal, 2),
                            new ItemStack(Items.sand, 3)
                    },
                    new ItemStack[]{
                            new ItemStack(Items.silicon, 2)
                    },
                    90f
            ));

            recipes.add(new CraftRecipe(
                    new ItemStack[]{
                            new ItemStack(Items.copper, 3)
                    },
                    new ItemStack[]{
                            new ItemStack(Items.lead, 2)
                    },
                    60f
            ));
            recipes.add(new CraftRecipe(
                    new ItemStack[]{
                            new ItemStack(Items.coal, 1),
                            new ItemStack(CryonItems.ferrum, 3)
                    },
                    new ItemStack[]{
                            new ItemStack(CryonItems.steel, 2)
                    },
                    120f
            ));
            recipes.add(new CraftRecipe(
                    new ItemStack[]{
                            new ItemStack(Items.coal, 2),
                            new ItemStack(CryonItems.ferrum, 5)
                    },
                    new ItemStack[]{
                            new ItemStack(CryonItems.hardSteel, 2)
                    },
                    210f
            ));
            recipes.add(new CraftRecipe(
                    new ItemStack[]{
                            new ItemStack(CryonItems.steel, 3),
                            new ItemStack(CryonItems.manganese, 2),
                            new ItemStack(Items.coal, 2)
                    },
                    new ItemStack[]{
                            new ItemStack(CryonItems.armorAlloy, 1)
                    },
                    300f
            ));
            recipes.add(new CraftRecipe(
                    new ItemStack[]{
                            new ItemStack(CryonItems.armorAlloy, 2),
                            new ItemStack(Items.coal, 4),
                            new ItemStack(CryonItems.manganese, 2),
                            new ItemStack(CryonItems.nickel, 3)
                    },
                    new ItemStack[]{
                            new ItemStack(CryonItems.ashesAlloy, 2)
                    },
                    420f
            ));

            drawer = new DrawMulti(
                    new DrawDefault(),
                    new DrawFlame()
            );
        }};

        advancedAlloyFurnace = new MultiRecipeCrafter("advanced-alloy-furnace") {{
            waterCooling = new cryon.Type.WaterCooling(0.2f, 1.5f);
            size = 4;
            health = 1800;
            hasPower = true;
            hasItems = true;
            itemCapacity = 80;
            consumePower(10f);
            requirements(Category.crafting, ItemStack.with(
                    CryonItems.ferrum, 320, CryonItems.hardSteel, 180,
                    CryonItems.armorAlloy, 100, Items.silicon, 220));
            // Same material ratios; roughly five times the starter furnace throughput.
            recipes.add(new CraftRecipe(
                    ItemStack.with(CryonItems.steel, 12, CryonItems.manganese, 8, Items.coal, 8),
                    ItemStack.with(CryonItems.armorAlloy, 4), 240f));
            recipes.add(new CraftRecipe(
                    ItemStack.with(CryonItems.armorAlloy, 8, Items.coal, 16,
                            CryonItems.manganese, 8, CryonItems.nickel, 12),
                    ItemStack.with(CryonItems.ashesAlloy, 8), 360f));
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
        }};
        windTurbine = new WindTurbine("wind-turbine") {{
            size = 2;
            health = 260;
            clearAreaSize = 9;        // 以自身为中心，9x9范围内不能有其他建筑/障碍
            powerProduction = 2f;     // 120 power/second at full spin-up
            spinUpTime = 60f * 10f;   // 大约10秒爬升到满功率
            spinDownMultiplier = 3f;  // 一旦被挡住，回落速度是爬升速度的3倍（更快停下来）

            requirements(Category.power, ItemStack.with(
                    Items.copper, 160,
                    CryonItems.ferrum, 100
            ));
        }};
        //tank
        //new UnitType("buffer") {{ }};
        //new UnitType("guardian") {{ }};
        //new UnitType("peak") {{ }};
        //new UnitType("blaze") {{ }};
        //new UnitType("eternal") {{ }};
        //mech
        //new UnitType("comet") {{ }};
        //new UnitType("bolide") {{ }};
        //new UnitType("umbra") {{ }};
        //new UnitType("sagitta") {{ }};
        //new UnitType("hydra") {{ }};
        //legs
        //new UnitType("benignitas") {{ }};
        //new UnitType("salus") {{ }};
        //new UnitType("propugno") {{ }};
        //new UnitType("ratio") {{ }};
        //new UnitType("veritas") {{ }};
        //air
        //new UnitType("littorina") {{ }};
        //new UnitType("natica") {{ }};
        //new UnitType("murex") {{ }};
        //new UnitType("charonia") {{ }};
        //new UnitType("syrinx") {{ }};
        //air support
        //new UnitType("nadir") {{ }};

        //new UnitType("apex") {{ }};

    exotic = new UnitType("exotic") {{
            constructor = PayloadUnit::create;   // 运货关键

            flying = true;
            health = 600f;
            armor = 5f;
            speed = 2.6f;
            rotateSpeed = 6f;
            hitSize = 18f;
            itemCapacity = 60;
            buildSpeed = 2.2f;
            buildBeamOffset = 5.5f;

            targetAir = true;
            targetGround = true;
            circleTarget = false;
            faceTarget = true;
            lowAltitude = true;
            aiController = BuilderAI::new;
            mineTier = 3;
            mineSpeed = 5f;
            mineItems = Seq.with(
                    CryonContent.item("aluminum"),
                    CryonContent.item("crystal-sand"),
                    CryonContent.item("magnesium"),
                    CryonContent.item("dry-ice"),
                    Items.titanium,
                    Items.graphite,
                    CryonContent.item("nickel"),
                    CryonContent.item("salt"),
                    Items.scrap
            );

            payloadCapacity = (2 * 2) * tilePayload;

            engineSize = 0f;
            engines.add(new UnitEngine(0f, -10f, 5.2f, -90f));

            weapons.add(
                    new Weapon("cryon-exotic-gun") {{
                        mirror = true; reload = 6f; x = 4f; y = 3f;
                        shootCone = 10f; inaccuracy = 2f;
                        bullet = new BasicBulletType(8f, 6f) {{
                            lifetime = 20f;
                            collidesAir = true; collidesGround = true;
                            healPercent = 6f; collidesTeam = true;
                            homingPower = 0.1f; homingRange = 60f;
                            width = 5f; height = 9f;
                            backColor = Color.valueOf("b6ffb0");
                            frontColor = Color.white;
                            trailColor = Color.valueOf("7dffa0");
                            trailWidth = 1.8f; trailLength = 5;
                            shootEffect = Fx.none;
                            hitEffect = Fx.hitSquaresColor;
                            despawnEffect = Fx.hitSquaresColor;
                        }};
                    }},
                    new RepairBeamWeapon("cryon-exotic-repair") {{
                        x = 6f; y = -4f; shootY = 6f;
                        beamWidth = 0.9f; mirror = true; repairSpeed = 0.9f;
                        bullet = new BulletType() {{ maxRange = 90f; }};
                    }}
            );
        }};
        libration = new UnitType("libration") {{
            constructor = PayloadUnit::create;   // 保持和 exotic 一样能运货

            flying = true;
            health = 8000f;
            armor = 12f;
            speed = 2.8f;
            accel = 0.06f;
            drag = 0.04f;
            rotateSpeed = 4.5f;
            hitSize = 36f;
            itemCapacity = 200;
            buildSpeed = 4.5f;
            buildBeamOffset = 4f;

            targetAir = true;
            targetGround = true;
            circleTarget = false;
            faceTarget = true;
            lowAltitude = true;
            aiController = BuilderAI::new;

            mineTier = 4;
            mineSpeed = 9f;
            mineItems = Seq.with(
                    CryonContent.item("aluminum"),
                    CryonContent.item("crystal-sand"),
                    CryonContent.item("magnesium"),
                    CryonContent.item("dry-ice"),
                    Items.titanium,
                    Items.graphite,
                    CryonContent.item("nickel"),
                    CryonContent.item("salt"),
                    Items.scrap
            );
            mineBeamOffset = 4f;
            payloadCapacity = (3 * 3) * tilePayload;   // exotic 是 2x2，这里 3x3

            engineSize = 0f;
            engines.add(
                    new UnitEngine(0f, -22f, 9f, -90f),
                    new UnitEngine(-12f, -18f, 5f, -90f),
                    new UnitEngine(12f, -18f, 5f, -90f)
            );

            weapons.add(
                    // 正中间的脉冲激光
                    new Weapon("cryon-libration-pulse") {{
                        mirror = false;
                        rotate = false;          // 固定朝前,靠机身转向瞄准
                        x = 0f;
                        y = 4f;
                        shootY = 12f;
                        reload = 45f;
                        shootCone = 8f;
                        inaccuracy = 0f;
                        recoil = 3f;
                        shake = 3f;
                        shootSound = Sounds.shootLaser;


                        // 一次连发 3 道脉冲
                        shoot = new ShootPattern() {{
                            shots = 3;
                            shotDelay = 6f;
                        }};

                        bullet = new LaserBulletType(45f) {{
                            length = 320f;
                            width = 26f;
                            lifetime = 22f;
                            colors = new Color[]{
                                    Color.valueOf("7dffa0").a(0.4f),
                                    Color.valueOf("b6ffb0"),
                                    Color.white
                            };
                            hitColor = Color.valueOf("b6ffb0");
                            sideAngle = 25f;
                            sideWidth = 1.2f;
                            sideLength = 60f;
                            hitEffect = Fx.none;

                            shootEffect = Fx.none;
                            chargeEffect = Fx.none;
                            healPercent = 8f;
                            collidesTeam = true;
                            lightning = 2;
                            lightningLength = 10;
                            lightningDamage = 40f;
                            lightningColor = Color.valueOf("b6ffb0");
                        }};
                    }}
            );
        }};
        Effect lagrangeCharge = new Effect(60f, 200f, e -> {
            Color c = Color.valueOf("b6ffb0");

            Draw.color(c, Color.white, e.fin());
            Fill.circle(e.x, e.y, 4f + 18f * e.fin() * e.fin());

            Draw.color(c);
            stroke(1f + 3f * e.fin());
            Lines.circle(e.x, e.y, 60f * e.fout());
            Lines.circle(e.x, e.y, 30f * e.fout() * e.fout());

            randLenVectors(e.id, 14, 90f * e.fout(), (x, y) -> {
                Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y) + 180f, 4f + 10f * e.fin());
            });

            Drawf.light(e.x, e.y, 60f + 120f * e.fin(), c, 0.8f * e.fin());
            Draw.reset();
        }).followParent(true).rotWithParent(true);

        lagrange = new UnitType("lagrange") {{
            constructor = PayloadUnit::create;
            range = 600f;

            flying = true;
            health = 20000f;
            armor = 20f;
            speed = 2.2f;
            accel = 0.05f;
            drag = 0.05f;
            rotateSpeed = 2.8f;
            hitSize = 56f;
            itemCapacity = 400;
            buildSpeed = 8f;
            buildBeamOffset = 16f;

            targetAir = true;
            targetGround = true;
            circleTarget = false;
            faceTarget = true;
            lowAltitude = true;
            aiController = BuilderAI::new;

            mineTier = 5;
            mineBeamOffset = 16f;
            mineSpeed = 14f;
            mineItems = Seq.with(
                    CryonContent.item("aluminum"),
                    CryonContent.item("crystal-sand"),
                    CryonContent.item("magnesium"),
                    CryonContent.item("dry-ice"),
                    Items.titanium,
                    Items.graphite,
                    CryonContent.item("nickel"),
                    CryonContent.item("salt"),
                    Items.scrap
            );

            payloadCapacity = (4 * 4) * tilePayload;   // libration 3x3 -> 4x4

            engineSize = 0f;
            float posY=-42;
            engines.add(
                    new UnitEngine(0f, posY, 14f, -90f),
                    new UnitEngine(-20f, posY-4, 8f, -90f),
                    new UnitEngine(20f, posY-4, 8f, -90f)
            );
            engines.add(
                    new UnitEngine(-32f, posY+2, 6f, -90f),
                    new UnitEngine(32f, posY+2, 6f, -90f)
            );

            weapons.add(
                    // 正中间的超大激光
                    new Weapon("cryon-lagrange-laser") {{
                        mirror = false;
                        rotate = false;
                        x = 0f;
                        y = 14f;
                        shootY = 20f;
                        reload = 480f;             // 8 秒一次
                        shootCone = 4f;
                        inaccuracy = 0f;
                        recoil = 8f;
                        shake = 10f;
                        shootSound = Sounds.shootCorvus;

                        shoot = new ShootPattern() {{
                            shots = 1;
                            firstShotDelay = 60f;
                        }};
                        shootStatus = StatusEffects.unmoving;
                        shootStatusDuration = 60f + 60f;

                        bullet = new LaserBulletType(312.5f) {{
                            rangeOverride = 600f;
                            length = 600f;
                            width = 90f;
                            lifetime = 60f;
                            colors = new Color[]{
                                    Color.valueOf("7dffa0").a(0.4f),
                                    Color.valueOf("b6ffb0"),
                                    Color.white
                            };
                            hitColor = Color.valueOf("b6ffb0");
                            sideAngle = 30f;
                            sideWidth = 2f;
                            sideLength = 120f;
                            largeHit = true;
                            hitShake = 12f;
                            hitEffect = Fx.hitLancer;
                            shootEffect = Fx.lancerLaserShoot;
                            chargeEffect = lagrangeCharge;

                            healPercent = 15f;
                            collidesTeam = true;

                        }};
                    }}
            );
        }};
        new UnitType("vain") {{ }};
        roche = new UnitType("roche") {{
            constructor = UnitEntity::create;
            aiController = FlyingAI::new;

            flying = true;
            health = 200000f;
            armor = 26f;
            speed = 0.55f;
            rotateSpeed = 1.1f;
            hitSize = 112f;
            itemCapacity = 200;
            targetAir = true;
            targetGround = true;
            faceTarget = true;
            lowAltitude = true;
            engineSize = 16f;
            engineOffset = 80f;
            engines.add(
                    new UnitEngine( 56f, -42f, 16f, -90f),
                    new UnitEngine(-56f, -42f, 16f, -90f)
            );

            ReflectShieldAbility hugeShield = new ReflectShieldAbility();
            hugeShield.reflectRadius = 160f;
            hugeShield.reflectMaxDamage = 25000f;
            hugeShield.shieldCooldown = 120f;
            hugeShield.reflectAngleMin = 150f;
            hugeShield.reflectAngleMax = 210f;
            abilities.add(hugeShield);
            abilities.add(new ShieldRegenFieldAbility(
                    1500f,
                    40000f,
                    60f,
                    480f
            ));
            abilities.add(new RocheFieldAbility(
                    600f,
                    180f,
                    420f
            ));
            weapons.add(new Weapon("cryon-roche-meltdown") {{
                x = 0f;
                y = 40f;
                mirror = false;
                rotate = false;
                continuous = true;
                parentizeEffects = true;
                reload = 720f;
                recoil = 0f;
                shake = 6f;
                shootY = 3f;
                shoot.firstShotDelay = 180f;
                chargeSound = Sounds.chargeCorvus;
                shootSound = Sounds.shootMeltdown;
                cooldownTime = 300f;

                bullet = new ContinuousLaserBulletType(150f) {{
                    length = 380f;
                    width = 64f;
                    lifetime = 300f;
                    drawSize = 2000f;
                    largeHit = true;
                    shake = 4f;
                    hitShake = 6f;
                    hitColor = Color.valueOf("ff3030");
                    hitEffect = Fx.hitMeltdown;
                    despawnEffect = Fx.smokeCloud;
                    smokeEffect = Fx.none;
                    chargeEffect = CryonFx.gammaCharge;

                    incendChance = 0.4f;
                    incendSpread = 12f;
                    incendAmount = 1;

                    colors = new Color[]{
                            Color.valueOf("ff0000").a(0.25f),
                            Color.valueOf("ff2020").a(0.55f),
                            Color.valueOf("ff6a6a"),
                            Color.white
                    };
                }};

                shootStatus = StatusEffects.slow;
                shootStatusDuration = bullet.lifetime + shoot.firstShotDelay;
            }});

            // ---------- 5 组穿透机枪----------
            float[][] mgPos = {{34f, 30f}, {44f, 22f}, {54f, 14f}, {64f, 6f}, {74f, -2f}};
            for(float[] p : mgPos){
                weapons.add(new Weapon("cryon-roche-mg") {{
                    x = p[0];
                    y = p[1];
                    rotate = true;
                    mirror = true;
                    reload = 9f;
                    recoil = 1.5f;
                    shootY = 6f;
                    bullet = new BasicBulletType(11f, 34f) {{
                        lifetime = 26f;
                        collidesAir = true;
                        collidesGround = true;
                        pierce = true;
                        pierceBuilding = true;
                        pierceCap = 4;
                        width = 5f;
                        height = 26f;
                        backColor = Color.valueOf("b3202a");
                        frontColor = Color.valueOf("ffd9d9");
                        trailColor = Color.valueOf("ff5050");
                        trailWidth = 2.2f;
                        trailLength = 10;
                        hitColor = Color.valueOf("ffb3b3");
                        lightColor = Color.valueOf("ff5050");
                        lightRadius = 26f;
                        lightOpacity = 0.6f;
                    }};
                }});
            }

            // ---------- 一对赤红色轨道炮 ----------
            Color railBack = Color.valueOf("ff1e3c");   // 赤红
            Color railFront = Color.valueOf("ffe3e3");

            weapons.add(new Weapon("cryon-roche-railgun") {{
                x = 34f;
                y = 10f;
                rotate = true;
                rotateSpeed = 3f;
                mirror = true;
                alternate = true;
                reload = 180f;
                recoil = 8f;
                shake = 5f;
                shootY = 16f;
                cooldownTime = 120f;
                shootSound = Sounds.shootForeshadow;

                bullet = new RailBulletType() {{
                    length = 760f;
                    damage = 900f;
                    pierceDamageFactor = 0.3f;   // 每穿透一个目标伤害衰减
                    pointEffectSpace = 20f;
                    hitShake = 6f;
                    hitColor = railBack;
                    collidesAir = true;
                    collidesGround = true;

                    shootEffect   = CryonFx.railgunShoot(railFront, railBack);
                    hitEffect     = CryonFx.railgunHit(railFront, railBack);
                    pierceEffect  = CryonFx.railgunPierce(railFront, railBack);
                    despawnEffect = CryonFx.railgunDespawn(railFront, railBack);
                    pointEffect   = CryonFx.railgunTrail(railFront, railBack);
                }};
            }});

        }};
        threshold = new UnitType("threshold") {{
            constructor = UnitEntity::create;
            aiController = FlyingAI::new;

            flying = true;
            health = 150000f;          // roche 为 200000,更脆
            armor = 22f;
            speed = 0.70f;
            rotateSpeed = 1.2f;
            hitSize = 104f;
            itemCapacity = 200;
            targetAir = true;
            targetGround = true;
            faceTarget = true;
            lowAltitude = true;
            engineSize = 20f;
            engineOffset = 76f;

            ReflectShieldAbility shield = new ReflectShieldAbility();
            shield.reflectRadius = 150f;
            shield.reflectMaxDamage = 20000f;
            shield.shieldCooldown = 120f;
            shield.reflectAngleMin = 150f;
            shield.reflectAngleMax = 210f;
            abilities.add(shield);
            abilities.add(new ShieldRegenFieldAbility(1200f, 30000f, 60f, 480f));
            abilities.add(new ThresholdFieldAbility(380f, 600f, 10f));

            // ---------- 主武器:黑洞炮 ----------
            weapons.add(new Weapon("cryon-threshold-singularity") {{
                x = 0f;
                y = 0f;
                mirror = false;
                rotate = false;
                reload = 1100f;
                recoil = 4f;
                shake = 8f;
                shootY = 6f;
                shoot.firstShotDelay = 100f;
                chargeSound = Sounds.chargeCorvus;
                shootSound = Sounds.shootForeshadow;
                cooldownTime = 200f;

                bullet = new BlackHoleBulletType(1.3f, 420f) {{
                    startRadius = 8f;
                    maxRadius = 130f;
                    tickDamage = 200f;
                    damageInterval = 6f;
                    explodeRadius = 200f;
                    explodeDamage = 4000f;
                    chargeEffect = Fx.none;
                }};
            }});


            final Rand mineRand = new Rand();

            weapons.add(new Weapon("cryon-threshold-mine") {{
                x = 40f;
                y = 0f;
                rotate = true;
                rotateSpeed = 4f;
                mirror = true;
                alternate = true;
                reload = 45f;
                recoil = 4f;
                shootY = 10f;
                inaccuracy = 12f;
                shootCone = 30f;
                shootSound = Sounds.shootQuad;

                bullet = new MineBulletType(8f, 1800f, 110f) {{
                    lifetime = 480f;
                    drag = 0.03f;
                    rangeOverride = 260f;
                    armTime = 40f;
                    triggerRadius = 48f;
                }};
            }
                @Override
                public void update(Unit unit, WeaponMount mount){
                    // 玩家操控时保持原样
                    if(!unit.isPlayer()){
                        // 每 60 tick 换一个随机方向和距离，同一时间段内保持不变，炮管有时间转过去
                        int bucket = (int)(Time.time / 60f);
                        mineRand.setSeed(unit.id * 31L + (mount.side ? 1 : 0) * 7919L + bucket * 104729L);

                        float ang = mineRand.random(360f);
                        float dst = mineRand.random(80f, 250f);

                        mount.aimX = unit.x + Angles.trnsx(ang, dst);
                        mount.aimY = unit.y + Angles.trnsy(ang, dst);
                        mount.shoot = true;
                        mount.rotate = true;
                    }
                    super.update(unit, mount);
                }
            });
        }};

        // craft
        new GenericCrafter("silicon-separator") {{ }};
        new GenericCrafter("magnesium-converter") {{ }};
        new GenericCrafter("electric-arc-graphitizer") {{ }};
        cryoElectrolyzer = new GenericCrafter("cryo-electrolyzer"){{


            size = 3;
            health = 240;
            craftTime = 60f;
            rotate = true;
            invertFlip = true;
            group = BlockGroup.liquids;

            itemCapacity = 0;
            liquidCapacity = 30f;

            consumeLiquid(Liquids.water, 2f);
            consumePower(1.5f);

            outputLiquids = LiquidStack.with(
                    Liquids.hydrogen, 2f,
                    Liquids.ozone, 1.2f
            );
            liquidOutputDirections = new int[]{1, 3};

            ambientSound = Sounds.loopElectricHum;
            ambientSoundVolume = 0.08f;

            regionRotated1 = 3;

            drawer = new DrawMulti(
                    new DrawRegion("-bottom"),
                    new DrawLiquidTile(Liquids.water, 2f),
                    new DrawBubbles(Color.valueOf("7693e3")){{
                        sides = 10;
                        recurrence = 3f;
                        spread = 6;
                        radius = 1.5f;
                        amount = 20;
                    }},
                    new DrawRegion(),
                    new DrawLiquidOutputs(),
                    new DrawGlowRegion(){{
                        alpha = 0.7f;
                        color = Color.valueOf("c4bdf3");
                        glowIntensity = 0.3f;
                        glowScale = 6f;
                    }}
            );

        }
            @Override
            public void init() {
                super.init();
                requirements(Category.crafting, with(CryonContent.item("aluminum"), 60, Items.silicon, 40, Items.graphite, 40));
            }
        };
        new GenericCrafter("nitrogen-separator") {{ }};
        //forge
        new GenericCrafter("farstar-forge") {{ }};
        new GenericCrafter("surge-alloy-forge") {{ }};

        new GenericCrafter("nano-material-weaver") {{ }};
        new LegacyFusionCrafter("fusion-casting-furnace") {{ }};

        //cooling
        new GenericCrafter("dry-ice-sublimator") {{ }};
        new GenericCrafter("titanium-water-condenser") {{ }};
        //phase
        new HeatCrafter("quartz-reactor") {{ }};
        new GenericCrafter("neutron-activator") {{ }};
        new GenericCrafter("phase-constructor") {{ }};
        //salt
        new GenericCrafter("molten-salt-electrolyzer") {{ }};

        new GenericCrafter("sodium-carbon-fixer") {{ }};
        //other
        new Separator("scrap-pyrolyzer") {{ }};

        //heat
        new HeatConductor("cryo-heat-redirector") {{ }};
        new HeatProducer("cryo-electric-heater") {{ }};
        new HeatProducer("heating-furnace") {{ }};
        //  HYPERION CLASS DREADNOUGHT
        UnitType hyperion = new UnitType("hyperion") {{
            constructor = UnitEntity::create;
            aiController = FlyingAI::new;

            flying = true;
            health = 500000f;
            armor = 30f;
            speed = 0.25f;
            rotateSpeed = 0.6f;
            hitSize = 200.f;
            itemCapacity = 5000;

            targetAir = true;
            targetGround = true;
            faceTarget = false;
            lowAltitude = true;

            engineSize = 0f;
            engineOffset = 200f;
            float eY = -160f;
            engines.add(
                    new UnitEngine(  0f, eY,        30f, -90f),   // 中央主引擎
                    new UnitEngine(-50f, eY+20,  10f, -90f),   // 左内
                    new UnitEngine( 50f, eY+20,  10f, -90f)  // 右内
            );


            // ---------- 武器系统 ----------
            Color hyperionBack  = Color.valueOf("4fa8ff");   // 科技蓝
            Color hyperionFront = Color.valueOf("e6f4ff");



            int pdPerSide = 12;
            for(int i = 0; i < pdPerSide; i++){
                float t = i / (float)(pdPerSide - 1);       // 0 → 1
                float py = Mathf.lerp(100f, -100f, t);      // +100 → -100 线性
                float px = 20f;

                weapons.add(new PointDefenseWeapon("cryon-hyperion-pd") {{
                    x = px;
                    y = py;
                    mirror = true;
                    rotate = true;
                    rotateSpeed = 12f;
                    reload = 4f;
                    recoil = 0.3f;
                    shootY = 4f;
                    shootCone = 60f;
                    inaccuracy = 3f;
                    shootSound = Sounds.shootLaser;

                    color = hyperionBack;

                    bullet = new PointBulletType() {{
                        damage = 80f;
                        maxRange = 200f;
                        lifetime = 20f;
                        collidesAir = true;
                        collidesGround = false;
                        speed = 0f;
                        trailColor = hyperionBack;
                        trailWidth = 1.5f;
                        trailLength = 6;
                        hitColor = hyperionFront;
                        lightColor = hyperionBack;
                        lightRadius = 20f;
                        lightOpacity = 0.5f;
                        hitEffect = Fx.hitLaserBlast;
                        despawnEffect = Fx.none;
                        shootEffect = Fx.none;
                        smokeEffect = Fx.none;
                    }};
                }});
            }
            float[][] vlsPos = {{-30f, 0}, {30f, 0}, {-30f, -40}, {30f, -40}};
            for(float[] p : vlsPos){
                weapons.add(new Weapon("cryon-hyperion-vls") {{
                    x = p[0];
                    y = p[1];
                    mirror = false;
                    rotate = true;
                    rotateSpeed = 3f;
                    reload = 240f;          // 4 秒一轮
                    recoil = 2f;
                    shootY = 12f;
                    inaccuracy = 8f;
                    shootCone = 40f;
                    shootSound = Sounds.shootMissileLong;

                    shoot = new ShootPattern() {{
                        shots = 12;         // 12 发齐射 × 4 组 = 48
                        shotDelay = 3f;
                        firstShotDelay = 0f;
                    }};

                    bullet = new BasicBulletType(9f, 260f) {{
                        lifetime = 90f;
                        collidesAir = true;
                        collidesGround = true;
                        homingPower = 0.08f;
                        homingRange = 320f;
                        width = 8f;
                        height = 18f;
                        backColor = hyperionBack;
                        frontColor = hyperionFront;
                        trailColor = hyperionBack;
                        trailWidth = 3f;
                        trailLength = 14;
                        hitColor = hyperionFront;
                        lightColor = hyperionBack;
                        lightRadius = 40f;
                        lightOpacity = 0.6f;

                        splashDamage = 120f;
                        splashDamageRadius = 60f;
                        hitEffect = despawnEffect = Fx.massiveExplosion;
                        shootEffect = Fx.shootSmokeTitan;
                    }};
                }});
            }
            float[][] railPos = {{0f, 50f}, {-40f, -70f}, {40f, -70f}};
            for(float[] p : railPos){
                weapons.add(new Weapon("cryon-hyperion-railgun") {{
                    x = p[0];
                    y = p[1];
                    mirror = false;         // 手动摆位,不做镜像
                    rotate = true;
                    rotateSpeed = 1.2f;
                    reload = 900f;          // 15 秒一发
                    recoil = 14f;
                    shake = 12f;
                    shootY = 40f;
                    cooldownTime = 300f;
                    shootSound = Sounds.shootCorvus;

                    bullet = new RailBulletType() {{
                        length = 1600f;              // 覆盖大半个屏幕
                        damage = 6000f;              // 主炮级伤害
                        pierceDamageFactor = 0.5f;
                        pointEffectSpace = 24f;
                        hitShake = 14f;
                        hitColor = hyperionBack;
                        collidesAir = true;
                        collidesGround = true;
                        pierceBuilding = true;

                        shootEffect   = CryonFx.railgunShoot(hyperionFront, hyperionBack);
                        hitEffect     = CryonFx.railgunHit(hyperionFront, hyperionBack);
                        pierceEffect  = CryonFx.railgunPierce(hyperionFront, hyperionBack);
                        despawnEffect = CryonFx.railgunDespawn(hyperionFront, hyperionBack);
                        pointEffect   = CryonFx.railgunTrail(hyperionFront, hyperionBack);
                    }};
                }});
            }
            


        }};
        // 注意：CryonItems.load() 必须在这段代码之前执行，否则 CryonItems.xxx 为 null

        fuelRod = new RBMKReactor.ReactorPart("fuel-rod", RBMKReactor.Kind.fuel){{
            requirements(Category.power, with(
                    CryonItems.neutronite, 10,
                    CryonItems.aluminum, 15,
                    Items.graphite, 10
            ));
        }};

        moderator = new RBMKReactor.ReactorPart("moderator-rod", RBMKReactor.Kind.moderator){{
            requirements(Category.power, with(
                    Items.graphite, 20,
                    CryonItems.aluminum, 10
            ));
        }};

        reflector = new RBMKReactor.ReactorPart("neutron-reflector", RBMKReactor.Kind.reflector){{
            requirements(Category.power, with(
                    CryonItems.nickel, 15,
                    Items.graphite, 10,
                    CryonItems.quartz, 10
            ));
        }};

        neutronAbsorber = new RBMKReactor.ReactorPart("neutron-absorber", RBMKReactor.Kind.absorber){{
            size = 1;
            requirements(Category.power, with(
                    CryonItems.cryoAlloy, 20,
                    CryonItems.aluminum, 10
            ));
        }};

        control = new RBMKReactor.ReactorPart("control-rod", RBMKReactor.Kind.control){{
            requirements(Category.power, with(
                    CryonItems.nickel, 15,
                    CryonItems.magnesium, 10,
                    Items.silicon, 10
            ));
        }};

        source = new RBMKReactor.ReactorPart("neutron-source", RBMKReactor.Kind.source){{
            requirements(Category.power, with(
                    CryonItems.neutronite, 15,
                    Items.silicon, 15,
                    CryonItems.nickel, 10
            ));
        }};

        stirling = new RBMKReactor.StirlingGenerator("stirling-generator"){{
            requirements(Category.power, with(
                    CryonItems.aluminum, 30,
                    CryonItems.nickel, 20,
                    Items.silicon, 15,
                    Items.graphite, 15
            ));
            powerProduction = 5f;
        }};

        reactorFeeder = new RBMKReactor.ReactorFeeder("reactor-feeder"){{
            requirements(Category.power, with(
                    CryonItems.aluminum, 25,
                    CryonItems.nickel, 15,
                    Items.silicon, 20
            ));
        }};

        new NuclearByproductCollector("nuclear-byproduct-collector");

        reactorController = new RBMKReactor.ReactorController("reactor-controller"){{
            requirements(Category.power, with(
                    Items.silicon, 40,
                    CryonItems.nanoMaterial, 15,
                    CryonItems.farstarAlloy, 10,
                    CryonItems.nickel, 20
            ));
        }};

        // 液体（必须在 Condenser / SteamTurbine 之前）
        RBMKFluid.loadLiquids();

        // 方块
        RBMKFluid.HeatPipe heatPipe = new RBMKFluid.HeatPipe("heat-pipe"){{
            requirements(Category.power, with(
                    CryonItems.aluminum, 2,
                    Items.graphite, 1
            ));
        }};

        RBMKFluid.HeatPipeRouter heatPipeRouter = new RBMKFluid.HeatPipeRouter("heat-pipe-router"){{
            requirements(Category.power, with(
                    CryonItems.aluminum, 4,
                    Items.graphite, 2,
                    CryonItems.nickel, 1
            ));
        }};

        new cryon.Type.PressureReliefValve("pressure-relief-valve"){{
            requirements(Category.power, with(
                    CryonItems.aluminum, 12,
                    Items.graphite, 6,
                    CryonItems.nickel, 4
            ));
        }};

        RBMKFluid.Condenser condenser = new RBMKFluid.Condenser("condenser"){{
            requirements(Category.power, with(
                    CryonItems.aluminum, 30,
                    CryonItems.dryIce, 20,
                    CryonItems.nickel, 15
            ));
        }};

        RBMKFluid.SteamTurbine steamTurbine = new RBMKFluid.SteamTurbine("steam-turbine"){{
            requirements(Category.power, with(
                    CryonItems.nickel, 40,
                    CryonItems.aluminum, 30,
                    CryonItems.farstarAlloy, 10,
                    Items.silicon, 25
            ));
        }};









        LoadTiming.measure("loadContent / EonUnit", cryon.Content.EonUnit::load);
        LoadTiming.measure("loadContent / OblivionUnit", OblivionUnit::load);
        LoadTiming.measure("loadContent / DestroyerUnit", DestroyerUnit::load);
        ScriptRegistry.register("virus-intrusion", "病毒入侵（锁定关卡）", VirusIntrusionScript::new);
        ScriptRegistry.register("example", "示例脚本", ExampleScript::new);
        ScriptRegistry.register(cryon.Script.CoreSupplyScript.id, "script.core-supply.name", cryon.Script.CoreSupplyScript::new);
        ScriptRegistry.register(cryon.Script.CoreCommandScript.id, "script.core-command.name", cryon.Script.CoreCommandScript::new);
        ScriptRegistry.register(cryon.Script.CSCBCSScript.id, "script.cscbcs.name", cryon.Script.CSCBCSScript::new);
        ScriptRegistry.register(cryon.Script.StibnitePatrolScript.id, "script.stibnite-patrol.name", cryon.Script.StibnitePatrolScript::new);
        ScriptRegistry.register(cryon.Script.OrbitalReinforcementStoryScript.id, "script.orbital-reinforcement-story.name", cryon.Script.OrbitalReinforcementStoryScript::new);
        ScriptRegistry.register(cryon.Script.EmergencyFleetScript.id, "script.emergency-fleet.name", cryon.Script.EmergencyFleetScript::new);
        ScriptRegistry.register(cryon.Script.AutoAcceleratorLaunchScript.id, "script.auto-accelerator-launch.name", cryon.Script.AutoAcceleratorLaunchScript::new);
        ScriptRegistry.register(cryon.Script.InitialOilIgnitionScript.id, "script.initial-oil-ignite.name", cryon.Script.InitialOilIgnitionScript::new);
        ScriptRegistry.register(cryon.Script.InitialUnitsScript.id, "script.initial-units.name", cryon.Script.InitialUnitsScript::new);
        ScriptRegistry.register(cryon.Script.CenterCameraLockScript.id, "script.center-camera-lock.name", cryon.Script.CenterCameraLockScript::new);
        cryon.Script.CenterCameraLockScript.install();
        ScriptRegistry.register("astro_observatory", "天文观测", AstroObservatoryScript::new);

        ScriptRegistry.register("orbital_strike", "轨道打击", OrbitalStrikeScript::new);
        ScriptRegistry.register("nuke_strike", "script.nuke-strike.name", NukeStrikeScript::new);
        ScriptRegistry.register("nuclear_cleansing", "script.nuclear-cleansing.name", NuclearCleansingScript::new);
        ScriptRegistry.register(DesolatePlainScript.id, "script.desolate-plain.name", DesolatePlainScript::new);
        cryon.Script.RadioDialogueScript.register();
        ScriptRegistry.register(cryon.Script.AegisSacredRemainsScript.id, "script.aegis-sacred-remains.name", cryon.Script.AegisSacredRemainsScript::new);
        NuclearCleansingScript.initNetworking();



        javaProcessor = new JavaProcessor("java-processor") {{
            requirements(Category.logic, BuildVisibility.sandboxOnly, with());
            health=99999999;
            canOverdrive = false;
            targetable = false;
            forceDark = true;
            privileged = true;
            size = 1;
        }};
        new OrbitalPowerNode("orbital-power-node");
        new OrbitalBarrierNode("orbital-barrier-node");
        new NanoRegenerationMatrix("nano-regeneration-matrix");
        new NanoReactor("nano-reactor");
        new cryon.Type.SodaQuartzCrystallizer("soda-quartz-crystallizer");
        cryon.Content.CrystalDefense.load();
        new NanoSuppressor("nano-suppressor");
        new EmpBomb("emp-bomb");
        DatabaseSections.load();
        new RealityAnchoringMatrix("reality-anchoring-matrix");
        new cryon.Type.CryonNuclearAssembler("nuclear-explosive-assembler");
        cryon.Content.ArcadiaEnvironment.load();
        cryon.Content.ArcadiaPlanets.load();
    }

    // ══════════════════════════════════════════════════════════════
    //  init
    // ══════════════════════════════════════════════════════════════
    @Override
    public void init() {
        LoadTiming.measure("init total", this::initTimed);
    }

    private void initTimed() {
        cryon.Content.NanoEnvironment.install();
        NanoLegUnits.install();
        cryon.Story.StoryProgress.install();
        MainMenuTheme.install();
        cryon.Features.MainMenuReleaseStatus.install();
        cryon.Features.StarMapTime.install();
        cryon.Features.ArcadiaStarMap.install();
        CampaignMusic.install();
        Events.on(ResetEvent.class, event -> BeaconBulletType.markers.clear());
        Events.on(WorldLoadEvent.class, event -> BeaconBulletType.markers.clear());
        OrbitalPhysics.install();
        PorphyraFlyingAI.install();
        PlanetTraits.install();
        UnderwaterEditor.install();
        MapAlliances.install();
        EditorUi.install();
        EditorSelectionTool.install();
        cryon.Features.PlanetProjectionRenderer.install();
        cryon.Features.SacredRiftRenderer.install();
        SpaceJump.install();
        cryon.Story.DesolateIntrusion.install();
        cryon.UI.RadioDialogue.install();
        DesolatePlainScript.install();
        cryon.Script.EmergencyFleetScript.install();
        cryon.Features.OrbitalReinforcementShield.install();
        cryon.Script.AutoAcceleratorLaunchScript.install();
        LoadTiming.measure("init / environment", CryonEnvironment::init);
        LoadTiming.measure("init / depths environment", cryon.Content.CryonDepthsEnvironment::init);
        LoadTiming.measure("init / aravis environment", AravisEnvironment::init);
        LoadTiming.measure("init / porphyra environment", PorphyraEnvironment::init);
        cryon.Content.ArcadiaEnvironment.install();
        PorphyraCampaign.install();
        cryon.Story.ShardedReceptorRaid.install();
        Events.on(ClientLoadEvent.class, event -> {
            PorphyraFont.install();
            NormaTeam.loadIcon();
            AllianceTeam.loadIcon();
            PioneerTeam.loadIcon();
            TeamEmblems.loadIcon(DisasterFactions.nano);
        });
        Events.on(ClientLoadEvent.class, event -> {
            for(Block projector : Vars.content.blocks()){
                if(projector instanceof TeamFlagProjector flags) flags.loadTeamSymbols();
            }
        });
        LoadTiming.measure("init / sectors", CryonSectors::load);
        Mods.LoadedMod exist = Vars.mods.locateMod("unitlanuch");
        if(exist == null){
            Mods.LoadedMod self = Vars.mods.locateMod("cryon");
            if(self == null){
                Log.err("找不到 mod 'cryon',无法定位库文件所在目录");
                return;
            }

            Fi jar = self.root.child("单位发射台library.jar");
            if(!jar.exists()){
                Log.err("找不到jar文件: @", jar.absolutePath());
                return;
            }

            try{
                Vars.mods.importMod(jar);
                Log.info("成功导入 unitlanuch 库,强制重启生效");

                Events.on(ClientLoadEvent.class, e -> {
                    BaseDialog dialog = new BaseDialog("@cryon.unitlanuch.restart.title");
                    dialog.cont.add(Core.bundle.get("cryon.unitlanuch.restart")).pad(10f).wrap().width(400f);
                    dialog.buttons.button("@ok", Icon.ok, () -> {
                        dialog.hide();
                        Core.app.exit();
                    }).size(180f, 54f);
                    dialog.show();
                });

                return;
            }catch(IOException e){
                Log.err("导入 unitlanuch 失败: @", e.getMessage());
                e.printStackTrace();
                return;
            }
        }
        Block launchBlock = Vars.content.block("unitlanuch-发射台");
        if (launchBlock != null) launchBlock.buildVisibility = BuildVisibility.hidden;

        Block receiveBlock = Vars.content.block("unitlanuch-接收台");
        if (receiveBlock != null) receiveBlock.buildVisibility = BuildVisibility.hidden;
        Effect giantArcExplosion = new Effect(45f, 500f, e -> {
            float maxRadius = 120f;
            int branches = 24;

            // 核心闪爆
            e.scaled(15f, flash -> {
                color(Color.white);
                stroke(6f * flash.fout());
                Lines.circle(flash.x, flash.y, 5f + flash.finpow() * 50f);

                color(Color.white);
                Fill.circle(flash.x, flash.y, 10f + flash.fin() * 40f);
                Drawf.light(flash.x, flash.y, 150f, Color.white, 0.9f * flash.fout());
            });

            // 主电弧放射
            rand.setSeed(e.id);
            for (int i = 0; i < branches; i++) {
                float angle = (i / (float)branches) * 360f + rand.range(20f);
                float length = (40f + rand.random(80f)) * e.finpow();
                if (length > maxRadius * e.finpow()) {
                    length = maxRadius * e.finpow();
                }

                color(Pal.surge);
                stroke((1.5f + rand.random(3f)) * e.fout() + 0.5f);

                float endX = e.x + Angles.trnsx(angle, length);
                float endY = e.y + Angles.trnsy(angle, length);
                Lines.line(e.x, e.y, endX, endY);

                for (int j = 0; j < 3; j++) {
                    float branchPos = rand.random(0.2f, 0.8f);
                    float branchX = e.x + Angles.trnsx(angle, branchPos * length);
                    float branchY = e.y + Angles.trnsy(angle, branchPos * length);

                    float direction = rand.random(0f, 1f) > 0.5f ? 1f : -1f;
                    float branchAngle = angle + rand.range(60f) * direction;
                    float branchLen = rand.random(15f, 40f) * e.fout();

                    color(Pal.surge);
                    stroke((0.5f + rand.random(1.5f)) * e.fout() + 0.3f);

                    float branchEndX = branchX + Angles.trnsx(branchAngle, branchLen);
                    float branchEndY = branchY + Angles.trnsy(branchAngle, branchLen);
                    Lines.line(branchX, branchY, branchEndX, branchEndY);
                }
            }

            color(Pal.surge);
            randLenVectors(e.id + 100, 30, e.finpow() * maxRadius * 1.2f, (x, y) -> {
                float size = 0.5f + rand.random(2f) * e.fout();
                Fill.circle(e.x + x, e.y + y, size);
                Drawf.light(e.x + x, e.y + y, size * 3f, Pal.surge, 0.3f * e.fout());
            });

            Drawf.light(e.x, e.y, maxRadius * 1.5f * e.fin(), Pal.surge, 0.5f * e.fout());
        });
        NuclearReactor reactor = (NuclearReactor) CryonContent.block("surge-reactor");
        reactor.explodeEffect = giantArcExplosion;
        ItemTurret railgun = (ItemTurret) CryonContent.block("railgun");
        if (railgun != null) {
            railgun.consumeLiquid(Liquids.nitrogen, 1.2f).boost();
            railgun.init();

            applyRailgunFx(railgun, Items.surgeAlloy, Pal.surgeAmmoBack, Pal.surgeAmmoFront);
            applyRailgunFx(railgun, CryonContent.item("farstar-alloy"), Color.valueOf("e0c8ff"), Color.valueOf("ffffff"));
        } else {
            Log.warn("[CryonCore] railgun block not found, boost not applied");
        }
        PowerTurret criticalPoint = (PowerTurret) CryonContent.block("critical");
        if(criticalPoint != null){
            Color pink = Color.valueOf("ff4fa3");
            Color white = Color.white;

            BasicBulletType mainBullet = new cryon.Type.CriticalBulletType(8f, 24000f){{
                sprite = "missile-large";
                width = 12f;
                height = 20f;
                lifetime = 40f;
                hitSize = 6f;

                pierce = false;
                pierceCap = 0;
                splashDamage = 2400f;
                splashDamageRadius = 48f;
                pierceBuilding = false;
                hitColor = backColor = trailColor = pink;
                frontColor = white;
                trailWidth = 7f;
                trailLength = 16;
                drawSize = 220f;
                lightRadius = 100f;
                lightOpacity = 0.7f;
                hitShake = 8f;
                hitEffect = despawnEffect = cryon.Fx.CriticalFx.impact;
                smokeEffect = Fx.shootSmokeTitan;

                shootEffect = cryon.Fx.CriticalFx.shoot;

                int count = 6;
                for(int j = 0; j < count; j++){
                    int s = j;
                    for(int i : Mathf.signs){
                        float fin = 0.05f + (j + 1) / (float)count;
                        float spd = speed;
                        float life = lifetime / Mathf.lerp(fin, 1f, 0.5f);
                        boolean show = j == 0 && i > 0;
                        BasicBulletType sub = new BasicBulletType(spd * fin, 600f){{
                            drag = 0.002f;
                            width = 12f;
                            height = 11f;
                            lifetime = life + 5f;
                            weaveRandom = false;
                            hitSize = 5f;
                            pierceCap = 0;
                            pierce = false;
                            showStats = show;
                            pierceBuilding = false;
                            hitColor = backColor = trailColor = pink;
                            frontColor = white;
                            trailWidth = 2.5f;
                            trailLength = 7;
                            weaveScale = (3f + s / 2f) / 1.2f;
                            weaveMag = i * (4f - fin * 2f);

                            splashDamage = 300f;
                            splashDamageRadius = 36f;
                            hitEffect = despawnEffect = cryon.Fx.CriticalFx.satelliteHit;
                        }};
                        sub.load();
                        spawnBullets.add(sub);
                    }
                }
            }};

            mainBullet.load();
            criticalPoint.shake = 9f;
            criticalPoint.shootType = mainBullet;
            criticalPoint.init();
        } else {
            Log.warn("[CryonCore] critical-point block not found, bullet not applied");
        }
        UnitType peak  = Vars.content.unit("cryon-peak");
        UnitType umbra = Vars.content.unit("cryon-umbra");
        UnitType murex = Vars.content.unit("cryon-murex");
        UnitType buffer   = Vars.content.unit("cryon-buffer");
        UnitType guardian = Vars.content.unit("cryon-guardian");
        Block wall     = Vars.content.block("cryon-composite-wall-large");
        UnitType bolide = Vars.content.unit("cryon-bolide");
        UnitType littorina = Vars.content.unit("cryon-littorina");
        UnitType natica = Vars.content.unit("cryon-natica");
        Item farstarAlloy = Vars.content.item("cryon-farstar-alloy");
        Item magnesium = CryonContent.item("magnesium");
        Item aluminum = CryonContent.item("aluminum");
        Planet cryonPlanet = Vars.content.planet("cryon-cryon");
        Planet aravisPlanet = Vars.content.planet("cryon-aravis");
        Planet kyanosStar = Vars.content.planet("cryon-kyanos");
        Planet porphyraPlanet = Vars.content.planet("cryon-porphyra");


        if(peak != null)     peak.abilities.add(new IgnoreDamageAbility(0.25f));
        if(buffer != null)   buffer.abilities.add(new IgnoreDamageAbility(0.1f));
        if(guardian != null) guardian.abilities.add(new IgnoreDamageAbility(0.2f));
        CryonContent.unit("blaze").abilities.add(new IgnoreDamageAbility(0.25f));

        CryonContent.unit("eternal").abilities.add(new IgnoreDamageAbility(0.2f));

        // generator
        if(cryonPlanet != null) {
            cryonPlanet.defaultEnv = Env.terrestrial;
            CryonPlanetGenerator generator = new CryonPlanetGenerator();

            generator.baseSeed = 12;
            cryonPlanet.updateLighting = false;
            cryonPlanet.generator = generator;
            CryonSurfaceMesh.install(cryonPlanet);
            if(!Vars.headless) CruxStationMesh.install(cryonPlanet);
            cryonPlanet.allowWaves = true;
            cryonPlanet.allowSectorInvasion = true;
            cryonPlanet.enemyCoreSpawnReplace = true;
            cryonPlanet.ruleSetter = r -> {
                r.lighting = true;  // 启用光照
                r.ambientLight = Color.valueOf("03030dd9");  // 暗环境光
                r.fire=false;
                CryonEnvironment.applyWeather(r);
                r.coreDestroyClear = true;
                r.placeRangeCheck=false;
                r.polygonCoreProtection=false;
                r.unitPayloadsExplode = true;





            };

        }
        if(aravisPlanet != null) {
            aravisPlanet.generator = new AravisPlanetGenerator();
            cryon.Features.PlanetSurfaceStyles.install(aravisPlanet, cryon.Features.SmoothPlanetSurfaceMesh.Profile.ARAVIS);
            aravisPlanet.campaignRuleDefaults.fog = false;
            aravisPlanet.campaignRules.fog = false;
            aravisPlanet.allowLaunchToNumbered = false;
            aravisPlanet.updateLighting = false;
            aravisPlanet.clearSectorOnLose = true;

            aravisPlanet.defaultEnv = Env.terrestrial | Env.oxygen;
            aravisPlanet.ruleSetter = r -> {
                r.lighting = true;
                r.ambientLight = Color.valueOf("f4bf0032");
                r.fire=true;
                r.coreDestroyClear = true;
                r.placeRangeCheck=false;
                r.polygonCoreProtection=false;
                r.unitPayloadsExplode = true;
                r.waveTeam=Team.malis;
                r.fog=false;
                r.solarMultiplier=1.0f;
                AravisEnvironment.applyWeather(r);
                AravisEnvironment.applyResourceRules(r);

            };

        }
        if(kyanosStar != null){
            kyanosStar.accessible = false;
            if(!Vars.headless) KyanosCoronaMesh.install(kyanosStar);
        }
        if(porphyraPlanet != null){
            porphyraPlanet.generator = new PorphyraPlanetGenerator();
            porphyraPlanet.defaultEnv = Env.terrestrial;
            porphyraPlanet.allowLaunchToNumbered = false;
            porphyraPlanet.clearSectorOnLose = true;
            porphyraPlanet.updateLighting = false;
            cryon.Features.PlanetSurfaceStyles.install(porphyraPlanet, cryon.Features.SmoothPlanetSurfaceMesh.Profile.PORPHYRA);
            if(!Vars.headless) PorphyraRingMesh.install(porphyraPlanet);
            porphyraPlanet.ruleSetter = r -> {
                r.lighting = true;
                r.ambientLight = Color.valueOf("352447a8");
                r.coreDestroyClear = true;
                r.placeRangeCheck = false;
                r.polygonCoreProtection = false;
                r.unitPayloadsExplode = true;
                PorphyraEnvironment.applyWeather(r);
                PorphyraCampaign.setFactions(r);
            };
        }
        cryon.Features.PlanetSurfaceStyles.install(Vars.content.planet("cryon-aurelia"),
                cryon.Features.SmoothPlanetSurfaceMesh.Profile.AURELIA);
        fluxBarrier.requirements(Category.effect, BuildVisibility.shown, new ItemStack[]{
                new ItemStack(Items.graphite, 80),
                new ItemStack(magnesium, 60),
                new ItemStack(aluminum, 100),
        });
        agitatorTower.requirements(Category.effect, BuildVisibility.shown, new ItemStack[]{
                new ItemStack(farstarAlloy, 60),
                new ItemStack(Items.phaseFabric, 40),
                new ItemStack(Items.silicon, 80),
        });
        nanoWallLarge.requirements(Category.defense, with(
                CryonContent.item("nano-material"), 48,
                Items.surgeAlloy, 24,
                CryonContent.item("nickel"), 32
        ));

        if (cryonPlanet == null) Log.warn("[CryonCore] Cryon is not enabled.");

        t3universalAssembler.placeablePlayer = false;
        t3universalAssembler.requirements(Category.units, BuildVisibility.hidden, new ItemStack[]{
                new ItemStack(farstarAlloy, 500),
                new ItemStack(Items.phaseFabric, 150),
                new ItemStack(Items.graphite, 80),
                new ItemStack(Items.silicon, 650),
        });
        if (cryonPlanet != null) t3universalAssembler.shownPlanets.add(cryonPlanet);

        if (cryonPlanet != null) {
            constructorSource.shownPlanets.add(cryonPlanet);
            constructorSink.shownPlanets.add(cryonPlanet);
            constructorDrill.shownPlanets.add(cryonPlanet);
        }
        abyss.requirements(Category.turret, with(
                farstarAlloy, 1000,
                Items.silicon, 800,
                Items.graphite, 600,
                Items.phaseFabric, 400
        ));
        if(cryonPlanet != null) themis.shownPlanets.add(cryonPlanet);

        constructorNode.requirements(Category.power, BuildVisibility.shown, new ItemStack[]{
                new ItemStack(Items.phaseFabric,  10),
                new ItemStack(farstarAlloy, 6),
        });
        if (cryonPlanet != null) constructorNode.shownPlanets.add(cryonPlanet);

        waveEmitter.requirements(Category.power, BuildVisibility.shown, new ItemStack[]{
                new ItemStack(Items.phaseFabric, 60),
                new ItemStack(farstarAlloy, 50),
                new ItemStack(Items.silicon, 40)
        });
        if (cryonPlanet != null) waveEmitter.shownPlanets.add(cryonPlanet);
        // Register before initCapacities so all new plan liquids are accepted.
        cryon.Content.CrawlerProduction.addPlans(t3universalAssembler, t4universalAssembler, t5universalAssembler);
        cryon.Content.MissileTruckUnits.configureProduction(t3universalAssembler, t4universalAssembler, t5universalAssembler);
        cryon.Content.OrbitalUnits.configureProduction();
        cryon.Content.ShadowMech.configureProduction();
        // 添加生产计划
        if (peak != null) {
            t3universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = peak;
                time = 2000f;
                requirements = Seq.with(
                        new PayloadStack(buffer, 2),
                        new PayloadStack(wall, 4)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("hydrogen"), (15f/60f))
                };
            }});
        }

        if (umbra != null) {
            t3universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = umbra;
                time = 2000f;
                requirements = Seq.with(
                        new PayloadStack(CryonContent.unit("comet"), 2),
                        new PayloadStack(wall, 5)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("hydrogen"), (15f/60f))
                };
            }});
        }

        if (murex != null) {
            t3universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = murex;
                time = 2000f;
                requirements = Seq.with(
                        new PayloadStack(littorina, 2),
                        new PayloadStack(wall, 4)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("hydrogen"), (15f/60f))
                };
            }});
        }
        if (exotic != null) {
            t3universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = exotic;
                time = 2000f;
                requirements = Seq.with(
                        new PayloadStack(CryonContent.unit("nadir"), 2),
                        new PayloadStack(wall, 4)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("hydrogen"), (15f/60f))
                };
            }});
        }
        t3universalAssembler.initCapacities();

        t4universalAssembler.placeablePlayer = false;
        t4universalAssembler.requirements(Category.units, BuildVisibility.hidden, new ItemStack[]{
                new ItemStack(farstarAlloy, 1500),
                new ItemStack(Items.phaseFabric, 300),
                new ItemStack(Items.graphite, 150),
                new ItemStack(Items.silicon, 1200),
        });
        if (cryonPlanet != null) t4universalAssembler.shownPlanets.add(cryonPlanet);

        // T4
        UnitType sagitta = Vars.content.unit("cryon-sagitta");
        UnitType blaze = Vars.content.unit("cryon-blaze");
        UnitType charonia = Vars.content.unit("cryon-charonia");
        Block chargedWall = Vars.content.block("cryon-charged-surge-wall-large");
        UnitType umbra_prev = umbra;
        UnitType peak_prev = peak;

        if (sagitta != null && bolide != null) {
            t4universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = sagitta;
                time = 4000f;
                requirements = Seq.with(
                        new PayloadStack(bolide, 2),
                        new PayloadStack(chargedWall, 5)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("nitrogen"), (20f/60f))
                };
            }});
        }

        if (blaze != null && guardian != null) {
            t4universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = blaze;
                time = 4000f;
                requirements = Seq.with(
                        new PayloadStack(guardian, 2),
                        new PayloadStack(chargedWall, 5)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("nitrogen"), (20f/60f))
                };
            }});
        }

        if (charonia != null) {
            t4universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = charonia;
                time = 4000f;
                requirements = Seq.with(
                        new PayloadStack(natica, 2),
                        new PayloadStack(chargedWall, 5)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("nitrogen"), (20f/60f))
                };
            }});
        }
        if (libration != null) {
            t4universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = libration;
                time = 4000f;
                requirements = Seq.with(
                        new PayloadStack(CryonContent.unit("apex"), 2),
                        new PayloadStack(chargedWall, 5)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Vars.content.liquid("nitrogen"), (20f/60f))
                };
            }});
        }

        t4universalAssembler.initCapacities();
        t5universalAssembler.placeablePlayer = false;
        t5universalAssembler.requirements(Category.units, BuildVisibility.hidden, new ItemStack[]{
                new ItemStack(CryonContent.item("cryo-alloy"), 3000),
                new ItemStack(Items.phaseFabric, 600),
                new ItemStack(CryonContent.item("nano-material"), 400),
                new ItemStack(Items.graphite, 2000),
        });
        if (cryonPlanet != null) t5universalAssembler.shownPlanets.add(cryonPlanet);

        // T5 单位
        UnitType eternal = Vars.content.unit("cryon-eternal");
        UnitType syrinx  = Vars.content.unit("cryon-syrinx");
        UnitType hydra   = Vars.content.unit("cryon-hydra");
        Block cryoAlloyWallLarge = CryonContent.block("cryo-alloy-wall-large");

        if (eternal != null && peak != null && cryoAlloyWallLarge != null) {
            t5universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = eternal;
                time = 6000f;
                requirements = Seq.with(
                        new PayloadStack(peak, 6),
                        new PayloadStack(cryoAlloyWallLarge, 8)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Liquids.cryofluid, (30f / 60f))
                };
            }});
        }

        if (hydra != null && umbra != null && cryoAlloyWallLarge != null) {
            t5universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = hydra;
                time = 6000f;
                requirements = Seq.with(
                        new PayloadStack(umbra, 6),
                        new PayloadStack(cryoAlloyWallLarge, 8)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Liquids.cryofluid, (30f / 60f))
                };
            }});
        }

        if (syrinx != null && murex != null && cryoAlloyWallLarge != null) {
            t5universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = syrinx;
                time = 6000f;
                requirements = Seq.with(
                        new PayloadStack(murex, 6),
                        new PayloadStack(cryoAlloyWallLarge, 8)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Liquids.cryofluid, (30f / 60f))
                };
            }});
        }
        if (lagrange != null && exotic != null && cryoAlloyWallLarge != null) {
            t5universalAssembler.plans.add(new UniversalUnitAssembler.AssemblerUnitPlan() {{
                unit = lagrange;
                time = 6000f;
                requirements = Seq.with(
                        new PayloadStack(exotic, 6),
                        new PayloadStack(cryoAlloyWallLarge, 8)
                );
                liquidReq = new LiquidStack[]{
                        new LiquidStack(Liquids.cryofluid, (30f / 60f))
                };
            }});
        }

        t5universalAssembler.initCapacities();
        //abilities
        UnitType comet = Vars.content.units().find(u -> u.name.equals("cryon-comet"));
        if (comet != null) {
            comet.abilities.add(new FluxBarrierAbility(30f, 100f, 20f));
        }

        if (bolide != null) {
            bolide.abilities.add(new FluxBarrierAbility(50f, 300f, 50f));
        }
        if (CryonContent.unit("sagitta") != null) {

            CryonContent.unit("sagitta").abilities.add(new SafeFluxBarrierAbility(50f, 200f, 20f,4,45f,600));
        }

        if (natica != null) {
            natica.abilities.add(new ElectronicJammerAbility(120f, 60f, 0.65f));
        }
        if (murex != null) {
            murex.abilities.add(new ElectronicJammerAbility(120f, 60f, 0.65f));
        }
        if (umbra != null) {
            umbra.abilities.add(new SafeFluxBarrierAbility(50f, 100f, 20f,4,45f,600));

        }
        if (CryonContent.unit("vain") != null) {
            ReflectShieldAbility weakShield = new ReflectShieldAbility();
            weakShield.reflectRadius = 80f;
            weakShield.reflectMaxDamage = 800f;
            weakShield.shieldCooldown = 420f;
            weakShield.reflectAngleMin = 100f;
            weakShield.reflectAngleMax = 260f;

            CryonContent.unit("vain").abilities.add(weakShield);
        }

        cryon.Content.SubmarineContent.configureProduction();
        DeepSeaRules.configure();
        CryonCampaignLayers.configure();
        CryonCampaignLayers.install();
        PlanetTraits.configure();
        UnitDisplayOrder.arrangeProduction();
        DatabaseSections.configure();

        // TechTree
        Events.on(ClientLoadEvent.class, e -> {
            LoadTiming.measure("ClientLoad / tech tree cleanup", () -> ModPlanetTechTree.globalCleanup("cryon"));

            CryonTechTree.load();
            AravisTechTree.load();
            PorphyraTechTree.load();
            cryon.TechTree.ArcadiaTechTree.load();
            CryonCampaignLayers.shareResearch();
            DatabaseSections.configure();
            // Control's ClientLoad listener ran before these trees existed.
            // Reuse the native zero-cost unlock check for existing campaign progress.
            Vars.control.checkAutoUnlocks();

             TechNode root = TechTree.roots.find(
                    n -> n.content != null && n.content.name.equals("cryon-core-pioneer"));
            if (root == null) {
                Log.warn("[CryonCore] Cryon-core-pioneer not found");
                return;
            }
            reorderChildren(root, new String[]{
                    "cryon-vacuum-conduit",
                    "cryon-cryo-conduit",
                    "cryon-shattering-drill",
                    "cryon-spiral",
                    "core-outpost",
                    "cryon-unit-projector",
                    "cryon-cryon-sector-1",
                    "cryon-magnesium"
            });
        });

        HeatBoostTurret.inject("cryon-spiral", 4f, 1.0f);
        HeatBoostTurret.inject("cryon-torrent", 4f, 1.0f);

        MeltingDrillInjector.inject("cryon-melting-drill",5f,0.05f, 60f, 150f);
        DeuteriumReactorInjector.inject("cryon-deuterium-reactor", "cryon-tritium", 0.125f);
        // 添加渲染钩子 - 绘制链接
        Events.run(Trigger.draw, () -> {
            KismetBulletType.drawLinks();

        });

        // 添加更新钩子 - 清理无效链接
        Events.run(Trigger.update, () -> {
            KismetBulletType.cleanup();
        });
        Events.run(Trigger.draw, () -> {
            BeaconBulletType.drawMarkers();
        });


        cryon.Features.ProjectileTags.install();
        //SectorIdDebug.install();
        if(cryonPlanet != null){
            Log.info("[CryonDebug] hasGrid=@ sectorCount=@", cryonPlanet.hasGrid(), cryonPlanet.sectors.size);
        }
        //mindustry.ui.dialogs.PlanetDialog.debugSelect = true;
        //mindustry.ui.dialogs.PlanetDialog.debugShowNumbers = true;

        // ===== 安全检查:uiIcon 为 null 的内容会让 DatabaseDialog 崩 =====
        arc.graphics.g2d.TextureRegion fallback = arc.Core.atlas.find("error");
        int fixedIcons = 0;
        for(Seq<Content> seq : Vars.content.getContentMap()){
            for(Content content : seq){
                if(content instanceof UnlockableContent u
                        && u.uiIcon == null
                        && !u.isHidden()
                        && !u.hideDatabase){
                    u.uiIcon = fallback;
                    fixedIcons++;
                    Log.warn("[cryon] safety: replaced null uiIcon for '@' (type=@)",
                            u.name, u.getClass().getSimpleName());
                }
            }
        }
        Log.info("[cryon] safety: replaced @ null uiIcons", fixedIcons);
    }


    // ══════════════════════════════════════════════════════════════
    //  reorderChildren
    // ══════════════════════════════════════════════════════════════
    private void reorderChildren(TechNode parent, String[] orderedNames) {
        Seq<TechNode> original = new Seq<>(parent.children);
        parent.children.clear();

        for (String name : orderedNames) {
            for (TechNode child : original) {
                if (child.content != null && child.content.name.equals(name)) {
                    parent.children.add(child);
                    break;
                }
            }
        }

        // 把未在 orderedNames 中出现的节点追加到末尾
        for (TechNode child : original) {
            if (!parent.children.contains(child)) {
                parent.children.add(child);
            }
        }
    }
    private void debugTechNode(String contentName){
        UnlockableContent c0 = Vars.content.getByName(mindustry.ctype.ContentType.unit, contentName);
        if(c0 == null) c0 = Vars.content.getByName(mindustry.ctype.ContentType.block, contentName);

        if(c0 == null){
            return;
        }

        final UnlockableContent c = c0;
        TechNode node = TechTree.all.find(n -> n.content == c);
        if(node == null){
            return;
        }

        Log.info("[TechDebug] '@' -> node found. parent=@, planet=@, children=@",
                contentName,
                node.parent == null ? "null" : node.parent.content.name,
                node.planet == null ? "null" : node.planet.name,
                node.children.size);

        TechNode cur = node;
        Seq<String> chain = new Seq<>();
        chain.add(cur.content.name);
        int guard = 0;
        while(cur.parent != null && guard++ < 20){
            cur = cur.parent;
            chain.add(cur.content.name);
        }
        boolean isRoot = TechTree.roots.contains(cur);
        Log.info("[TechDebug] '@' -> chain to top: @ | reaches a registered root: @",
                contentName, chain.toString(" <- "), isRoot);
    }
    private void applyRailgunFx(ItemTurret turret, Item ammoItem, Color back, Color front){
        if(ammoItem == null){
            Log.warn("[CryonCore] railgun ammo item not found, skip fx");
            return;
        }
        BulletType bulletBase = turret.ammoTypes.get(ammoItem);
        if(bulletBase == null){
            Log.warn("[CryonCore] railgun has no bullet type for @", ammoItem.name);
            return;
        }
        if(!(bulletBase instanceof RailBulletType)){
            Log.warn("[CryonCore] railgun ammo @ is not RailBulletType, skip fx", ammoItem.name);
            return;
        }
        RailBulletType bullet = (RailBulletType) bulletBase;

        bullet.shootEffect = CryonFx.railgunShoot(front, back);
        bullet.hitEffect = CryonFx.railgunHit(front, back);
        bullet.pierceEffect = CryonFx.railgunPierce(front, back);
        bullet.despawnEffect = CryonFx.railgunDespawn(front, back);
        bullet.pointEffect = CryonFx.railgunTrail(front, back);
        bullet.hitColor = back;
    }

}
