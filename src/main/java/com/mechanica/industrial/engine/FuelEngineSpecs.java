package com.mechanica.industrial.engine;

import com.mechanica.industrial.machine.MachineControl;
import com.mechanica.industrial.machine.MachinePort;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineThermal;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.thermal.ThermalSpec;

/** Declaracao do motor a combustivel padrao. Valores de gameplay. */
public final class FuelEngineSpecs {
    /** Itens no compartimento de combustivel. */
    public static final int FUEL_SLOT_ITEMS = 64;
    private static final double SHAFT_WATTS = EngineSpec.STANDARD.torque().ratedInputPower() * EngineSpec.STANDARD.torque().efficiency();

    public static final MachineSpec MACHINE = MachineSpec.builder(SHAFT_WATTS)
            .port(MachinePort.input("fuel", MachinePort.Medium.ITEM, FUEL_SLOT_ITEMS))
            .port(MachinePort.output("shaft", MachinePort.Medium.MECHANICAL, SHAFT_WATTS))
            // ~500 kg de ferro; o resto do calor sai pela chamine
            .thermal(new MachineThermal(new ThermalSpec(225_000.0, 40.0), 500.0, 0.1))
            .wear(new WearProfile(40.0 * 3600.0))
            .control(MachineControl.THROTTLE)
            .build();

    private FuelEngineSpecs() {}
}
