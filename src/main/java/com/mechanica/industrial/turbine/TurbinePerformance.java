package com.mechanica.industrial.turbine;

import com.mechanica.industrial.combustion.CapacityClass;
import com.mechanica.industrial.steam.Boiler;
import com.mechanica.physics.Constants;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.steam.SteamMath;
import com.mechanica.thermal.steam.TurbineSpec;

/**
 * Quanto cada maquina montada entrega. Todas tem redutor embutido: o eixo do mundo gira a 240 RPM no melhor ponto, com o
 * regulador fechando entre 260 e 300 RPM e a protecao desarmando a 420 RPM, como a turbina pequena que ja existia.
 */
public final class TurbinePerformance {
    public static final double RATED_RPM = 240.0;
    public static final double TRIP_RPM = 420.0;
    private static final double GOVERNOR_STARTS = 260.0;
    private static final double GOVERNOR_CLOSES = 300.0;
    /** Vapor que cada conjunto de pas engole a plena carga (kg/s). */
    static final double FLOW_PER_BLADES = 0.05;
    /** Vapor que cada conjunto de pistoes engole a plena carga (kg/s). */
    static final double FLOW_PER_PISTON = 0.035;
    /** Agua que cada conjunto de pas da turbina hidraulica deixa passar (m³/s). */
    static final double WATER_PER_BLADES = 0.05;
    public static final int MAX_HEAD = 32;
    /** Potencia no eixo de cada conjunto de pas da turbina a gas (W). */
    static final double GAS_WATTS_PER_BLADES = 12_000.0;
    /** Parte do calor do combustivel que a turbina a gas joga na carcaca. */
    static final double GAS_HEAT_FRACTION = 0.12;
    static final double CASING_COOLS = 3_000.0;
    static final double COOLING_COOLS = 15_000.0;
    private static final double WATER_DENSITY = 1000.0;
    private static final double GRAVITY = 9.81;

    private TurbinePerformance() {}

    public static double ratedOmega() {
        return Rotation.rpmToRadPerSecond(RATED_RPM);
    }

    /** Abertura que o regulador da, pelo giro do eixo do mundo (0 a 1). */
    public static double governor(double omega) {
        return Math.clamp((GOVERNOR_CLOSES - Rotation.radPerSecondToRpm(Math.abs(omega))) / (GOVERNOR_CLOSES - GOVERNOR_STARTS), 0.0, 1.0);
    }

    public static boolean overspeed(double omega) {
        return Rotation.radPerSecondToRpm(Math.abs(omega)) > TRIP_RPM;
    }

    /** Rendimento da expansao: mais estagios, melhor, ate um teto. */
    public static double efficiency(TurbineLayout l) {
        int extra = Math.max(0, l.stages() - 1);
        return switch (l.kind()) {
            case STEAM_TURBINE -> Math.min(0.88, 0.62 + 0.06 * extra);
            case STEAM_ENGINE -> Math.min(0.75, 0.55 + 0.10 * Math.min(2, l.count(TurbinePart.EXPANSION_CHAMBER)));
            case HYDRAULIC -> Math.min(0.92, 0.75 + 0.04 * extra);
            case GAS -> Math.min(0.40, 0.26 + 0.03 * extra);
        };
    }

    /** Vapor a plena carga (kg/s); zero se nao e a vapor. */
    public static double steamFlow(TurbineLayout l) {
        return l.kind() == TurbineKind.STEAM_TURBINE ? FLOW_PER_BLADES * l.working() : l.kind() == TurbineKind.STEAM_ENGINE ? FLOW_PER_PISTON * l.working() : 0.0;
    }

    /**
     * A turbina como a fisica do vapor a ve, para uma das caldeiras ligadas: cada uma alimenta a sua parte dos bocais.
     *
     * @param boilers quantas caldeiras dividem o vapor
     */
    public static TurbineSpec steamSpec(TurbineLayout l, int boilers) {
        return TurbineSpec.rated(Boiler.WORKING_PRESSURE, Constants.STANDARD_ATMOSPHERE, steamFlow(l) / Math.max(1, boilers), efficiency(l), RATED_RPM, TRIP_RPM);
    }

    /** Agua que passa a plena carga (m³/s). */
    public static double waterFlow(TurbineLayout l) {
        return WATER_PER_BLADES * l.working();
    }

    /** Potencia da queda d'agua que entra na turbina (W). */
    public static double waterWatts(TurbineLayout l, int head) {
        return WATER_DENSITY * GRAVITY * Math.clamp(head, 0, MAX_HEAD) * waterFlow(l);
    }

    /** Calor do combustivel que a turbina a gas queima a plena carga (W). */
    public static double gasInputWatts(TurbineLayout l) {
        return GAS_WATTS_PER_BLADES * l.working() / efficiency(l);
    }

    /** Refrigeracao que falta; sem ela a turbina a gas reduz a potencia. */
    public static int coolingShort(TurbineLayout l) {
        if (l.kind() != TurbineKind.GAS) {
            return 0;
        }
        double heat = GAS_HEAT_FRACTION * gasInputWatts(l) - CASING_COOLS * l.count(TurbinePart.CASING);
        return Math.max(0, (int) Math.ceil(heat / COOLING_COOLS) - l.count(TurbinePart.COOLING));
    }

    /** Fracao da potencia liberada pela refrigeracao (1 = toda). */
    public static double coolingLimit(TurbineLayout l) {
        if (l.kind() != TurbineKind.GAS) {
            return 1.0;
        }
        double heat = GAS_HEAT_FRACTION * gasInputWatts(l);
        double cooled = CASING_COOLS * l.count(TurbinePart.CASING) + COOLING_COOLS * l.count(TurbinePart.COOLING);
        return Math.clamp(cooled / heat, 0.0, 1.0);
    }

    /** Potencia que entra a plena carga (W): vapor ideal, queda d'agua ou calor do combustivel. */
    public static double inputWatts(TurbineLayout l, int head) {
        return switch (l.kind()) {
            case STEAM_TURBINE, STEAM_ENGINE -> steamSpec(l, 1).torque().ratedInputPower();
            case HYDRAULIC -> waterWatts(l, head);
            case GAS -> gasInputWatts(l) * coolingLimit(l);
        };
    }

    /** Potencia nominal no eixo (W). No vapor, com a caldeira a 25 bar soltando no ar. */
    public static double shaftWatts(TurbineLayout l, int head) {
        return inputWatts(l, head) * efficiency(l);
    }

    /** Curva de torque no eixo do mundo para maquinas sem vapor (agua e gas). */
    public static TorqueSource torque(TurbineLayout l, int head) {
        double input = Math.max(1.0, inputWatts(l, head));
        double rated = efficiency(l) * input / ratedOmega();
        return new TorqueSource(2.0 * rated, 2.0 * ratedOmega(), rated, efficiency(l), input);
    }

    /** Combustivel queimado a plena carga (kg/s). */
    public static double fuelKgPerSecond(TurbineLayout l, double heatingValue) {
        return inputWatts(l, 0) / heatingValue;
    }

    /** Giro do rotor de verdade, para mostrar (RPM). */
    public static double rotorRpm(TurbineLayout l, double omega) {
        return l.kind().rpm() * Math.abs(omega) / ratedOmega();
    }

    public static CapacityClass capacity(TurbineLayout l, int head) {
        return CapacityClass.of(shaftWatts(l, head), l.working());
    }

    public static double inertia(TurbineLayout l) {
        return 20.0 + 8.0 * l.count(TurbinePart.ROTOR) + 2.0 * l.working();
    }

    /** Salto de entalpia ideal do vapor saturado a 25 bar soltando no ar (J/kg), para o manual e os testes. */
    public static double steamDrop() {
        return SteamMath.isentropicDrop(Boiler.WORKING_PRESSURE, SteamMath.saturationTemperature(Boiler.WORKING_PRESSURE), Constants.STANDARD_ATMOSPHERE);
    }
}
