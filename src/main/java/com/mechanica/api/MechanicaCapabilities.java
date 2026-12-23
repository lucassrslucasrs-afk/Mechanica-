package com.mechanica.api;

import com.mechanica.api.energy.IEnergyConsumer;
import com.mechanica.api.energy.IEnergySource;
import com.mechanica.api.machine.IControllable;
import com.mechanica.api.machine.IMachine;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.ISensor;
import com.mechanica.registry.Ids;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;

/**
 * Capabilities de bloco do Mechanica: e por aqui que sistemas vizinhos se descobrem e se comunicam
 * (mecanismo padrao do NeoForge), sem acoplamento direto entre classes de blocos.
 * Cada block entity que implementa um contrato o expoe registrando a capability (RegisterCapabilitiesEvent).
 */
public final class MechanicaCapabilities {
    private MechanicaCapabilities() {}

    public static final BlockCapability<IEnergySource, Direction> ENERGY_SOURCE =
            BlockCapability.createSided(Ids.id("energy_source"), IEnergySource.class);
    public static final BlockCapability<IEnergyConsumer, Direction> ENERGY_CONSUMER =
            BlockCapability.createSided(Ids.id("energy_consumer"), IEnergyConsumer.class);
    public static final BlockCapability<IMachine, Direction> MACHINE =
            BlockCapability.createSided(Ids.id("machine"), IMachine.class);
    public static final BlockCapability<IControllable, Direction> CONTROLLABLE =
            BlockCapability.createSided(Ids.id("controllable"), IControllable.class);
    public static final BlockCapability<IMeasurable, Direction> MEASURABLE =
            BlockCapability.createSided(Ids.id("measurable"), IMeasurable.class);
    public static final BlockCapability<ISensor, Direction> SENSOR =
            BlockCapability.createSided(Ids.id("sensor"), ISensor.class);
    public static final BlockCapability<IActuator, Direction> ACTUATOR =
            BlockCapability.createSided(Ids.id("actuator"), IActuator.class);
}
