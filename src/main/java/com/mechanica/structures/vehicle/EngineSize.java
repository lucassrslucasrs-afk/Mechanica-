package com.mechanica.structures.vehicle;

import com.mechanica.electrical.motor.MotorDesign;

/**
 * Tamanhos de motor de veiculo, do mais fraco ao mais forte. Todos giram na mesma faixa; o que muda e a forca e o quanto gastam. Dos
 * prontos, o maior aproveita menos do carvao; dos montados por pecas, aproveita mais, mas esquenta.
 */
public enum EngineSize implements PartSpec {
    COMPACT(100_000.0, 60.0, 128, 0.18, 0.04, 0.0),
    /** Montado por pecas, dois cilindros: o ar basta para esfria-lo. */
    ASSEMBLED(120_000.0, 90.0, 160, 0.22, 0.04, 1_900.0),
    STANDARD(300_000.0, 150.0, 256, 0.15, 0.05, 0.0),
    /** Montado por pecas, quatro cilindros em V: na forca maxima pede dois radiadores. */
    V_BLOCK(400_000.0, 260.0, 384, 0.24, 0.04, 1_700.0),
    HEAVY(900_000.0, 380.0, 640, 0.13, 0.06, 0.0),
    /** Montado por pecas, oito cilindros: pede dois radiadores industriais. */
    INDUSTRIAL(1_200_000.0, 700.0, 896, 0.26, 0.04, 3_500.0),
    /** Motor naval: grande, lento e economico; o trocador de calor com a agua do mar o esfria sem radiador. */
    MARINE(1_500_000.0, 1_100.0, 1_024, 0.30, 0.04, 400_000.0),
    /** Eletricos montados por pecas: sem tanque, com o rotor de cobre ou de imas. */
    ELECTRIC_COPPER(new MotorDesign(MotorDesign.Casing.COMPACT, MotorDesign.Rotor.COPPER), 90.0),
    ELECTRIC_MAGNET(new MotorDesign(MotorDesign.Casing.COMPACT, MotorDesign.Rotor.MAGNET), 90.0),
    LARGE_ELECTRIC_COPPER(new MotorDesign(MotorDesign.Casing.INDUSTRIAL, MotorDesign.Rotor.COPPER), 360.0),
    LARGE_ELECTRIC_MAGNET(new MotorDesign(MotorDesign.Casing.INDUSTRIAL, MotorDesign.Rotor.MAGNET), 360.0),
    /** A jato, montados por pecas: empurram sozinhos, sem eixo nem helice, e o vento os esfria. */
    JET(3_000_000.0, 420.0, 1_024, 0.30, 0.10, 40_000.0, 15_000.0),
    TURBOFAN(9_000_000.0, 1_500.0, 2_560, 0.36, 0.08, 100_000.0, 60_000.0),
    /** Propulsores de plasma: eletricos, empurram para um lado, tambem sem ar. */
    THRUSTER(600_000.0, 180.0, 0, 0.90, 0.005, 0.0, 30_000.0),
    LARGE_THRUSTER(6_000_000.0, 1_600.0, 0, 0.92, 0.005, 0.0, 300_000.0),
    /** Reator de plasma: so produz eletricidade, para os cabos. */
    REACTOR(5_000_000.0, 800.0, 0, 1.0, 0.0, 0.0);

    /** Parte do combustivel que vira calor no proprio motor; o resto sai pelo escape. */
    private static final double HEAT_SHARE = 0.25;

    private final double watts;
    private final double massKg;
    private final int tank;
    private final double efficiency;
    private final double idle;
    private final double airCooling;
    /** Nulo nos motores a carvao. */
    private final MotorDesign motor;
    /** Empuxo parado (N); zero nos que giram um eixo. */
    private final double thrust;

    EngineSize(double watts, double massKg, int tank, double efficiency, double idle, double airCooling) {
        this(watts, massKg, tank, efficiency, idle, airCooling, null, 0.0);
    }

    EngineSize(double watts, double massKg, int tank, double efficiency, double idle, double airCooling, double thrust) {
        this(watts, massKg, tank, efficiency, idle, airCooling, null, thrust);
    }

    /** Num veiculo o motor eletrico da o dobro que parado, e gasta 1% so para ficar ligado. */
    EngineSize(MotorDesign motor, double massKg) {
        this(2.0 * motor.casing().watts(), massKg, 0, motor.rotor().efficiency(), 0.01, 0.0, motor, 0.0);
    }

    EngineSize(double watts, double massKg, int tank, double efficiency, double idle, double airCooling, MotorDesign motor, double thrust) {
        this.watts = watts;
        this.massKg = massKg;
        this.tank = tank;
        this.efficiency = efficiency;
        this.idle = idle;
        this.airCooling = airCooling;
        this.motor = motor;
        this.thrust = thrust;
    }

    public double watts() {
        return watts;
    }

    public static EngineSize of(MotorDesign motor) {
        for (EngineSize s : values()) {
            if (motor.equals(s.motor)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Motor sem tamanho de veiculo: " + motor);
    }

    /** A jato. */
    public boolean jet() {
        return thrust > 0.0 && tank > 0;
    }

    /** Propulsor de plasma. */
    public boolean plasma() {
        return thrust > 0.0 && tank == 0;
    }

    /** Tensao em que os cabos o alimentam (V): os de plasma pedem um barramento de alta tensao. */
    public double volts() {
        return motor == null ? 48_000.0 : 480.0;
    }

    /** Empuxo parado (N). */
    public double thrust() {
        return thrust;
    }

    /** Gasta das baterias, e nao de um tanque. */
    public boolean electric() {
        return tank == 0;
    }

    /** Forca na arrancada, em relacao a um motor comum da mesma potencia. */
    double grip() {
        return motor == null ? 1.0 : motor.rotor().grip();
    }

    public double massKg() {
        return massKg;
    }

    /** Parte da energia do carvao que chega ao eixo. */
    public double efficiency() {
        return efficiency;
    }

    /** Combustivel, ou eletricidade, gasto por segundo (W). @param load parte da potencia em uso, de 0 a 1; em zero, so se mantem girando */
    public double fuelWatts(double load) {
        return watts * (idle + load) / efficiency;
    }

    /** Verdadeiro nos montados por pecas: esquentam e se gastam. Os prontos sao fechados e nao pedem cuidado. */
    public boolean needsCare() {
        return airCooling > 0.0;
    }

    /** Calor que o motor perde sozinho por grau acima do ar (W/K). */
    double airCooling() {
        return airCooling;
    }

    /** Calor que fica no motor (W). */
    public double heatWatts(double load) {
        return HEAT_SHARE * fuelWatts(load);
    }

    /** Quantos carvoes cabem. */
    public int tank() {
        return tank;
    }
}
