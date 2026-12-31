package com.mechanica.industrial.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Liga as maquinas aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class IndustrialEvents {
    private IndustrialEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(IndustrialEvents::onCapabilities);
        modEventBus.addListener(MotionNetwork::register);
        modEventBus.addListener(IndustrialPanelNetwork::register);
        NeoForge.EVENT_BUS.addListener(IndustrialEvents::onCommands);
        NeoForge.EVENT_BUS.addListener(IndustrialEvents::onChunkSent);
        NeoForge.EVENT_BUS.addListener(IndustrialEvents::onLevelTick);
        NeoForge.EVENT_BUS.addListener(IndustrialEvents::onLevelUnload);
    }

    private static void onCommands(RegisterCommandsEvent event) {
        RecipeCommand.register(event.getDispatcher(), event.getBuildContext());
    }

    private static void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.FUEL_ENGINE.get(), (engine, side) -> engine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.FUEL_ENGINE.get(), (engine, side) -> engine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PROCESSING.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.PROCESSING.get(), (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MACHINE_TOOL.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.MACHINE_TOOL.get(), (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ENGINE_CORE.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.COMBUSTION_ENGINE.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.COMBUSTION_ENGINE.get(), (machine, side) -> machine);
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.ENGINE_CORE.get(), (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PROCESSOR_CORE.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.PROCESSOR_CORE.get(), (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.FOUNDRY.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.FOUNDRY.get(), (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.HEAT_TREATER.get(), (machine, side) -> machine.automation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.HEAT_TREATER.get(), (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CASTING_TABLE.get(), (table, side) -> table.automation());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BOILER.get(), (boiler, side) -> boiler.automation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.BOILER.get(), (boiler, side) -> boiler.waterAutomation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CONDENSER.get(), (condenser, side) -> condenser.waterAutomation());
        event.registerBlockEntity(MechanicaCapabilities.MACHINE, ModBlockEntities.BOILER.get(), (boiler, side) -> boiler);
        event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, ModBlockEntities.STEAM_TURBINE.get(), (turbine, side) -> turbine);
        event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, ModBlockEntities.BUILT_TURBINE.get(), (turbine, side) -> turbine);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BUILT_TURBINE.get(), (turbine, side) -> turbine.fuel());
        for (BlockEntityType<? extends BlockEntity> type : List.of(ModBlockEntities.SHAFT.get(), ModBlockEntities.HAND_CRANK.get(), ModBlockEntities.WATER_WHEEL.get(), ModBlockEntities.DRIVE_JOINT.get(), ModBlockEntities.TRANSMISSION.get(), ModBlockEntities.PULLEY.get(),
                ModBlockEntities.BOILER.get(), ModBlockEntities.STEAM_TURBINE.get(), ModBlockEntities.CONDENSER.get(),
                ModBlockEntities.FUEL_ENGINE.get(),
                ModBlockEntities.PROCESSING.get(), ModBlockEntities.MACHINE_TOOL.get(), ModBlockEntities.ENGINE_CORE.get(), ModBlockEntities.COMBUSTION_ENGINE.get(), ModBlockEntities.PROCESSOR_CORE.get(),
                ModBlockEntities.FOUNDRY.get(), ModBlockEntities.HEAT_TREATER.get(), ModBlockEntities.CASTING_TABLE.get(), ModBlockEntities.BUILT_TURBINE.get())) {
            event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, type, (block, side) -> (IMeasurable) block);
        }
        for (BlockEntityType<? extends MachineBlockEntity> type : List.of(ModBlockEntities.BOILER.get(), ModBlockEntities.FUEL_ENGINE.get(), ModBlockEntities.PROCESSING.get(), ModBlockEntities.MACHINE_TOOL.get(),
                ModBlockEntities.ENGINE_CORE.get(), ModBlockEntities.COMBUSTION_ENGINE.get(), ModBlockEntities.PROCESSOR_CORE.get(), ModBlockEntities.FOUNDRY.get(), ModBlockEntities.HEAT_TREATER.get())) {
            event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, type, (machine, side) -> machine);
        }
    }

    /** Depois das block entities: elas ja informaram a potencia deste tick. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelShafts.tick(level);
            LevelMotion.tick(level);
        }
    }

    /** Quem chega ve as maquinas ja em movimento. */
    private static void onChunkSent(ChunkWatchEvent.Sent event) {
        LevelMotion.get(event.getLevel()).sendChunk(event.getPlayer(), event.getPos(), event.getLevel().getGameTime());
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelShafts.forget(level);
            LevelMotion.forget(level);
            ProductionBus.forget(level);
        }
    }
}
