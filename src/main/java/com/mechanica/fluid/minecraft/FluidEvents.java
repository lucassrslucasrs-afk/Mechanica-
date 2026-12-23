package com.mechanica.fluid.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Liga as tubulacoes aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class FluidEvents {
    private FluidEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FluidEvents::onCapabilities);
        NeoForge.EVENT_BUS.addListener(FluidEvents::onLevelTick);
        NeoForge.EVENT_BUS.addListener(FluidEvents::onLevelUnload);
    }

    private static void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.FLUID_PIPE.get(), (pipe, side) -> pipe);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.FLUID_VALVE.get(), (valve, side) -> valve);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.FLUID_PUMP.get(), (pump, side) -> pump);
        event.registerBlockEntity(MechanicaCapabilities.ACTUATOR, ModBlockEntities.FLUID_VALVE.get(), (valve, side) -> valve);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelPipes.tick(level);
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelPipes.forget(level);
        }
    }
}
