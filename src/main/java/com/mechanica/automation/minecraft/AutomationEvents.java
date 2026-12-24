package com.mechanica.automation.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.registry.ModBlockEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Liga a automacao aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class AutomationEvents {
    private AutomationEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(AutomationEvents::onCapabilities);
        modEventBus.addListener(MonitorNetwork::register);
    }

    private static void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(MechanicaCapabilities.SENSOR, ModBlockEntities.SENSOR.get(), (sensor, side) -> sensor);
        event.registerBlockEntity(MechanicaCapabilities.ACTUATOR, ModBlockEntities.CLUTCH.get(), (actuator, side) -> actuator);
        event.registerBlockEntity(MechanicaCapabilities.ACTUATOR, ModBlockEntities.SPEED_CONTROLLER.get(), (actuator, side) -> actuator);
        event.registerBlockEntity(MechanicaCapabilities.ACTUATOR, ModBlockEntities.MACHINE_CONTROLLER.get(), (actuator, side) -> actuator);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.SWIVEL_BEARING.get(), (shaft, side) -> shaft);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.SCREW_PISTON.get(), (shaft, side) -> shaft);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.CLUTCH.get(), (shaft, side) -> shaft);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.SPEED_CONTROLLER.get(), (shaft, side) -> shaft);
    }
}
