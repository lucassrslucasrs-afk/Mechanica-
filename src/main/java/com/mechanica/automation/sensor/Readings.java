package com.mechanica.automation.sensor;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.electrical.CableState;
import com.mechanica.electrical.NodeElectricalState;
import com.mechanica.fluid.PipeState;
import com.mechanica.fluid.TankState;
import com.mechanica.mechanical.NodeState;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.steam.SteamVessel;
import java.util.EnumMap;
import java.util.Map;

/** Traduz o estado de cada sistema simulado em leituras. Nada aqui calcula fisica: so le e converte unidade. */
public final class Readings {
    private Readings() {}

    /** Eixo: rotacao, torque e potencia, sem sinal. */
    public static Map<Quantity, Double> shaft(NodeState s) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        out.put(Quantity.ROTATION_SPEED, Rotation.radPerSecondToRpm(Math.abs(s.omega())));
        out.put(Quantity.TORQUE, Math.abs(s.shaftTorque()));
        out.put(Quantity.POWER, Math.abs(s.powerWatts()));
        return out;
    }

    /** Ponto de uma rede eletrica: tensao, e a corrente e a potencia que entram ou saem por ele. */
    public static Map<Quantity, Double> electricalNode(NodeElectricalState s) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        out.put(Quantity.VOLTAGE, s.voltageVolts());
        out.put(Quantity.CURRENT, Math.max(s.sourceCurrentAmperes(), s.loadCurrentAmperes()));
        out.put(Quantity.POWER, Math.max(s.sourcePowerWatts(), s.loadPowerWatts()));
        return out;
    }

    /** Cabo: corrente que passa por ele, em qualquer sentido. */
    public static Map<Quantity, Double> cable(CableState s) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        out.put(Quantity.CURRENT, Math.abs(s.currentAmperes()));
        return out;
    }

    public static Map<Quantity, Double> tank(TankState s) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        out.put(Quantity.TEMPERATURE, s.kelvin());
        out.put(Quantity.PRESSURE, s.pressurePa());
        out.put(Quantity.FILL_FRACTION, s.fillFraction());
        return out;
    }

    public static Map<Quantity, Double> pipe(PipeState s) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        out.put(Quantity.FLUID_FLOW, Math.abs(s.volumeFlowM3PerS()));
        return out;
    }

    /** Caldeira ou acumulador de vapor; o nivel e o da agua. */
    public static Map<Quantity, Double> vessel(SteamVessel v) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        out.put(Quantity.TEMPERATURE, v.kelvin());
        out.put(Quantity.PRESSURE, v.pressure());
        out.put(Quantity.FILL_FRACTION, v.liquidFraction());
        return out;
    }

    public static double machineState(MachineState s) {
        return s.ordinal();
    }

    /** Estado a partir da leitura; nulo se o numero nao corresponde a nenhum. */
    public static MachineState machineState(double reading) {
        int i = (int) Math.round(reading);
        return i >= 0 && i < MachineState.values().length ? MachineState.values()[i] : null;
    }
}
