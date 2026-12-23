package com.mechanica.industrial.heavy;

import com.mechanica.api.sensor.Quantity;
import com.mechanica.industrial.machine.MachinePort;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineThermal;
import com.mechanica.industrial.machine.OperatingCondition;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.ThermalSpec;

/** O que as maquinas grandes pedem do eixo. Valores de gameplay. */
public final class HeavySpecs {
    private static final double MIN_RPM = 100.0;
    private static final double MAX_RPM = 400.0;
    private static final double LIFE_HOURS = 40.0;
    public static final double RATED_OMEGA = Rotation.rpmToRadPerSecond(240.0);
    /** 12 kW; vence ate dureza 10 (300 MPa). */
    public static final MachineSpec EXCAVATOR = spec(12_000.0, 1_500.0);
    public static final MachineSpec CRANE = spec(8_000.0, CraneProgram.CAPACITY_KG);

    private HeavySpecs() {}

    private static MachineSpec spec(double watts, double kg) {
        return MachineSpec.builder(watts)
                .port(MachinePort.input("shaft", MachinePort.Medium.MECHANICAL, watts))
                .condition(OperatingCondition.between(Quantity.ROTATION_SPEED, MIN_RPM, MAX_RPM))
                .capacity(kg, 300.0e6)
                .thermal(new MachineThermal(new ThermalSpec(400_000.0, watts * 0.1 / 100.0), 450.0, 0.1))
                .wear(new WearProfile(LIFE_HOURS * 3600.0))
                .build();
    }
}
