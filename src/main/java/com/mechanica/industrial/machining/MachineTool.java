package com.mechanica.industrial.machining;

import com.mechanica.api.sensor.Quantity;
import com.mechanica.industrial.machine.MachinePort;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineThermal;
import com.mechanica.industrial.machine.OperatingCondition;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.ThermalSpec;
import java.util.Locale;
import java.util.Optional;

/**
 * Maquinas de fabricacao. A tolerancia e a que uma maquina nova, com ferramenta nova, consegue trabalhando a toda
 * velocidade. Valores de gameplay, na ordem de grandeza de oficinas comuns.
 */
public enum MachineTool {
    /** Serra: corta em pedacos, sem capricho. */
    SAW(4_000, 0.5, true),
    /** Torno: pecas redondas. */
    LATHE(4_000, 0.05, true),
    /** Furadeira. */
    DRILL(3_000, 0.1, true),
    /** Fresadora: qualquer outra forma. */
    MILL(5_000, 0.06, true),
    /** Montadora: junta pecas prontas; nao corta nada. */
    ASSEMBLER(1_500, 0.05, false);

    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 3;
    private static final double RATED_RPM = 260.0;
    private static final double MIN_SPEED_FRACTION = 0.4;
    private static final double MAX_RPM = 400.0;
    private static final double LIFE_HOURS = 40.0;

    private final double toleranceMillimeters;
    private final boolean cuts;
    private final MachineSpec spec;

    MachineTool(double watts, double toleranceMillimeters, boolean cuts) {
        this.toleranceMillimeters = toleranceMillimeters;
        this.cuts = cuts;
        this.spec = MachineSpec.builder(watts)
                .port(MachinePort.input("material", MachinePort.Medium.ITEM, 64.0 * INPUT_SLOTS))
                .port(MachinePort.input("shaft", MachinePort.Medium.MECHANICAL, watts))
                .port(MachinePort.output("product", MachinePort.Medium.ITEM, 64.0 * OUTPUT_SLOTS))
                .condition(OperatingCondition.between(Quantity.ROTATION_SPEED, MIN_SPEED_FRACTION * RATED_RPM, MAX_RPM))
                .thermal(new MachineThermal(new ThermalSpec(225_000.0, watts * 0.1 / 100.0), 450.0, 0.1))
                .wear(new WearProfile(LIFE_HOURS * 3600.0))
                .build();
    }

    public double toleranceMillimeters() {
        return toleranceMillimeters;
    }

    /** Verdadeiro se usa ferramenta de corte. */
    public boolean cuts() {
        return cuts;
    }

    public MachineSpec spec() {
        return spec;
    }

    public static double ratedOmega() {
        return Rotation.rpmToRadPerSecond(RATED_RPM);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<MachineTool> byId(String id) {
        for (MachineTool t : values()) {
            if (t.id().equals(id)) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }
}
