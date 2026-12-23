package com.mechanica.registry;

import com.mechanica.automation.minecraft.ClutchBlock;
import com.mechanica.automation.minecraft.ControllerBlock;
import com.mechanica.automation.minecraft.LogicModuleBlock;
import com.mechanica.automation.minecraft.MachineControllerBlock;
import com.mechanica.automation.minecraft.MonitorBlock;
import com.mechanica.automation.minecraft.SensorBlock;
import com.mechanica.automation.minecraft.SpeedControllerBlock;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.fluid.minecraft.FluidPipeBlock;
import com.mechanica.fluid.minecraft.FluidPumpBlock;
import com.mechanica.fluid.minecraft.FluidValveBlock;
import com.mechanica.industrial.minecraft.BoilerBlock;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.CastingTableBlock;
import com.mechanica.industrial.minecraft.CogwheelBlock;
import com.mechanica.industrial.minecraft.CondenserBlock;
import com.mechanica.industrial.minecraft.PulleyBlock;
import com.mechanica.industrial.minecraft.ReverserBlock;
import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.minecraft.EngineCoreBlock;
import com.mechanica.industrial.minecraft.FoundryBlock;
import com.mechanica.industrial.minecraft.FuelEngineBlock;
import com.mechanica.industrial.minecraft.HeatTreaterBlock;
import com.mechanica.industrial.minecraft.MachineToolBlock;
import com.mechanica.industrial.minecraft.ModuleBlock;
import com.mechanica.industrial.minecraft.ProcessingBlock;
import com.mechanica.industrial.minecraft.ProcessorCoreBlock;
import com.mechanica.industrial.minecraft.RotorModuleBlock;
import com.mechanica.industrial.minecraft.ShaftBlock;
import com.mechanica.industrial.minecraft.SteamPipeBlock;
import com.mechanica.industrial.minecraft.SteamTurbineBlock;
import com.mechanica.industrial.modular.ModuleKind;
import com.mechanica.industrial.processing.ProcessKind;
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

    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(MechanicaConstants.MOD_ID);

    public static final DeferredBlock<ShaftBlock> SHAFT = REGISTER.registerBlock("shaft", ShaftBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<CogwheelBlock> COGWHEEL = REGISTER.registerBlock("cogwheel", p -> new CogwheelBlock(Cog.Size.SMALL, p), transmission());
    public static final DeferredBlock<CogwheelBlock> LARGE_COGWHEEL = REGISTER.registerBlock("large_cogwheel", p -> new CogwheelBlock(Cog.Size.LARGE, p),
            transmission());
    public static final DeferredBlock<PulleyBlock> PULLEY = REGISTER.registerBlock("pulley", PulleyBlock::new, transmission());
    public static final DeferredBlock<CardanBlock> CARDAN = REGISTER.registerBlock("cardan", CardanBlock::new, transmission());
    public static final DeferredBlock<ReverserBlock> REVERSER = REGISTER.registerBlock("reverser", ReverserBlock::new, transmission());
    public static final DeferredBlock<FluidPipeBlock> FLUID_PIPE = REGISTER.registerBlock("fluid_pipe", FluidPipeBlock::new, transmission());
    public static final DeferredBlock<FluidValveBlock> FLUID_VALVE = REGISTER.registerBlock("fluid_valve", FluidValveBlock::new, transmission());
    public static final DeferredBlock<FluidPumpBlock> FLUID_PUMP = REGISTER.registerBlock("fluid_pump", FluidPumpBlock::new, transmission());
    public static final DeferredBlock<SteamPipeBlock> STEAM_PIPE = REGISTER.registerBlock("steam_pipe", SteamPipeBlock::new, transmission());
    public static final DeferredBlock<BoilerBlock> BOILER = REGISTER.registerBlock("boiler", BoilerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(BoilerBlock.LIT) ? FIRE_LIGHT : 0));
    public static final DeferredBlock<SteamTurbineBlock> STEAM_TURBINE = REGISTER.registerBlock("steam_turbine", SteamTurbineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<CondenserBlock> CONDENSER = REGISTER.registerBlock("condenser", CondenserBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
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
    public static final DeferredBlock<ProcessorCoreBlock> PROCESSOR_CORE = REGISTER.registerBlock("processor_core", ProcessorCoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<SensorBlock> SENSOR = REGISTER.registerBlock("sensor", SensorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<ClutchBlock> CLUTCH = REGISTER.registerBlock("clutch", ClutchBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<SpeedControllerBlock> SPEED_CONTROLLER = REGISTER.registerBlock("speed_controller", SpeedControllerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion());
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
    /** Um bloco por tipo de armazenamento. */
    public static final Map<StorageKind, DeferredBlock<StorageBlock>> STORAGES = new EnumMap<>(StorageKind.class);
    /** Um bloco por tipo de transportador. */
    public static final Map<TransportKind, DeferredBlock<TransportBlock>> TRANSPORTS = new EnumMap<>(TransportKind.class);

    /** Uma maquina por tipo de processo. */
    public static final Map<ProcessKind, DeferredBlock<ProcessingBlock>> PROCESSING = new EnumMap<>(ProcessKind.class);

    public static final Map<MachineTool, DeferredBlock<MachineToolBlock>> MACHINE_TOOLS = new EnumMap<>(MachineTool.class);

    public static final Map<ModuleKind, DeferredBlock<ModuleBlock>> MODULES = new EnumMap<>(ModuleKind.class);

    private static BlockBehaviour.Properties transmission() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion();
    }

    static {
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
    }
}
