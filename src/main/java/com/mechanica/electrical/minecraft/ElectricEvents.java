package com.mechanica.electrical.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Liga a eletricidade aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class ElectricEvents {
    private ElectricEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ElectricEvents::onCapabilities);
        modEventBus.addListener(SpanNetwork::register);
        modEventBus.addListener(BatteryBankNetwork::register);
        NeoForge.EVENT_BUS.addListener(ElectricEvents::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ElectricEvents::onLevelUnload);
    }

    private static void onCapabilities(RegisterCapabilitiesEvent event) {
        for (BlockEntityType<? extends BlockEntity> type : List.of(ModBlockEntities.ELECTRIC_CABLE.get(), ModBlockEntities.GENERATOR.get(),
                ModBlockEntities.ELECTRIC_MOTOR.get(), ModBlockEntities.ASSEMBLED_MOTOR.get(), ModBlockEntities.BATTERY.get(), ModBlockEntities.PROTECTION.get(), ModBlockEntities.TRANSFORMER.get(),
                ModBlockEntities.ELECTRIC_LAMP.get(), ModBlockEntities.BUILT_MOTOR.get(), ModBlockEntities.MOTOR_OUTPUT.get(), ModBlockEntities.ENERGY_CORE.get(),
                ModBlockEntities.WIND_TURBINE.get(), ModBlockEntities.SOLAR_PANEL.get(), ModBlockEntities.ENERGY_METER.get(), ModBlockEntities.UTILITY_POLE.get())) {
            event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, type, (block, side) -> (IMeasurable) block);
        }
        event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, ModBlockEntities.ELECTRIC_MOTOR.get(), (motor, side) -> motor);
        event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, ModBlockEntities.ASSEMBLED_MOTOR.get(), (motor, side) -> motor);
        event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, ModBlockEntities.BUILT_MOTOR.get(), (motor, side) -> motor);
        event.registerBlockEntity(MechanicaCapabilities.CONTROLLABLE, ModBlockEntities.ENERGY_CORE.get(), (core, side) -> core);
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, ModBlockEntities.ENERGY_CORE.get(), (core, side) -> core.fuel());
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelWires.tick(level);
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelWires.forget(level);
        }
    }
}
