package com.mechanica.registry;

import com.mechanica.electrical.minecraft.ReactorBlock;
import com.mechanica.structures.minecraft.AirCompressorBlock;
import com.mechanica.structures.minecraft.NavigatorBlock;
import com.mechanica.structures.minecraft.GyroscopeBlock;
import com.mechanica.structures.minecraft.ThrusterBlock;
import com.mechanica.structures.minecraft.FuelTankBlock;
import com.mechanica.automation.minecraft.ClutchBlock;
import com.mechanica.automation.minecraft.ControllerBlock;
import com.mechanica.automation.minecraft.LogicModuleBlock;
import com.mechanica.automation.minecraft.MachineControllerBlock;
import com.mechanica.automation.minecraft.MonitorBlock;
import com.mechanica.automation.minecraft.SensorBlock;
import com.mechanica.automation.minecraft.SpeedControllerBlock;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.electrical.minecraft.CircuitBreakerBlock;
import com.mechanica.electrical.minecraft.ElectricCableBlock;
import com.mechanica.electrical.minecraft.ElectricLampBlock;
import com.mechanica.electrical.minecraft.ElectricMotorBlock;
import com.mechanica.electrical.minecraft.FuseBoxBlock;
import com.mechanica.electrical.minecraft.GeneratorBlock;
import com.mechanica.electrical.minecraft.TransformerBlock;
import com.mechanica.electrical.motor.MotorDesign;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.fluid.minecraft.FluidPipeBlock;
import com.mechanica.fluid.minecraft.FluidPumpBlock;
import com.mechanica.fluid.minecraft.FluidValveBlock;
import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.minecraft.BoilerBlock;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.CastingTableBlock;
import com.mechanica.industrial.minecraft.CogwheelBlock;
import com.mechanica.industrial.minecraft.CondenserBlock;
import com.mechanica.industrial.minecraft.DriveJointBlock;
import com.mechanica.industrial.minecraft.EngineCoreBlock;
import com.mechanica.industrial.minecraft.FoundryBlock;
import com.mechanica.industrial.minecraft.FuelEngineBlock;
import com.mechanica.industrial.minecraft.HandCrankBlock;
import com.mechanica.industrial.minecraft.HeatTreaterBlock;
import com.mechanica.industrial.minecraft.MachineToolBlock;
import com.mechanica.industrial.minecraft.ModuleBlock;
import com.mechanica.industrial.minecraft.ProcessingBlock;
import com.mechanica.industrial.minecraft.ProcessorCoreBlock;
import com.mechanica.industrial.minecraft.PulleyBlock;
import com.mechanica.industrial.minecraft.ReverserBlock;
import com.mechanica.industrial.minecraft.RotorModuleBlock;
import com.mechanica.industrial.minecraft.ShaftBlock;
import com.mechanica.industrial.minecraft.SteamPipeBlock;
import com.mechanica.industrial.minecraft.SteamTurbineBlock;
import com.mechanica.industrial.minecraft.SternTubeBlock;
import com.mechanica.industrial.minecraft.WaterWheelBlock;
import com.mechanica.industrial.modular.ModuleKind;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.industrial.water.WheelSize;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.storage.bulk.StorageKind;
import com.mechanica.storage.minecraft.DispatcherBlock;
import com.mechanica.storage.minecraft.LoaderBlock;
import com.mechanica.storage.minecraft.ProductionDeskBlock;
import com.mechanica.storage.minecraft.StorageBlock;
import com.mechanica.storage.minecraft.SupplyPostBlock;
import com.mechanica.storage.minecraft.TransportBlock;
import com.mechanica.storage.minecraft.WarehouseBlock;
import com.mechanica.storage.transport.TransportKind;
import com.mechanica.structures.minecraft.AirfoilBlock;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.structures.minecraft.BallastTankBlock;
import com.mechanica.structures.minecraft.BodyPanelBlock;
import com.mechanica.structures.minecraft.CockpitBlock;
import com.mechanica.structures.minecraft.ControlSurfaceBlock;
import com.mechanica.structures.minecraft.EnginePlan;
import com.mechanica.structures.minecraft.EnvelopeBlock;
import com.mechanica.structures.minecraft.HatchBlock;
import com.mechanica.structures.minecraft.HeadlightBlock;
import com.mechanica.structures.minecraft.HornBlock;
import com.mechanica.structures.minecraft.ModularChassisBlock;
import com.mechanica.structures.minecraft.PhysicsCoreBlock;
import com.mechanica.structures.minecraft.PropellerBlock;
import com.mechanica.structures.minecraft.RotorHubBlock;
import com.mechanica.industrial.minecraft.CombustionEngineBlock;
import com.mechanica.industrial.minecraft.EnginePartBlock;
import com.mechanica.industrial.combustion.EnginePart;
import com.mechanica.structures.minecraft.RadiatorBlock;
import com.mechanica.structures.minecraft.RudderBlock;
import com.mechanica.structures.minecraft.ScrewBlock;
import com.mechanica.structures.minecraft.ScrewPistonBlock;
import com.mechanica.structures.minecraft.SeatBlock;
import com.mechanica.structures.minecraft.SealedRodBlock;
import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.industrial.minecraft.DifferentialBlock;
import com.mechanica.industrial.minecraft.GearCaseBlock;
import com.mechanica.mechanical.grid.Differential;
import com.mechanica.structures.minecraft.SteeringBoxBlock;
import com.mechanica.structures.minecraft.SteeringRodBlock;
import com.mechanica.structures.minecraft.SteeringShaftBlock;
import com.mechanica.structures.minecraft.SuspensionBlock;
import com.mechanica.structures.minecraft.SwivelBearingBlock;
import com.mechanica.structures.minecraft.BucketBlock;
import com.mechanica.structures.minecraft.HydraulicBlock;
import com.mechanica.structures.minecraft.HydraulicHoseBlock;
import com.mechanica.structures.minecraft.ExhaustStackBlock;
import com.mechanica.structures.minecraft.TailLightBlock;
import com.mechanica.structures.minecraft.TrimBlock;
import com.mechanica.structures.minecraft.TrunkBlock;
import com.mechanica.structures.minecraft.WorkshopBlock;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.structures.minecraft.VehicleEngineBlock;
import com.mechanica.structures.minecraft.VehicleFrameBlock;
import com.mechanica.structures.minecraft.JointBlock;
import com.mechanica.structures.minecraft.TrackBlock;
import com.mechanica.structures.vehicle.JointKind;
import com.mechanica.structures.minecraft.TrackFrameBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.vehicle.TrackRole;
import com.mechanica.structures.vehicle.ChassisGrade;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.thermal.minecraft.ElectricHeaterBlock;
import com.mechanica.thermal.minecraft.HeatConductorBlock;
import com.mechanica.world.delivery.ContractBoardBlock;
import com.mechanica.world.delivery.FreightCrateBlock;
import com.mechanica.world.delivery.LodeBlock;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de blocos. Nenhum e um cubo fechado, entao nenhum esconde o vizinho. */
public final class ModBlocks {
    private ModBlocks() {}

    private static final int FIRE_LIGHT = 13;
    private static final int HEATER_LIGHT = 7;

    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(MechanicaConstants.MOD_ID);

    public static final DeferredBlock<ShaftBlock> SHAFT = REGISTER.registerBlock("shaft", ShaftBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn());
    // forceSolidOn: sem isto, agua corrente arrancaria blocos finos, e roda de agua fica no meio dela
    public static final DeferredBlock<HandCrankBlock> HAND_CRANK = REGISTER.registerBlock("hand_crank", HandCrankBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().forceSolidOn());
    public static final DeferredBlock<WaterWheelBlock> WATER_WHEEL = REGISTER.registerBlock("water_wheel", p -> new WaterWheelBlock(WheelSize.SMALL, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().forceSolidOn());
    public static final DeferredBlock<WaterWheelBlock> LARGE_WATER_WHEEL = REGISTER.registerBlock("large_water_wheel", p -> new WaterWheelBlock(WheelSize.LARGE, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F, 3.0F).sound(SoundType.WOOD).noOcclusion().forceSolidOn());
    public static final DeferredBlock<CogwheelBlock> COGWHEEL = REGISTER.registerBlock("cogwheel", p -> new CogwheelBlock(Cog.Size.SMALL, p), transmission());
    public static final DeferredBlock<CogwheelBlock> LARGE_COGWHEEL = REGISTER.registerBlock("large_cogwheel", p -> new CogwheelBlock(Cog.Size.LARGE, p),
            transmission());
    public static final DeferredBlock<PulleyBlock> PULLEY = REGISTER.registerBlock("pulley", PulleyBlock::new, transmission());
    public static final DeferredBlock<DriveJointBlock> DRIVE_JOINT = REGISTER.registerBlock("drive_joint", DriveJointBlock::new, transmission());
    public static final DeferredBlock<CardanBlock> CARDAN = REGISTER.registerBlock("cardan", CardanBlock::new, transmission());
    public static final DeferredBlock<ReverserBlock> REVERSER = REGISTER.registerBlock("reverser", ReverserBlock::new, transmission());
    /** Caixas de relacao fixa e acoplamento. */
    public static final Map<GearCaseBlock.Kind, DeferredBlock<GearCaseBlock>> GEAR_CASES = new EnumMap<>(GearCaseBlock.Kind.class);
    /** Diferenciais, distribuidor e caixa de transferencia. */
    public static final Map<Differential, DeferredBlock<DifferentialBlock>> DIFFERENTIALS = new EnumMap<>(Differential.class);
    /** As caixas de marchas de veiculo, menos a pesada, que veio antes. */
    public static final Map<GearboxKind, DeferredBlock<SpeedControllerBlock>> GEARBOXES = new EnumMap<>(GearboxKind.class);

    static {
        for (GearCaseBlock.Kind kind : GearCaseBlock.Kind.values()) {
            GEAR_CASES.put(kind, REGISTER.registerBlock(kind.id(), p -> new GearCaseBlock(kind, p), transmission()));
        }
        for (Differential kind : Differential.values()) {
            DIFFERENTIALS.put(kind, REGISTER.registerBlock(kind.id(), p -> new DifferentialBlock(kind, p), transmission()));
        }
        for (GearboxKind kind : GearboxKind.values()) {
            if (!kind.stepless()) {
                GEARBOXES.put(kind, REGISTER.registerBlock(kind.id(), p -> new SpeedControllerBlock(kind, p),
                        BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
            }
        }
    }

    public static final DeferredBlock<FluidPipeBlock> FLUID_PIPE = REGISTER.registerBlock("fluid_pipe", FluidPipeBlock::new, transmission());
    public static final DeferredBlock<FluidValveBlock> FLUID_VALVE = REGISTER.registerBlock("fluid_valve", FluidValveBlock::new, transmission());
    public static final DeferredBlock<FluidPumpBlock> FLUID_PUMP = REGISTER.registerBlock("fluid_pump", FluidPumpBlock::new, transmission());
    /** Carregador mecanico da exoarmadura: plataforma que carrega o volante das costas pelo eixo. */
    public static final DeferredBlock<com.mechanica.exoarmor.crafting.ExoChargerBlock> EXO_CHARGER = REGISTER.registerBlock("exo_charger",
            com.mechanica.exoarmor.crafting.ExoChargerBlock::new, transmission());
    public static final DeferredBlock<com.mechanica.exoarmor.crafting.ExoStationBlock> EXO_STATION = REGISTER.registerBlock("exo_station",
            com.mechanica.exoarmor.crafting.ExoStationBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.backpack.station.BackpackStationBlock> BACKPACK_STATION = REGISTER.registerBlock("backpack_station",
            com.mechanica.backpack.station.BackpackStationBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    /** Luz invisivel da lanterna da mochila (sem item; some sozinha). */
    public static final DeferredBlock<com.mechanica.backpack.minecraft.BackpackLightBlock> BACKPACK_LIGHT = REGISTER.registerBlock("backpack_light",
            com.mechanica.backpack.minecraft.BackpackLightBlock::new, BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().instabreak().noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(s -> s.getValue(com.mechanica.backpack.minecraft.BackpackLightBlock.LEVEL)));
    public static final DeferredBlock<com.mechanica.backpack.minecraft.BackpackChargerBlock> BACKPACK_CHARGER = REGISTER.registerBlock("backpack_charger",
            com.mechanica.backpack.minecraft.BackpackChargerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<SteamPipeBlock> STEAM_PIPE = REGISTER.registerBlock("steam_pipe", SteamPipeBlock::new, transmission());
    public static final DeferredBlock<BoilerBlock> BOILER = REGISTER.registerBlock("boiler", BoilerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(BoilerBlock.LIT) ? FIRE_LIGHT : 0));
    public static final DeferredBlock<SteamTurbineBlock> STEAM_TURBINE = REGISTER.registerBlock("steam_turbine", SteamTurbineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<CondenserBlock> CONDENSER = REGISTER.registerBlock("condenser", CondenserBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<ElectricCableBlock> ELECTRIC_CABLE = REGISTER.registerBlock("electric_cable", ElectricCableBlock::new,
            transmission());
    public static final DeferredBlock<GeneratorBlock> GENERATOR = REGISTER.registerBlock("generator", GeneratorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn().requiresCorrectToolForDrops());
    public static final DeferredBlock<ElectricMotorBlock> ELECTRIC_MOTOR = REGISTER.registerBlock("electric_motor", ElectricMotorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<AssembledMotorBlock> MOTOR_HOUSING = REGISTER.registerBlock("motor_housing", p -> new AssembledMotorBlock(MotorDesign.Casing.COMPACT, 1, 90.0, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn().requiresCorrectToolForDrops());
    public static final DeferredBlock<AssembledMotorBlock> INDUSTRIAL_MOTOR_HOUSING = REGISTER.registerBlock("industrial_motor_housing", p -> new AssembledMotorBlock(MotorDesign.Casing.INDUSTRIAL, 2, 360.0, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn().requiresCorrectToolForDrops());
    public static final DeferredBlock<TransformerBlock> TRANSFORMER = REGISTER.registerBlock("transformer", TransformerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<CircuitBreakerBlock> CIRCUIT_BREAKER = REGISTER.registerBlock("circuit_breaker", CircuitBreakerBlock::new,
            transmission());
    public static final DeferredBlock<FuseBoxBlock> FUSE_BOX = REGISTER.registerBlock("fuse_box", FuseBoxBlock::new,
            transmission());
    // ---------- energia do vento e do sol, cabos ----------
    public static final DeferredBlock<ElectricCableBlock> THIN_CABLE = REGISTER.registerBlock("thin_cable",
            p -> new ElectricCableBlock(com.mechanica.electrical.grid.CableGrade.THIN, p), transmission());
    public static final DeferredBlock<ElectricCableBlock> ARMORED_CABLE = REGISTER.registerBlock("armored_cable",
            p -> new ElectricCableBlock(com.mechanica.electrical.grid.CableGrade.ARMORED, p), transmission().strength(4.0F, 1200.0F));
    public static final DeferredBlock<ElectricCableBlock> HIGH_VOLTAGE_CABLE = REGISTER.registerBlock("high_voltage_cable",
            p -> new ElectricCableBlock(com.mechanica.electrical.grid.CableGrade.HIGH_VOLTAGE, p), transmission());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.SignalCableBlock> SIGNAL_CABLE = REGISTER.registerBlock("signal_cable",
            com.mechanica.electrical.minecraft.SignalCableBlock::new, transmission().strength(0.5F, 1.0F));
    public static final DeferredBlock<com.mechanica.electrical.minecraft.EnergyMeterBlock> ENERGY_METER = REGISTER.registerBlock("energy_meter",
            com.mechanica.electrical.minecraft.EnergyMeterBlock::new, transmission());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.UtilityPoleBlock> WOODEN_POLE = REGISTER.registerBlock("wooden_pole",
            p -> new com.mechanica.electrical.minecraft.UtilityPoleBlock(24, p), BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.UtilityPoleBlock> STEEL_POLE = REGISTER.registerBlock("steel_pole",
            p -> new com.mechanica.electrical.minecraft.UtilityPoleBlock(48, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.SolarPanelBlock> SOLAR_PANEL = REGISTER.registerBlock("solar_panel",
            p -> new com.mechanica.electrical.minecraft.SolarPanelBlock(false, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.SolarPanelBlock> SOLAR_TRACKER = REGISTER.registerBlock("solar_tracker",
            p -> new com.mechanica.electrical.minecraft.SolarPanelBlock(true, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.WindTurbineBlock> WIND_TURBINE = REGISTER.registerBlock("wind_turbine",
            com.mechanica.electrical.minecraft.WindTurbineBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.WindTowerBlock> WIND_TOWER = REGISTER.registerBlock("wind_tower",
            com.mechanica.electrical.minecraft.WindTowerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.electrical.minecraft.BatteryBankBlock> BATTERY_BANK = REGISTER.registerBlock("battery_bank",
            com.mechanica.electrical.minecraft.BatteryBankBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<com.mechanica.renewable.minecraft.AnemometerBlock> ANEMOMETER = REGISTER.registerBlock("anemometer",
            com.mechanica.renewable.minecraft.AnemometerBlock::new, transmission());
    public static final DeferredBlock<com.mechanica.industrial.minecraft.WindmillBlock> WINDMILL = REGISTER.registerBlock("windmill",
            com.mechanica.industrial.minecraft.WindmillBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F, 3.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredBlock<ElectricLampBlock> ELECTRIC_LAMP = REGISTER.registerBlock("electric_lamp", ElectricLampBlock::new,
            transmission()
                    .lightLevel(s -> s.getValue(ElectricLampBlock.LEVEL)));
    public static final DeferredBlock<ElectricHeaterBlock> ELECTRIC_HEATER = REGISTER.registerBlock("electric_heater", ElectricHeaterBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(ElectricHeaterBlock.LIT) ? HEATER_LIGHT : 0));
    public static final DeferredBlock<HeatConductorBlock> HEAT_CONDUCTOR = REGISTER.registerBlock("heat_conductor", HeatConductorBlock::new,
            transmission());
    public static final DeferredBlock<SwivelBearingBlock> SWIVEL_BEARING = REGISTER.registerBlock("swivel_bearing", SwivelBearingBlock::new, transmission());
    public static final DeferredBlock<ScrewPistonBlock> SCREW_PISTON = REGISTER.registerBlock("screw_piston", ScrewPistonBlock::new, transmission());
    public static final DeferredBlock<PhysicsCoreBlock> PHYSICS_CORE = REGISTER.registerBlock("physics_core", PhysicsCoreBlock::new,
            vehicle());
    public static final DeferredBlock<CockpitBlock> COCKPIT = REGISTER.registerBlock("cockpit", CockpitBlock::new,
            vehicle());
    public static final DeferredBlock<SeatBlock> VEHICLE_SEAT = REGISTER.registerBlock("vehicle_seat", SeatBlock::new,
            vehicle());
    public static final DeferredBlock<VehicleFrameBlock> VEHICLE_FRAME = REGISTER.registerBlock("vehicle_frame", p -> new VehicleFrameBlock(ChassisGrade.LIGHT, p),
            vehicle());
    public static final DeferredBlock<VehicleFrameBlock> MEDIUM_CHASSIS = REGISTER.registerBlock("medium_chassis", p -> new VehicleFrameBlock(ChassisGrade.MEDIUM, p),
            vehicle());
    public static final DeferredBlock<VehicleFrameBlock> HEAVY_CHASSIS = REGISTER.registerBlock("heavy_chassis", p -> new VehicleFrameBlock(ChassisGrade.HEAVY, p),
            vehicle());
    public static final DeferredBlock<VehicleFrameBlock> REINFORCED_CHASSIS = REGISTER.registerBlock("reinforced_chassis", p -> new VehicleFrameBlock(ChassisGrade.REINFORCED, p),
            vehicle());
    public static final DeferredBlock<VehicleFrameBlock> INDUSTRIAL_CHASSIS = REGISTER.registerBlock("industrial_chassis", p -> new VehicleFrameBlock(ChassisGrade.INDUSTRIAL, p),
            vehicle());
    public static final DeferredBlock<ModularChassisBlock> MODULAR_CHASSIS = REGISTER.registerBlock("modular_chassis", ModularChassisBlock::new,
            vehicle());
    public static final DeferredBlock<VehicleEngineBlock> VEHICLE_ENGINE = REGISTER.registerBlock("vehicle_engine", p -> new VehicleEngineBlock(EngineSize.STANDARD, p),
            vehicle());
    public static final DeferredBlock<VehicleEngineBlock> COMPACT_ENGINE = REGISTER.registerBlock("compact_engine", p -> new VehicleEngineBlock(EngineSize.COMPACT, p),
            vehicle());
    public static final DeferredBlock<VehicleEngineBlock> HEAVY_ENGINE = REGISTER.registerBlock("heavy_engine", p -> new VehicleEngineBlock(EngineSize.HEAVY, p),
            vehicle());
    public static final DeferredBlock<VehicleEngineBlock> MARINE_ENGINE = REGISTER.registerBlock("marine_engine", p -> new VehicleEngineBlock(EngineSize.MARINE, p),
            vehicle());
    public static final DeferredBlock<AssembledEngineBlock> ENGINE_BLOCK = REGISTER.registerBlock("engine_block", p -> new AssembledEngineBlock(EnginePlan.BASIC, p),
            vehicle());
    public static final DeferredBlock<AssembledEngineBlock> V_ENGINE_BLOCK = REGISTER.registerBlock("v_engine_block", p -> new AssembledEngineBlock(EnginePlan.V_BLOCK, p),
            vehicle());
    public static final DeferredBlock<AssembledEngineBlock> INDUSTRIAL_ENGINE_BLOCK = REGISTER.registerBlock("industrial_engine_block", p -> new AssembledEngineBlock(EnginePlan.INDUSTRIAL, p),
            vehicle());
    public static final DeferredBlock<AssembledEngineBlock> JET_ENGINE_BLOCK = REGISTER.registerBlock("jet_engine_block", p -> new AssembledEngineBlock(EnginePlan.JET, p),
            vehicle());
    public static final DeferredBlock<AssembledEngineBlock> TURBOFAN_ENGINE_BLOCK = REGISTER.registerBlock("turbofan_engine_block", p -> new AssembledEngineBlock(EnginePlan.TURBOFAN, p),
            vehicle());
    public static final DeferredBlock<FuelTankBlock> FUEL_TANK = REGISTER.registerBlock("fuel_tank", FuelTankBlock::new,
            vehicle());
    public static final DeferredBlock<ThrusterBlock> PLASMA_THRUSTER = REGISTER.registerBlock("plasma_thruster", p -> new ThrusterBlock(EngineSize.THRUSTER, p),
            vehicle());
    public static final DeferredBlock<ThrusterBlock> LARGE_PLASMA_THRUSTER = REGISTER.registerBlock("large_plasma_thruster", p -> new ThrusterBlock(EngineSize.LARGE_THRUSTER, p),
            vehicle());
    public static final DeferredBlock<GyroscopeBlock> GYROSCOPE = REGISTER.registerBlock("gyroscope", GyroscopeBlock::new,
            vehicle());
    public static final DeferredBlock<NavigatorBlock> NAVIGATION_COMPUTER = REGISTER.registerBlock("navigation_computer", NavigatorBlock::new,
            vehicle());
    public static final DeferredBlock<ReactorBlock> PLASMA_REACTOR = REGISTER.registerBlock("plasma_reactor", ReactorBlock::new,
            vehicle().lightLevel(s -> s.getValue(ReactorBlock.LIT) ? 9 : 0));
    public static final DeferredBlock<RadiatorBlock> ENGINE_RADIATOR = REGISTER.registerBlock("engine_radiator", p -> new RadiatorBlock(2_200.0, 30.0, 6.0, p),
            vehicle());
    public static final DeferredBlock<RadiatorBlock> INDUSTRIAL_RADIATOR = REGISTER.registerBlock("industrial_radiator", p -> new RadiatorBlock(6_500.0, 90.0, 12.0, p),
            vehicle());
    public static final DeferredBlock<BodyPanelBlock> CAR_BODY = REGISTER.registerBlock("car_body", p -> new BodyPanelBlock(BodyPanelBlock.Form.FULL, 10.0, p),
            vehicle());
    public static final DeferredBlock<BodyPanelBlock> CAR_SLOPE = REGISTER.registerBlock("car_slope", p -> new BodyPanelBlock(BodyPanelBlock.Form.SLOPE, 8.0, p),
            vehicle());
    public static final DeferredBlock<BodyPanelBlock> WINDSHIELD = REGISTER.registerBlock("windshield", p -> new BodyPanelBlock(BodyPanelBlock.Form.WINDSHIELD, 8.0, p),
            vehicle());
    public static final DeferredBlock<BodyPanelBlock> BOAT_HULL = REGISTER.registerBlock("boat_hull", p -> new BodyPanelBlock(BodyPanelBlock.Form.FULL, 14.0, p),
            vehicle());
    public static final DeferredBlock<BodyPanelBlock> BOAT_BOW = REGISTER.registerBlock("boat_bow", p -> new BodyPanelBlock(BodyPanelBlock.Form.BOW, 10.0, p),
            vehicle());
    public static final DeferredBlock<SternTubeBlock> STERN_TUBE = REGISTER.registerBlock("stern_tube", SternTubeBlock::new,
            vehicle());
    public static final DeferredBlock<ScrewBlock> BOAT_SCREW = REGISTER.registerBlock("boat_screw", ScrewBlock::new,
            vehicle().forceSolidOn());
    public static final DeferredBlock<com.mechanica.structures.minecraft.ShipScrewBlock> SHIP_SCREW = REGISTER.registerBlock("ship_screw", com.mechanica.structures.minecraft.ShipScrewBlock::new,
            vehicle().forceSolidOn());
    public static final DeferredBlock<RudderBlock> BOAT_RUDDER = REGISTER.registerBlock("boat_rudder", RudderBlock::new,
            vehicle().forceSolidOn());
    public static final DeferredBlock<BodyPanelBlock> HULL_WINDOW = REGISTER.registerBlock("hull_window", p -> new BodyPanelBlock(BodyPanelBlock.Form.WINDOW, 30.0, p),
            vehicle());
    public static final DeferredBlock<HatchBlock> HATCH = REGISTER.registerBlock("hatch", HatchBlock::new,
            vehicle());
    public static final DeferredBlock<BallastTankBlock> BALLAST_TANK = REGISTER.registerBlock("ballast_tank", BallastTankBlock::new,
            vehicle());
    public static final DeferredBlock<SealedRodBlock> SEALED_ROD = REGISTER.registerBlock("sealed_rod", SealedRodBlock::new,
            vehicle());
    public static final DeferredBlock<HeadlightBlock> HEADLIGHT = REGISTER.registerBlock("headlight", HeadlightBlock::new,
            vehicle().lightLevel(state -> state.getValue(HeadlightBlock.LIT) ? 15 : 0));
    public static final DeferredBlock<TailLightBlock> TAIL_LIGHT = REGISTER.registerBlock("tail_light", TailLightBlock::new,
            vehicle().lightLevel(state -> 5 * state.getValue(TailLightBlock.GLOW)));
    public static final DeferredBlock<ExhaustStackBlock> EXHAUST_STACK = REGISTER.registerBlock("exhaust_stack", ExhaustStackBlock::new,
            vehicle());
    public static final DeferredBlock<com.mechanica.structures.minecraft.AnchorBlock> ANCHOR = REGISTER.registerBlock("anchor",
            com.mechanica.structures.minecraft.AnchorBlock::new, vehicle());
    public static final DeferredBlock<com.mechanica.structures.minecraft.WinchBlock> WINCH = REGISTER.registerBlock("winch",
            com.mechanica.structures.minecraft.WinchBlock::new, transmission());
    public static final DeferredBlock<WorkshopBlock> VEHICLE_WORKSHOP = REGISTER.registerBlock("vehicle_workshop", WorkshopBlock::new,
            vehicle());
    /** Acabamentos. */
    public static final Map<TrimBlock.Kind, DeferredBlock<TrimBlock>> TRIMS = new EnumMap<>(TrimBlock.Kind.class);

    static {
        for (TrimBlock.Kind kind : TrimBlock.Kind.values()) {
            TRIMS.put(kind, REGISTER.registerBlock(kind.id(), p -> new TrimBlock(kind, p), vehicle()));
        }
    }

    public static final DeferredBlock<HornBlock> CAR_HORN = REGISTER.registerBlock("car_horn", HornBlock::new,
            vehicle());
    public static final DeferredBlock<TrunkBlock> CAR_TRUNK = REGISTER.registerBlock("car_trunk", TrunkBlock::new,
            vehicle());
    public static final DeferredBlock<PropellerBlock> PROPELLER = REGISTER.registerBlock("propeller", PropellerBlock::new,
            vehicle());
    /** Cubo de rotor: as pas entram uma a uma. */
    public static final DeferredBlock<RotorHubBlock> ROTOR_HUB = REGISTER.registerBlock("rotor_hub", RotorHubBlock::new,
            vehicle());
    public static final DeferredBlock<AirfoilBlock> WING = REGISTER.registerBlock("wing", AirfoilBlock::new,
            vehicle());
    public static final DeferredBlock<ControlSurfaceBlock> CONTROL_SURFACE = REGISTER.registerBlock("control_surface", ControlSurfaceBlock::new,
            vehicle());
    public static final DeferredBlock<WheelBlock> VEHICLE_WHEEL = REGISTER.registerBlock("vehicle_wheel", p -> new WheelBlock(false, p),
            vehicle());
    public static final DeferredBlock<WheelBlock> LANDING_GEAR = REGISTER.registerBlock("landing_gear", p -> new WheelBlock(true, p),
            vehicle());
    /** Uma roda por arquitetura de suspensao. */
    public static final Map<SuspensionKind, DeferredBlock<SuspensionBlock>> SUSPENSIONS = new EnumMap<>(SuspensionKind.class);

    static {
        for (SuspensionKind kind : SuspensionKind.values()) {
            SUSPENSIONS.put(kind, REGISTER.registerBlock(kind.id(), p -> SuspensionBlock.of(kind, p), vehicle()));
        }
    }

    /** Rodas de esteira. */
    public static final Map<TrackRole, DeferredBlock<TrackBlock>> TRACK_WHEELS = new EnumMap<>(TrackRole.class);

    static {
        for (TrackRole role : TrackRole.values()) {
            TRACK_WHEELS.put(role, REGISTER.registerBlock(role.id(), p -> new TrackBlock(role, p), vehicle()));
        }
    }

    /** Articulacoes de veiculo. */
    public static final Map<JointKind, DeferredBlock<JointBlock>> JOINTS = new EnumMap<>(JointKind.class);

    static {
        for (JointKind kind : JointKind.values()) {
            JOINTS.put(kind, REGISTER.registerBlock(kind.id(), p -> new JointBlock(kind, p), vehicle()));
        }
    }

    /** Pecas de oleo, menos a mangueira. */
    public static final Map<HydraulicPart, DeferredBlock<HydraulicBlock>> HYDRAULICS = new EnumMap<>(HydraulicPart.class);

    static {
        for (HydraulicPart part : HydraulicPart.values()) {
            if (part != HydraulicPart.HOSE) {
                HYDRAULICS.put(part, REGISTER.registerBlock(part.id(), p -> new HydraulicBlock(part, p), vehicle()));
            }
        }
    }

    public static final DeferredBlock<HydraulicHoseBlock> HYDRAULIC_HOSE = REGISTER.registerBlock("hydraulic_hose", HydraulicHoseBlock::new,
            vehicle());
    public static final DeferredBlock<BucketBlock> DIGGING_BUCKET = REGISTER.registerBlock("digging_bucket", BucketBlock::new,
            vehicle());
    public static final DeferredBlock<TrackFrameBlock> TRACK_FRAME = REGISTER.registerBlock("track_frame", TrackFrameBlock::new,
            vehicle());
    public static final DeferredBlock<AirCompressorBlock> AIR_COMPRESSOR = REGISTER.registerBlock("air_compressor", AirCompressorBlock::new,
            vehicle());
    public static final DeferredBlock<SteeringRodBlock> STEERING_ROD = REGISTER.registerBlock("steering_rod", p -> new SteeringRodBlock(false, p),
            vehicle());
    public static final DeferredBlock<SteeringRodBlock> TIE_ROD_END = REGISTER.registerBlock("tie_rod_end", p -> new SteeringRodBlock(true, p),
            vehicle());
    public static final DeferredBlock<SteeringBoxBlock> STEERING_BOX = REGISTER.registerBlock("steering_box", SteeringBoxBlock::new,
            vehicle());
    public static final DeferredBlock<SteeringShaftBlock> STEERING_SHAFT = REGISTER.registerBlock("steering_shaft", SteeringShaftBlock::new,
            vehicle());
    public static final DeferredBlock<EnvelopeBlock> ENVELOPE = REGISTER.registerBlock("envelope", EnvelopeBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.4F, 1.0F).sound(SoundType.WOOL));
    public static final DeferredBlock<FuelEngineBlock> FUEL_ENGINE = REGISTER.registerBlock("fuel_engine", FuelEngineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(FuelEngineBlock.LIT) ? FIRE_LIGHT : 0));
    public static final DeferredBlock<FoundryBlock> FOUNDRY = REGISTER.registerBlock("foundry", FoundryBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(FoundryBlock.LIT) ? FIRE_LIGHT : 0));
    public static final DeferredBlock<HeatTreaterBlock> HEAT_TREATER = REGISTER.registerBlock("heat_treater", HeatTreaterBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(HeatTreaterBlock.LIT) ? FIRE_LIGHT : 0));
    public static final DeferredBlock<CastingTableBlock> CASTING_TABLE = REGISTER.registerBlock("casting_table", CastingTableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<EngineCoreBlock> ENGINE_CORE = REGISTER.registerBlock("engine_core", EngineCoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(EngineCoreBlock.LIT) ? FIRE_LIGHT : 0));
    /** Motor montado bloco a bloco: o controlador e acoplamento, e uma peca de cada tipo. */
    public static final DeferredBlock<CombustionEngineBlock> COMBUSTION_ENGINE = REGISTER.registerBlock("combustion_engine", CombustionEngineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(CombustionEngineBlock.LIT) ? FIRE_LIGHT : 0));
    public static final java.util.Map<EnginePart, DeferredBlock<EnginePartBlock>> ENGINE_PARTS = new java.util.EnumMap<>(EnginePart.class);

    static {
        for (EnginePart part : EnginePart.values()) {
            ENGINE_PARTS.put(part, REGISTER.registerBlock("engine_" + part.name().toLowerCase(java.util.Locale.ROOT), p -> new EnginePartBlock(part, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        }
    }

    /** Painel industrial: tela dos motores montados. */
    public static final DeferredBlock<com.mechanica.industrial.minecraft.IndustrialPanelBlock> INDUSTRIAL_PANEL = REGISTER.registerBlock("industrial_panel",
            com.mechanica.industrial.minecraft.IndustrialPanelBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> 6));
    /** Nucleo energetico montado: hidrogenio, fluxo experimental e eter ficticio. */
    public static final DeferredBlock<com.mechanica.electrical.minecraft.EnergyCoreBlock> ENERGY_CORE = REGISTER.registerBlock("energy_core",
            com.mechanica.electrical.minecraft.EnergyCoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    public static final java.util.Map<com.mechanica.industrial.core.CorePart, DeferredBlock<com.mechanica.industrial.minecraft.CorePartBlock>> CORE_PARTS =
            new java.util.EnumMap<>(com.mechanica.industrial.core.CorePart.class);

    static {
        for (com.mechanica.industrial.core.CorePart part : com.mechanica.industrial.core.CorePart.values()) {
            CORE_PARTS.put(part, REGISTER.registerBlock("core_" + part.name().toLowerCase(java.util.Locale.ROOT), p -> new com.mechanica.industrial.minecraft.CorePartBlock(part, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                            .lightLevel(state -> part.core() == null ? 0 : 10)));
        }
    }

    /** Turbina ou maquina a vapor montada bloco a bloco: o controlador e uma peca de cada tipo. */
    public static final DeferredBlock<com.mechanica.industrial.minecraft.BuiltTurbineBlock> BUILT_TURBINE = REGISTER.registerBlock("built_turbine",
            com.mechanica.industrial.minecraft.BuiltTurbineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    public static final java.util.Map<com.mechanica.industrial.turbine.TurbinePart, DeferredBlock<com.mechanica.industrial.minecraft.TurbinePartBlock>> TURBINE_PARTS =
            new java.util.EnumMap<>(com.mechanica.industrial.turbine.TurbinePart.class);

    static {
        for (com.mechanica.industrial.turbine.TurbinePart part : com.mechanica.industrial.turbine.TurbinePart.values()) {
            TURBINE_PARTS.put(part, REGISTER.registerBlock("turbine_" + part.name().toLowerCase(java.util.Locale.ROOT), p -> new com.mechanica.industrial.minecraft.TurbinePartBlock(part, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        }
    }

    /** Motor eletrico montado bloco a bloco: o controlador, a saida extra e uma peca de cada tipo. */
    public static final DeferredBlock<com.mechanica.electrical.minecraft.BuiltMotorBlock> BUILT_MOTOR = REGISTER.registerBlock("built_motor",
            com.mechanica.electrical.minecraft.BuiltMotorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<com.mechanica.industrial.minecraft.MotorOutputBlock> MOTOR_OUTPUT = REGISTER.registerBlock("motor_output",
            com.mechanica.industrial.minecraft.MotorOutputBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    public static final java.util.Map<com.mechanica.industrial.electric.MotorPart, DeferredBlock<com.mechanica.industrial.minecraft.MotorPartBlock>> MOTOR_PARTS =
            new java.util.EnumMap<>(com.mechanica.industrial.electric.MotorPart.class);

    static {
        for (com.mechanica.industrial.electric.MotorPart part : com.mechanica.industrial.electric.MotorPart.values()) {
            MOTOR_PARTS.put(part, REGISTER.registerBlock("motor_" + part.name().toLowerCase(java.util.Locale.ROOT), p -> new com.mechanica.industrial.minecraft.MotorPartBlock(part, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        }
    }

    public static final DeferredBlock<ProcessorCoreBlock> PROCESSOR_CORE = REGISTER.registerBlock("processor_core", ProcessorCoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<SensorBlock> SENSOR = REGISTER.registerBlock("sensor", SensorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<ClutchBlock> CLUTCH = REGISTER.registerBlock("clutch", ClutchBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<SpeedControllerBlock> SPEED_CONTROLLER = REGISTER.registerBlock("speed_controller", p -> new SpeedControllerBlock(GearboxKind.COMMON, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<SpeedControllerBlock> HEAVY_GEARBOX = REGISTER.registerBlock("heavy_gearbox", p -> new SpeedControllerBlock(GearboxKind.HEAVY, p),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<MachineControllerBlock> MACHINE_CONTROLLER = REGISTER.registerBlock("machine_controller", MachineControllerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<LogicModuleBlock> LOGIC_MODULE = REGISTER.registerBlock("logic_module", LogicModuleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.5F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<ControllerBlock> CONTROLLER = REGISTER.registerBlock("controller", ControllerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<MonitorBlock> MONITOR = REGISTER.registerBlock("monitor", MonitorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<LoaderBlock> LOADER = REGISTER.registerBlock("item_loader", LoaderBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<DispatcherBlock> DISPATCHER = REGISTER.registerBlock("dispatcher", DispatcherBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<SupplyPostBlock> SUPPLY_POST = REGISTER.registerBlock("supply_post", SupplyPostBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<ProductionDeskBlock> PRODUCTION_DESK = REGISTER.registerBlock("production_desk", ProductionDeskBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<WarehouseBlock> WAREHOUSE = REGISTER.registerBlock("warehouse", WarehouseBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<ContractBoardBlock> CONTRACT_BOARD = REGISTER.registerBlock("contract_board", ContractBoardBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredBlock<FreightCrateBlock> FREIGHT_CRATE = REGISTER.registerBlock("freight_crate", FreightCrateBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F, 6.0F).sound(SoundType.WOOD));
    /** Pedacos de jazida; ver {@code data/mechanica/worldgen}. */
    public static final DeferredBlock<LodeBlock> COAL_LODE = REGISTER.registerBlock("coal_lode", LodeBlock::new, lode(MapColor.COLOR_BLACK));
    public static final DeferredBlock<LodeBlock> COPPER_LODE = REGISTER.registerBlock("copper_lode", LodeBlock::new, lode(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<LodeBlock> IRON_LODE = REGISTER.registerBlock("iron_lode", LodeBlock::new, lode(MapColor.RAW_IRON));
    /** Um bloco por tipo de armazenamento. */
    public static final Map<StorageKind, DeferredBlock<StorageBlock>> STORAGES = new EnumMap<>(StorageKind.class);
    /** Um bloco por tipo de transportador. */
    public static final Map<TransportKind, DeferredBlock<TransportBlock>> TRANSPORTS = new EnumMap<>(TransportKind.class);

    /** Uma maquina por tipo de processo. */
    public static final Map<ProcessKind, DeferredBlock<ProcessingBlock>> PROCESSING = new EnumMap<>(ProcessKind.class);

    public static final Map<MachineTool, DeferredBlock<MachineToolBlock>> MACHINE_TOOLS = new EnumMap<>(MachineTool.class);

    public static final Map<ModuleKind, DeferredBlock<ModuleBlock>> MODULES = new EnumMap<>(ModuleKind.class);

    private static BlockBehaviour.Properties lode(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties vehicle() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 3.0F).sound(SoundType.METAL).noOcclusion();
    }

    private static BlockBehaviour.Properties transmission() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn();
    }

    /** Um bloco por nivel. */
    public static final Map<BatteryTier, DeferredBlock<BatteryBlock>> BATTERIES = new EnumMap<>(BatteryTier.class);

    static {
        for (BatteryTier tier : BatteryTier.values()) {
            BATTERIES.put(tier, REGISTER.registerBlock(BatteryBlock.id(tier), p -> new BatteryBlock(tier, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
        }
        for (ProcessKind kind : ProcessKind.values()) {
            PROCESSING.put(kind, REGISTER.registerBlock(kind.id(), p -> new ProcessingBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
        }
        for (ModuleKind kind : ModuleKind.values()) {
            MODULES.put(kind, REGISTER.registerBlock(kind.id(), p -> RotorModuleBlock.turns(kind) ? new RotorModuleBlock(kind, p) : new ModuleBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
        }
        for (StorageKind kind : StorageKind.values()) {
            STORAGES.put(kind, REGISTER.registerBlock(kind.id(), p -> new StorageBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
        }
        for (TransportKind kind : TransportKind.values()) {
            TRANSPORTS.put(kind, REGISTER.registerBlock(kind.id(), p -> new TransportBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 3.0F).sound(SoundType.METAL).noOcclusion()));
        }
        for (MachineTool kind : MachineTool.values()) {
            MACHINE_TOOLS.put(kind, REGISTER.registerBlock(kind.id(), p -> new MachineToolBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
        }
        com.mechanica.decoration.DecoBlocks.init();
    }
}
