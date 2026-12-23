package com.mechanica.industrial.processing;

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
 * Tipos de maquina de processamento mecanico. Cada um vence o material de um jeito ({@link Method}) e tem os proprios
 * limites. Valores de gameplay; a rotacao nominal e perto da que o motor padrao alcanca movendo uma maquina so, para ligar
 * direto sem engrenagem.
 */
public enum ProcessKind {
    /** Britador: quebra pedra por esmagamento. */
    CRUSHER(Method.CRUSH, 8_000, 240, 3_000, 300, 7),
    /** Triturador: laminas rasgam material macio ou ductil. */
    SHREDDER(Method.SHEAR, 6_000, 250, 1_000, 300, 5),
    /** Moedor: transforma em po. */
    GRINDER(Method.CRUSH, 5_000, 260, 3_000, 200, 7),
    /** Prensa: achata metal. */
    PRESS(Method.FORM, 6_000, 250, 1_000, 400, 5),
    MIXER(Method.STIR, 3_000, 270, 15_000, 100, 10),
    SEPARATOR(Method.SIFT, 2_000, 270, 6_000, 250, 10),
    /** Compactador: junta po e farelo em blocos. */
    COMPACTOR(Method.FORM, 6_000, 250, 6_000, 250, 10);

    /** Como a energia entra no material. */
    enum Method {
        CRUSH,
        SHEAR,
        FORM,
        STIR,
        SIFT
    }

    public static final int INPUT_SLOTS = 3;
    public static final int OUTPUT_SLOTS = 4;
    private static final double MIN_SPEED_FRACTION = 0.4;
    private static final double MAX_RPM = 400.0;
    private static final double LIFE_HOURS = 40.0;

    private final Method method;
    private final double ratedRpm;
    private final double maxMegapascals;
    private final double maxHardness;
    private final MachineSpec spec;

    ProcessKind(Method method, double watts, double ratedRpm, double batchKg, double maxMegapascals, double maxHardness) {
        this.method = method;
        this.ratedRpm = ratedRpm;
        this.maxMegapascals = maxMegapascals;
        this.maxHardness = maxHardness;
        this.spec = MachineSpec.builder(watts)
                .port(MachinePort.input("material", MachinePort.Medium.ITEM, 64.0 * INPUT_SLOTS))
                .port(MachinePort.input("shaft", MachinePort.Medium.MECHANICAL, watts))
                .port(MachinePort.output("product", MachinePort.Medium.ITEM, 64.0 * OUTPUT_SLOTS))
                .condition(OperatingCondition.between(Quantity.ROTATION_SPEED, MIN_SPEED_FRACTION * ratedRpm, MAX_RPM))
                .capacity(batchKg, maxMegapascals * 1.0e6)
                // quase toda a energia vira calor no material; 10 % fica na maquina
                .thermal(new MachineThermal(new ThermalSpec(225_000.0, watts * 0.1 / 100.0), 450.0, 0.1))
                .wear(new WearProfile(LIFE_HOURS * 3600.0))
                .build();
    }

    Method method() {
        return method;
    }

    public MachineSpec spec() {
        return spec;
    }

    public double ratedOmega() {
        return Rotation.rpmToRadPerSecond(ratedRpm);
    }

    double maxMegapascals() {
        return maxMegapascals;
    }

    double maxHardness() {
        return maxHardness;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<ProcessKind> byId(String id) {
        for (ProcessKind k : values()) {
            if (k.id().equals(id)) {
                return Optional.of(k);
            }
        }
        return Optional.empty();
    }
}
