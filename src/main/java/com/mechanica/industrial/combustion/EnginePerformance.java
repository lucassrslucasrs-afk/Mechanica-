package com.mechanica.industrial.combustion;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.machine.MachinePort;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineControl;
import com.mechanica.industrial.machine.MachineThermal;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.thermal.ThermalSpec;

/**
 * O que um motor montado entrega, a partir das pecas reais. P = T x RPM x 2pi / 60 no virabrequim; o acoplamento reduz o
 * giro ate o dos eixos do mundo (cerca de 290 RPM sem carga, como os outros motores) e multiplica o torque na mesma
 * proporcao, sem mudar a potencia.
 *
 * <p>Cada cilindro soma potencia, consumo e calor. O virabrequim limita o torque, os arrefecedores tiram calor, e o
 * equilibrio da configuracao decide a vibracao, que gasta o motor mais depressa; as bases cortam parte dela.
 */
public final class EnginePerformance {
    /** Giro dos eixos do mundo sem carga (rad/s), o mesmo dos outros motores. */
    public static final double SHAFT_NO_LOAD_OMEGA = 30.0;
    /** Torque que cada bloco de virabrequim aguenta, no virabrequim (N·m). */
    static final double THROW_TORQUE = 200.0;
    private static final double IDLE_FRACTION = 0.06;
    /** Parte da potencia do combustivel que vira calor no bloco (o resto sai pelo escape e pelo eixo). */
    private static final double HEAT_FRACTION = 0.25;
    private static final double MAX_KELVIN = 393.15;
    private static final double BASE_CONDUCTANCE = 40.0;
    private static final double PER_CYLINDER_CONDUCTANCE = 25.0;
    /** O que cada arrefecedor tira, por grau acima do ar (W/K). */
    static final double COOLER_CONDUCTANCE = 900.0;
    private static final double HEAT_CAPACITY_PER_PART = 80_000.0;
    /** Vida do motor sem vibracao, a plena carga. */
    private static final double LIFE_SECONDS = 50.0 * 3600.0;
    /** Quanto cada base corta da vibracao, ate a metade. */
    private static final double MOUNT_DAMPING = 0.1;
    private static final double MAX_DAMPING = 0.5;

    private EnginePerformance() {}

    /** Quanto o motor vibra: 1 = liso. Poucos cilindros em linha sacodem; V, contrapostos e muitos cilindros sao lisos. */
    public static double vibration(EngineLayout l) {
        int n = l.cylinders();
        double raw = switch (l.configuration()) {
            case OPPOSED, RADIAL -> 1.0;
            case V -> n >= 8 ? 1.0 : 1.4;
            case INLINE_VERTICAL, INLINE_HORIZONTAL, INLINE_INVERTED -> n >= 6 ? 1.0 : n == 4 ? 1.3 : 2.0;
        };
        double damping = Math.min(MAX_DAMPING, MOUNT_DAMPING * l.count(EnginePart.MOUNT));
        return 1.0 + (raw - 1.0) * (1.0 - damping);
    }

    /** Potencia no eixo, no giro nominal (W): a dos cilindros, ate o que o virabrequim aguenta. */
    public static double watts(EngineLayout l) {
        requireValid(l);
        double cylinders = l.cylinders() * l.ignition().kilowattsPerCylinder() * 1000.0;
        double crank = l.count(EnginePart.CRANKSHAFT) * THROW_TORQUE * crankOmega(l);
        return Math.min(cylinders, crank);
    }

    /** Giro nominal do virabrequim (rad/s). */
    public static double crankOmega(EngineLayout l) {
        return l.ignition().crankRpm() * 2.0 * Math.PI / 60.0;
    }

    /** Torque nominal no virabrequim (N·m): T = P / omega. */
    public static double crankTorque(EngineLayout l) {
        return watts(l) / crankOmega(l);
    }

    /** Reducao do acoplamento: giro nominal do virabrequim sobre o giro nominal dos eixos (metade do de vazio). */
    public static double reduction(EngineLayout l) {
        return crankOmega(l) / (0.5 * SHAFT_NO_LOAD_OMEGA);
    }

    public static CapacityClass capacity(EngineLayout l) {
        return CapacityClass.of(watts(l), l.cylinders());
    }

    /** O motor como fonte de torque nos eixos do mundo. */
    public static EngineSpec engine(EngineLayout l) {
        double watts = watts(l);
        double efficiency = l.ignition().efficiency();
        double torque = 2.0 * watts / SHAFT_NO_LOAD_OMEGA; // potencia maxima na metade do giro de vazio
        return new EngineSpec(new TorqueSource(2.0 * torque, SHAFT_NO_LOAD_OMEGA, torque, efficiency, watts / efficiency), IDLE_FRACTION);
    }

    /** Condutancia do motor para o ar: cada cilindro tem aletas, cada arrefecedor tira muito mais (W/K). */
    public static double conductance(EngineLayout l) {
        return BASE_CONDUCTANCE + PER_CYLINDER_CONDUCTANCE * l.cylinders() + COOLER_CONDUCTANCE * l.count(EnginePart.COOLER);
    }

    /** Quanto o motor passa do ar a plena carga, sem parar (K). Acima do limite ele desliga para se proteger. */
    public static double fullLoadRise(EngineLayout l) {
        return HEAT_FRACTION * watts(l) / l.ignition().efficiency() / conductance(l);
    }

    /** Arrefecedores que faltam para nao passar do limite a plena carga, com o ar a 20 graus. */
    public static int coolersShort(EngineLayout l) {
        double allowed = MAX_KELVIN - 293.15;
        double needed = HEAT_FRACTION * watts(l) / l.ignition().efficiency() / allowed - BASE_CONDUCTANCE - PER_CYLINDER_CONDUCTANCE * l.cylinders();
        return Math.max(0, (int) Math.ceil(needed / COOLER_CONDUCTANCE) - l.count(EnginePart.COOLER));
    }

    /** Declaracao para calor, desgaste e controle. */
    public static MachineSpec machine(EngineLayout l) {
        double watts = watts(l);
        int parts = l.parts().values().stream().mapToInt(Integer::intValue).sum();
        return MachineSpec.builder(watts)
                .port(MachinePort.input("fuel", MachinePort.Medium.ITEM, 0.0))
                .port(MachinePort.output("shaft", MachinePort.Medium.MECHANICAL, watts))
                .thermal(new MachineThermal(new ThermalSpec(HEAT_CAPACITY_PER_PART * (1 + parts), conductance(l)), MAX_KELVIN, HEAT_FRACTION))
                .wear(new WearProfile(LIFE_SECONDS / vibration(l)))
                .control(MachineControl.THROTTLE)
                .build();
    }

    /** Inercia do conjunto girando (kg·m² nos eixos do mundo). */
    public static double inertia(EngineLayout l) {
        return 10.0 + 4.0 * l.count(EnginePart.CRANKSHAFT) + 2.0 * l.cylinders();
    }

    /** Massa de todas as pecas (kg). */
    public static double massKg(EngineLayout l) {
        return l.parts().entrySet().stream().mapToDouble(e -> e.getKey().massKg() * e.getValue()).sum();
    }

    /** Consumo a plena carga (kg/h). */
    public static double fuelKgPerHour(EngineLayout l, com.mechanica.thermal.combustion.FuelKind fuel) {
        return watts(l) * l.ignition().powerWith(fuel) / l.ignition().efficiency() / fuel.heatingValueJPerKg() * 3600.0;
    }

    private static void requireValid(EngineLayout l) {
        if (!l.valid() || l.ignition() == null) {
            throw new IllegalArgumentException("Motor incompleto: " + l.problems());
        }
    }
}
