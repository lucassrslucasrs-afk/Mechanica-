package com.mechanica.registry;

import com.mechanica.electrical.minecraft.ReactorBlockEntity;
import com.mechanica.structures.minecraft.NavigatorBlockEntity;
import com.mechanica.automation.minecraft.ClutchBlockEntity;
import com.mechanica.automation.minecraft.ControllerBlockEntity;
import com.mechanica.automation.minecraft.LogicModuleBlockEntity;
import com.mechanica.automation.minecraft.MachineControllerBlockEntity;
import com.mechanica.automation.minecraft.MonitorBlockEntity;
import com.mechanica.automation.minecraft.SensorBlockEntity;
import com.mechanica.automation.minecraft.SpeedControllerBlockEntity;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.AssembledMotorBlockEntity;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.electrical.minecraft.BatteryBlockEntity;
import com.mechanica.electrical.minecraft.ElectricCableBlockEntity;
import com.mechanica.electrical.minecraft.ElectricLampBlockEntity;
import com.mechanica.electrical.minecraft.ElectricMotorBlockEntity;
import com.mechanica.electrical.minecraft.GeneratorBlockEntity;
import com.mechanica.electrical.minecraft.ProtectionBlockEntity;
import com.mechanica.electrical.minecraft.TransformerBlockEntity;
import com.mechanica.fluid.minecraft.FluidPipeBlockEntity;
import com.mechanica.fluid.minecraft.FluidPumpBlockEntity;
import com.mechanica.fluid.minecraft.FluidValveBlockEntity;
import com.mechanica.industrial.minecraft.BoilerBlockEntity;
import com.mechanica.industrial.minecraft.CastingTableBlockEntity;
import com.mechanica.industrial.minecraft.CondenserBlockEntity;
import com.mechanica.industrial.minecraft.DriveJointBlockEntity;
import com.mechanica.industrial.minecraft.EngineCoreBlockEntity;
import com.mechanica.industrial.minecraft.FoundryBlockEntity;
import com.mechanica.industrial.minecraft.FuelEngineBlockEntity;
import com.mechanica.industrial.minecraft.HandCrankBlockEntity;
import com.mechanica.industrial.minecraft.HeatTreaterBlockEntity;
import com.mechanica.industrial.minecraft.MachineToolBlock;
import com.mechanica.industrial.minecraft.MachineToolBlockEntity;
import com.mechanica.industrial.minecraft.ProcessingBlock;
import com.mechanica.industrial.minecraft.ProcessingBlockEntity;
import com.mechanica.industrial.minecraft.ProcessorCoreBlockEntity;
import com.mechanica.industrial.minecraft.PulleyBlockEntity;
import com.mechanica.industrial.minecraft.RotorBlockEntity;
import com.mechanica.industrial.minecraft.RotorModuleBlock;
import com.mechanica.industrial.minecraft.ShaftBlockEntity;
import com.mechanica.industrial.minecraft.SteamTurbineBlockEntity;
import com.mechanica.industrial.minecraft.TransmissionBlockEntity;
import com.mechanica.industrial.minecraft.WaterWheelBlockEntity;
import com.mechanica.storage.bulk.StorageKind;
import com.mechanica.storage.minecraft.BinBlockEntity;
import com.mechanica.storage.minecraft.ContainerBlockEntity;
import com.mechanica.storage.minecraft.DispatcherBlockEntity;
import com.mechanica.storage.minecraft.LoaderBlockEntity;
import com.mechanica.storage.minecraft.ProductionDeskBlockEntity;
import com.mechanica.storage.minecraft.SupplyPostBlockEntity;
import com.mechanica.storage.minecraft.TankBlockEntity;
import com.mechanica.storage.minecraft.TransportBlock;
import com.mechanica.storage.minecraft.TransportBlockEntity;
import com.mechanica.storage.minecraft.WarehouseBlockEntity;
import com.mechanica.structures.minecraft.AssembledEngineBlockEntity;
import com.mechanica.structures.minecraft.CockpitBlockEntity;
import com.mechanica.structures.minecraft.PhysicsCoreBlockEntity;
import com.mechanica.structures.minecraft.ScrewPistonBlockEntity;
import com.mechanica.structures.minecraft.SwivelBearingBlockEntity;
import com.mechanica.structures.minecraft.TrunkBlockEntity;
import com.mechanica.structures.minecraft.VehicleEngineBlockEntity;
import com.mechanica.structures.minecraft.VehiclePartBlockEntity;
import com.mechanica.thermal.minecraft.ElectricHeaterBlockEntity;
import com.mechanica.thermal.minecraft.HeatConductorBlockEntity;
import com.mechanica.world.delivery.ContractBoardBlockEntity;
import com.mechanica.world.delivery.FreightCrateBlockEntity;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de block entities. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> REGISTER =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MechanicaConstants.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HandCrankBlockEntity>> HAND_CRANK = REGISTER.register("hand_crank",
            () -> BlockEntityType.Builder.of(HandCrankBlockEntity::new, ModBlocks.HAND_CRANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterWheelBlockEntity>> WATER_WHEEL = REGISTER.register("water_wheel",
            () -> BlockEntityType.Builder.of(WaterWheelBlockEntity::new, ModBlocks.WATER_WHEEL.get(), ModBlocks.LARGE_WATER_WHEEL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShaftBlockEntity>> SHAFT = REGISTER.register("shaft",
            () -> BlockEntityType.Builder.of(ShaftBlockEntity::new, ModBlocks.SHAFT.get(), ModBlocks.STERN_TUBE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransmissionBlockEntity>> TRANSMISSION = REGISTER.register("transmission",
            () -> BlockEntityType.Builder.of(TransmissionBlockEntity::new, Stream.of(Stream.of(ModBlocks.COGWHEEL, ModBlocks.LARGE_COGWHEEL, ModBlocks.CARDAN, ModBlocks.REVERSER),
                    ModBlocks.GEAR_CASES.values().stream(), ModBlocks.DIFFERENTIALS.values().stream()).flatMap(s -> s).map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DriveJointBlockEntity>> DRIVE_JOINT = REGISTER.register("drive_joint",
            () -> BlockEntityType.Builder.of(DriveJointBlockEntity::new, ModBlocks.DRIVE_JOINT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PulleyBlockEntity>> PULLEY = REGISTER.register("pulley",
            () -> BlockEntityType.Builder.of(PulleyBlockEntity::new, ModBlocks.PULLEY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPipeBlockEntity>> FLUID_PIPE = REGISTER.register("fluid_pipe",
            () -> BlockEntityType.Builder.of(FluidPipeBlockEntity::new, ModBlocks.FLUID_PIPE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidValveBlockEntity>> FLUID_VALVE = REGISTER.register("fluid_valve",
            () -> BlockEntityType.Builder.of(FluidValveBlockEntity::new, ModBlocks.FLUID_VALVE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.structures.minecraft.WinchBlockEntity>> WINCH = REGISTER.register("winch",
            () -> BlockEntityType.Builder.of(com.mechanica.structures.minecraft.WinchBlockEntity::new, ModBlocks.WINCH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.exoarmor.crafting.ExoChargerBlockEntity>> EXO_CHARGER = REGISTER.register("exo_charger",
            () -> BlockEntityType.Builder.of(com.mechanica.exoarmor.crafting.ExoChargerBlockEntity::new, ModBlocks.EXO_CHARGER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.backpack.minecraft.BackpackChargerBlockEntity>> BACKPACK_CHARGER = REGISTER.register("backpack_charger",
            () -> BlockEntityType.Builder.of(com.mechanica.backpack.minecraft.BackpackChargerBlockEntity::new, ModBlocks.BACKPACK_CHARGER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.backpack.station.BackpackStationBlockEntity>> BACKPACK_STATION = REGISTER.register("backpack_station",
            () -> BlockEntityType.Builder.of(com.mechanica.backpack.station.BackpackStationBlockEntity::new, ModBlocks.BACKPACK_STATION.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.exoarmor.crafting.ExoStationBlockEntity>> EXO_STATION = REGISTER.register("exo_station",
            () -> BlockEntityType.Builder.of(com.mechanica.exoarmor.crafting.ExoStationBlockEntity::new, ModBlocks.EXO_STATION.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPumpBlockEntity>> FLUID_PUMP = REGISTER.register("fluid_pump",
            () -> BlockEntityType.Builder.of(FluidPumpBlockEntity::new, ModBlocks.FLUID_PUMP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BoilerBlockEntity>> BOILER = REGISTER.register("boiler",
            () -> BlockEntityType.Builder.of(BoilerBlockEntity::new, ModBlocks.BOILER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteamTurbineBlockEntity>> STEAM_TURBINE = REGISTER.register("steam_turbine",
            () -> BlockEntityType.Builder.of(SteamTurbineBlockEntity::new, ModBlocks.STEAM_TURBINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CondenserBlockEntity>> CONDENSER = REGISTER.register("condenser",
            () -> BlockEntityType.Builder.of(CondenserBlockEntity::new, ModBlocks.CONDENSER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricCableBlockEntity>> ELECTRIC_CABLE = REGISTER.register("electric_cable",
            () -> BlockEntityType.Builder.of(ElectricCableBlockEntity::new, ModBlocks.ELECTRIC_CABLE.get(), ModBlocks.THIN_CABLE.get(),
                    ModBlocks.ARMORED_CABLE.get(), ModBlocks.HIGH_VOLTAGE_CABLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeneratorBlockEntity>> GENERATOR = REGISTER.register("generator",
            () -> BlockEntityType.Builder.of(GeneratorBlockEntity::new, ModBlocks.GENERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AssembledMotorBlockEntity>> ASSEMBLED_MOTOR = REGISTER.register("assembled_motor",
            () -> BlockEntityType.Builder.of(AssembledMotorBlockEntity::new, ModBlocks.MOTOR_HOUSING.get(), ModBlocks.INDUSTRIAL_MOTOR_HOUSING.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricMotorBlockEntity>> ELECTRIC_MOTOR = REGISTER.register("electric_motor",
            () -> BlockEntityType.Builder.of(ElectricMotorBlockEntity::new, ModBlocks.ELECTRIC_MOTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BatteryBlockEntity>> BATTERY = REGISTER.register("battery",
            () -> BlockEntityType.Builder.of(BatteryBlockEntity::new, ModBlocks.BATTERIES.values().stream().map(DeferredBlock::get)
                    .toArray(BatteryBlock[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProtectionBlockEntity>> PROTECTION = REGISTER.register("protection",
            () -> BlockEntityType.Builder.of(ProtectionBlockEntity::new, ModBlocks.CIRCUIT_BREAKER.get(), ModBlocks.FUSE_BOX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransformerBlockEntity>> TRANSFORMER = REGISTER.register("transformer",
            () -> BlockEntityType.Builder.of(TransformerBlockEntity::new, ModBlocks.TRANSFORMER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.WindTurbineBlockEntity>> WIND_TURBINE = REGISTER.register("wind_turbine",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.WindTurbineBlockEntity::new, ModBlocks.WIND_TURBINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.WindTowerBlockEntity>> WIND_TOWER = REGISTER.register("wind_tower",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.WindTowerBlockEntity::new, ModBlocks.WIND_TOWER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.SolarPanelBlockEntity>> SOLAR_PANEL = REGISTER.register("solar_panel",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.SolarPanelBlockEntity::new, ModBlocks.SOLAR_PANEL.get(), ModBlocks.SOLAR_TRACKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.EnergyMeterBlockEntity>> ENERGY_METER = REGISTER.register("energy_meter",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.EnergyMeterBlockEntity::new, ModBlocks.ENERGY_METER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.UtilityPoleBlockEntity>> UTILITY_POLE = REGISTER.register("utility_pole",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.UtilityPoleBlockEntity::new, ModBlocks.WOODEN_POLE.get(), ModBlocks.STEEL_POLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.BatteryBankBlockEntity>> BATTERY_BANK = REGISTER.register("battery_bank",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.BatteryBankBlockEntity::new, ModBlocks.BATTERY_BANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.renewable.minecraft.AnemometerBlockEntity>> ANEMOMETER = REGISTER.register("anemometer",
            () -> BlockEntityType.Builder.of(com.mechanica.renewable.minecraft.AnemometerBlockEntity::new, ModBlocks.ANEMOMETER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.industrial.minecraft.WindmillBlockEntity>> WINDMILL = REGISTER.register("windmill",
            () -> BlockEntityType.Builder.of(com.mechanica.industrial.minecraft.WindmillBlockEntity::new, ModBlocks.WINDMILL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricLampBlockEntity>> ELECTRIC_LAMP = REGISTER.register("electric_lamp",
            () -> BlockEntityType.Builder.of(ElectricLampBlockEntity::new, ModBlocks.ELECTRIC_LAMP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricHeaterBlockEntity>> ELECTRIC_HEATER = REGISTER.register("electric_heater",
            () -> BlockEntityType.Builder.of(ElectricHeaterBlockEntity::new, ModBlocks.ELECTRIC_HEATER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeatConductorBlockEntity>> HEAT_CONDUCTOR = REGISTER.register("heat_conductor",
            () -> BlockEntityType.Builder.of(HeatConductorBlockEntity::new, ModBlocks.HEAT_CONDUCTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CockpitBlockEntity>> COCKPIT = REGISTER.register("cockpit",
            () -> BlockEntityType.Builder.of(CockpitBlockEntity::new, ModBlocks.COCKPIT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhysicsCoreBlockEntity>> PHYSICS_CORE = REGISTER.register("physics_core",
            () -> BlockEntityType.Builder.of(PhysicsCoreBlockEntity::new, ModBlocks.PHYSICS_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SwivelBearingBlockEntity>> SWIVEL_BEARING = REGISTER.register("swivel_bearing",
            () -> BlockEntityType.Builder.of(SwivelBearingBlockEntity::new, ModBlocks.SWIVEL_BEARING.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ScrewPistonBlockEntity>> SCREW_PISTON = REGISTER.register("screw_piston",
            () -> BlockEntityType.Builder.of(ScrewPistonBlockEntity::new, ModBlocks.SCREW_PISTON.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VehicleEngineBlockEntity>> VEHICLE_ENGINE = REGISTER.register("vehicle_engine",
            () -> BlockEntityType.Builder.of(VehicleEngineBlockEntity::new, ModBlocks.VEHICLE_ENGINE.get(), ModBlocks.COMPACT_ENGINE.get(), ModBlocks.HEAVY_ENGINE.get(), ModBlocks.MARINE_ENGINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VehicleEngineBlockEntity>> FUEL_TANK = REGISTER.register("fuel_tank",
            () -> BlockEntityType.Builder.of(VehicleEngineBlockEntity::tank, ModBlocks.FUEL_TANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AssembledEngineBlockEntity>> ASSEMBLED_ENGINE = REGISTER.register("assembled_engine",
            () -> BlockEntityType.Builder.of(AssembledEngineBlockEntity::new, ModBlocks.ENGINE_BLOCK.get(), ModBlocks.V_ENGINE_BLOCK.get(), ModBlocks.INDUSTRIAL_ENGINE_BLOCK.get(),
                    ModBlocks.JET_ENGINE_BLOCK.get(), ModBlocks.TURBOFAN_ENGINE_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrunkBlockEntity>> TRUNK = REGISTER.register("car_trunk",
            () -> BlockEntityType.Builder.of(TrunkBlockEntity::new, ModBlocks.CAR_TRUNK.get(), ModBlocks.DIGGING_BUCKET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VehiclePartBlockEntity>> VEHICLE_PART = REGISTER.register("vehicle_part",
            () -> BlockEntityType.Builder.of(VehiclePartBlockEntity::new, Stream.concat(Stream.concat(Stream.concat(ModBlocks.SUSPENSIONS.values().stream(), Stream.<DeferredBlock<? extends Block>>concat(ModBlocks.JOINTS.values().stream(), ModBlocks.HYDRAULICS.values().stream())), ModBlocks.TRACK_WHEELS.values().stream()).map(DeferredBlock::get),
                    Stream.<Block>of(ModBlocks.PROPELLER.get(), ModBlocks.ROTOR_HUB.get(), ModBlocks.CONTROL_SURFACE.get(), ModBlocks.VEHICLE_WHEEL.get(), ModBlocks.LANDING_GEAR.get(), ModBlocks.BOAT_SCREW.get(), ModBlocks.SHIP_SCREW.get(), ModBlocks.BOAT_RUDDER.get(),
                    ModBlocks.PLASMA_THRUSTER.get(), ModBlocks.LARGE_PLASMA_THRUSTER.get(), ModBlocks.GYROSCOPE.get(), ModBlocks.AIR_COMPRESSOR.get())).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NavigatorBlockEntity>> NAVIGATOR = REGISTER.register("navigation_computer",
            () -> BlockEntityType.Builder.of(NavigatorBlockEntity::new, ModBlocks.NAVIGATION_COMPUTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReactorBlockEntity>> PLASMA_REACTOR = REGISTER.register("plasma_reactor",
            () -> BlockEntityType.Builder.of(ReactorBlockEntity::new, ModBlocks.PLASMA_REACTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelEngineBlockEntity>> FUEL_ENGINE = REGISTER.register("fuel_engine",
            () -> BlockEntityType.Builder.of(FuelEngineBlockEntity::new, ModBlocks.FUEL_ENGINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessingBlockEntity>> PROCESSING = REGISTER.register("processing",
            () -> BlockEntityType.Builder.of(ProcessingBlockEntity::new, ModBlocks.PROCESSING.values().stream().map(DeferredBlock::get)
                    .toArray(ProcessingBlock[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FoundryBlockEntity>> FOUNDRY = REGISTER.register("foundry",
            () -> BlockEntityType.Builder.of(FoundryBlockEntity::new, ModBlocks.FOUNDRY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CastingTableBlockEntity>> CASTING_TABLE = REGISTER.register("casting_table",
            () -> BlockEntityType.Builder.of(CastingTableBlockEntity::new, ModBlocks.CASTING_TABLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeatTreaterBlockEntity>> HEAT_TREATER = REGISTER.register("heat_treater",
            () -> BlockEntityType.Builder.of(HeatTreaterBlockEntity::new, ModBlocks.HEAT_TREATER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineToolBlockEntity>> MACHINE_TOOL = REGISTER.register("machine_tool",
            () -> BlockEntityType.Builder.of(MachineToolBlockEntity::new, ModBlocks.MACHINE_TOOLS.values().stream().map(DeferredBlock::get)
                    .toArray(MachineToolBlock[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.industrial.minecraft.CombustionEngineBlockEntity>> COMBUSTION_ENGINE = REGISTER.register("combustion_engine",
            () -> BlockEntityType.Builder.of(com.mechanica.industrial.minecraft.CombustionEngineBlockEntity::new, ModBlocks.COMBUSTION_ENGINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.EnergyCoreBlockEntity>> ENERGY_CORE = REGISTER.register("energy_core",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.EnergyCoreBlockEntity::new, ModBlocks.ENERGY_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.industrial.minecraft.BuiltTurbineBlockEntity>> BUILT_TURBINE = REGISTER.register("built_turbine",
            () -> BlockEntityType.Builder.of(com.mechanica.industrial.minecraft.BuiltTurbineBlockEntity::new, ModBlocks.BUILT_TURBINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.electrical.minecraft.BuiltMotorBlockEntity>> BUILT_MOTOR = REGISTER.register("built_motor",
            () -> BlockEntityType.Builder.of(com.mechanica.electrical.minecraft.BuiltMotorBlockEntity::new, ModBlocks.BUILT_MOTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mechanica.industrial.minecraft.MotorOutputBlockEntity>> MOTOR_OUTPUT = REGISTER.register("motor_output",
            () -> BlockEntityType.Builder.of(com.mechanica.industrial.minecraft.MotorOutputBlockEntity::new, ModBlocks.MOTOR_OUTPUT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EngineCoreBlockEntity>> ENGINE_CORE = REGISTER.register("engine_core",
            () -> BlockEntityType.Builder.of(EngineCoreBlockEntity::new, ModBlocks.ENGINE_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessorCoreBlockEntity>> PROCESSOR_CORE = REGISTER.register("processor_core",
            () -> BlockEntityType.Builder.of(ProcessorCoreBlockEntity::new, ModBlocks.PROCESSOR_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RotorBlockEntity>> ROTOR = REGISTER.register("rotor",
            () -> BlockEntityType.Builder.of(RotorBlockEntity::new, ModBlocks.MODULES.values().stream().map(DeferredBlock::get)
                    .filter(RotorModuleBlock.class::isInstance).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SensorBlockEntity>> SENSOR = REGISTER.register("sensor",
            () -> BlockEntityType.Builder.of(SensorBlockEntity::new, ModBlocks.SENSOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ClutchBlockEntity>> CLUTCH = REGISTER.register("clutch",
            () -> BlockEntityType.Builder.of(ClutchBlockEntity::new, ModBlocks.CLUTCH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpeedControllerBlockEntity>> SPEED_CONTROLLER = REGISTER.register("speed_controller",
            () -> BlockEntityType.Builder.of(SpeedControllerBlockEntity::new, Stream.concat(Stream.of(ModBlocks.SPEED_CONTROLLER, ModBlocks.HEAVY_GEARBOX), ModBlocks.GEARBOXES.values().stream()).map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineControllerBlockEntity>> MACHINE_CONTROLLER = REGISTER.register("machine_controller",
            () -> BlockEntityType.Builder.of(MachineControllerBlockEntity::new, ModBlocks.MACHINE_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LogicModuleBlockEntity>> LOGIC_MODULE = REGISTER.register("logic_module",
            () -> BlockEntityType.Builder.of(LogicModuleBlockEntity::new, ModBlocks.LOGIC_MODULE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ControllerBlockEntity>> CONTROLLER = REGISTER.register("controller",
            () -> BlockEntityType.Builder.of(ControllerBlockEntity::new, ModBlocks.CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonitorBlockEntity>> MONITOR = REGISTER.register("monitor",
            () -> BlockEntityType.Builder.of(MonitorBlockEntity::new, ModBlocks.MONITOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransportBlockEntity>> TRANSPORT = REGISTER.register("transport",
            () -> BlockEntityType.Builder.of(TransportBlockEntity::new, ModBlocks.TRANSPORTS.values().stream().map(DeferredBlock::get)
                    .toArray(TransportBlock[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LoaderBlockEntity>> LOADER = REGISTER.register("item_loader",
            () -> BlockEntityType.Builder.of(LoaderBlockEntity::new, ModBlocks.LOADER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ContainerBlockEntity>> CONTAINER = REGISTER.register("container",
            () -> BlockEntityType.Builder.of(ContainerBlockEntity::new, ModBlocks.STORAGES.get(StorageKind.CONTAINER).get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BinBlockEntity>> STORAGE_BIN = REGISTER.register("storage_bin",
            () -> BlockEntityType.Builder.of(BinBlockEntity::new, ModBlocks.STORAGES.get(StorageKind.BIN).get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TankBlockEntity>> STORAGE_TANK = REGISTER.register("storage_tank",
            () -> BlockEntityType.Builder.of(TankBlockEntity::new, ModBlocks.STORAGES.get(StorageKind.TANK).get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarehouseBlockEntity>> WAREHOUSE = REGISTER.register("warehouse",
            () -> BlockEntityType.Builder.of(WarehouseBlockEntity::new, ModBlocks.WAREHOUSE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DispatcherBlockEntity>> DISPATCHER = REGISTER.register("dispatcher",
            () -> BlockEntityType.Builder.of(DispatcherBlockEntity::new, ModBlocks.DISPATCHER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SupplyPostBlockEntity>> SUPPLY_POST = REGISTER.register("supply_post",
            () -> BlockEntityType.Builder.of(SupplyPostBlockEntity::new, ModBlocks.SUPPLY_POST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProductionDeskBlockEntity>> PRODUCTION_DESK = REGISTER.register("production_desk",
            () -> BlockEntityType.Builder.of(ProductionDeskBlockEntity::new, ModBlocks.PRODUCTION_DESK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ContractBoardBlockEntity>> CONTRACT_BOARD = REGISTER.register("contract_board",
            () -> BlockEntityType.Builder.of(ContractBoardBlockEntity::new, ModBlocks.CONTRACT_BOARD.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FreightCrateBlockEntity>> FREIGHT_CRATE = REGISTER.register("freight_crate",
            () -> BlockEntityType.Builder.of(FreightCrateBlockEntity::new, ModBlocks.FREIGHT_CRATE.get()).build(null));
}
