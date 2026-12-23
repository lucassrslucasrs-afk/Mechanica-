package com.mechanica.thermal.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Liga o calor aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class HeatEvents {
    private HeatEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(HeatEvents::onCapabilities);
        NeoForge.EVENT_BUS.addListener(HeatEvents::onLevelTick);
        NeoForge.EVENT_BUS.addListener(HeatEvents::onLevelUnload);
    }

    private static void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.HEAT_CONDUCTOR.get(), (conductor, side) -> conductor);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.ELECTRIC_HEATER.get(), (heater, side) -> heater);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelHeat.tick(level);
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelHeat.forget(level);
        }
    }
}
