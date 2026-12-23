package com.mechanica.industrial.modular;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.machine.MachineControl;
import com.mechanica.industrial.machine.MachinePort;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineThermal;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.thermal.ThermalSpec;

/** Desempenho de uma maquina modular a partir dos modulos dela. Valores de gameplay. */
public final class ModularPerformance {
    private static final double BURNER_WATTS = 100_000.0;
    private static final double TURBINE_WATTS = 40_000.0;
    /** Torque que cada mancal aguenta (N·m). */
    private static final double BEARING_TORQUE = 3_000.0;
    /** Rendimento com turbinas de sobra. */
    private static final double BEST_EFFICIENCY = 0.40;
    /** Quanto cada turbina por queimador aproxima do melhor rendimento. */
    private static final double EXPANSION = 1.5;
    /** Velocidade sem carga (rad/s), igual a do motor pequeno: as maquinas servem nos dois. */
    private static final double NO_LOAD_OMEGA = 30.0;
    private static final double IDLE_FRACTION = 0.05;
    private static final double HEAT_FRACTION = 0.1;
    private static final double MAX_KELVIN = 500.0;
    private static final double BASE_CONDUCTANCE = 60.0;
    private static final double COOLING_CONDUCTANCE = 120.0;
    private static final double MODULE_HEAT_CAPACITY = 60_000.0;
    private static final double LIFE_SECONDS = 60.0 * 3600.0;
    private static final double SCALE_SAVING = 0.03;
    private static final double MAX_SAVING = 0.2;

    private ModularPerformance() {}

    /** Motor grande. Exige um conjunto valido. */
    public static EngineSpec engine(ModularLayout layout) {
        requireValid(layout);
        double burners = layout.count(ModuleKind.BURNER);
        double turbines = layout.count(ModuleKind.TURBINE);
        double efficiency = BEST_EFFICIENCY * -Math.expm1(-EXPANSION * turbines / burners);
        // o ponto de potencia maxima fica na metade da velocidade sem carga
        double bearingWatts = layout.count(ModuleKind.BEARING) * BEARING_TORQUE * 0.5 * NO_LOAD_OMEGA;
        double watts = Math.min(burners * BURNER_WATTS * efficiency, Math.min(turbines * TURBINE_WATTS, bearingWatts));
        double torque = 2.0 * watts / NO_LOAD_OMEGA;
        return new EngineSpec(new TorqueSource(2.0 * torque, NO_LOAD_OMEGA, torque, efficiency, watts / efficiency), IDLE_FRACTION);
    }

    /** Declaracao do motor, para calor e desgaste. */
    public static MachineSpec engineMachine(ModularLayout layout) {
        TorqueSource t = engine(layout).torque();
        double watts = t.ratedInputPower() * t.efficiency();
        return MachineSpec.builder(watts)
                .port(MachinePort.input("fuel", MachinePort.Medium.ITEM, 0.0))
                .port(MachinePort.output("shaft", MachinePort.Medium.MECHANICAL, watts))
                .thermal(thermal(layout, MAX_KELVIN))
                .wear(new WearProfile(LIFE_SECONDS))
                .control(MachineControl.THROTTLE)
                .build();
    }

    public static double engineInertia(ModularLayout layout) {
        return 20.0 + 15.0 * layout.count(ModuleKind.TURBINE);
    }

    private static MachineThermal thermal(ModularLayout layout, double maxKelvin) {
        int modules = layout.counts().values().stream().mapToInt(Integer::intValue).sum();
        return new MachineThermal(new ThermalSpec(MODULE_HEAT_CAPACITY * (1 + modules),
                BASE_CONDUCTANCE + COOLING_CONDUCTANCE * layout.count(ModuleKind.COOLING)), maxKelvin, HEAT_FRACTION);
    }

    /** Quantas vezes mais potencia que a maquina de um bloco, limitada pelo mancal. */
    public static double processorScale(ProcessKind kind, ModularLayout layout) {
        requireValid(layout);
        double bearingWatts = layout.count(ModuleKind.BEARING) * BEARING_TORQUE * kind.ratedOmega();
        return Math.min(layout.count(ModuleKind.DRIVE), bearingWatts / kind.spec().ratedWatts());
    }

    /** Declaracao da maquina de processamento ampliada: mesmo processo e mesmos limites de material, mais potencia. */
    public static MachineSpec processor(ProcessKind kind, ModularLayout layout) {
        MachineSpec base = kind.spec();
        double scale = processorScale(kind, layout);
        return new MachineSpec(base.ports(), base.ratedWatts() * scale, base.minPowerFraction(), base.batchKg(), base.strengthPascals(),
                base.conditions(), base.components(), base.controls(), thermal(layout, base.thermal().maxKelvin()), new WearProfile(LIFE_SECONDS));
    }

    /** Energia por lote em relacao a maquina pequena: em escala se perde menos, ate 20 %. */
    public static double energyFactor(ModularLayout layout) {
        return 1.0 - Math.min(MAX_SAVING, SCALE_SAVING * (layout.count(ModuleKind.DRIVE) - 1));
    }

    public static double processorInertia(ModularLayout layout) {
        return 10.0 + 5.0 * layout.count(ModuleKind.DRIVE);
    }

    private static void requireValid(ModularLayout layout) {
        if (!layout.valid()) {
            throw new IllegalArgumentException("Maquina incompleta: " + layout.problems());
        }
    }
}
