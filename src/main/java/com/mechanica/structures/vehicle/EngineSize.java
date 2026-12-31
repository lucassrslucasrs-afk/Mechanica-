package com.mechanica.structures.vehicle;

import com.mechanica.electrical.motor.MotorDesign;

/**
 * Tamanhos de motor de veiculo, do mais fraco ao mais forte. Todos giram na mesma faixa; o que muda e a forca e o quanto gastam. Dos
 * prontos, o maior aproveita menos do carvao; dos montados por pecas, aproveita mais, mas esquenta.
 */
public final class EngineSize implements PartSpec, Comparable<EngineSize> {
    public static final EngineSize COMPACT = new EngineSize("COMPACT", 0, 100_000.0, 60.0, 128, 0.18, 0.04, 0.0);
    /** Montado por pecas, dois cilindros: o ar basta para esfria-lo. */
    public static final EngineSize ASSEMBLED = new EngineSize("ASSEMBLED", 1, 120_000.0, 90.0, 160, 0.22, 0.04, 1_900.0);
    public static final EngineSize STANDARD = new EngineSize("STANDARD", 2, 300_000.0, 150.0, 256, 0.15, 0.05, 0.0);
    /** Montado por pecas, quatro cilindros em V: na forca maxima pede dois radiadores. */
    public static final EngineSize V_BLOCK = new EngineSize("V_BLOCK", 3, 400_000.0, 260.0, 384, 0.24, 0.04, 1_700.0);
    public static final EngineSize HEAVY = new EngineSize("HEAVY", 4, 900_000.0, 380.0, 640, 0.13, 0.06, 0.0);
    /** Montado por pecas, oito cilindros: pede dois radiadores industriais. */
    public static final EngineSize INDUSTRIAL = new EngineSize("INDUSTRIAL", 5, 1_200_000.0, 700.0, 896, 0.26, 0.04, 3_500.0);
    /** Motor naval: grande, lento e economico; o trocador de calor com a agua do mar o esfria sem radiador. */
    public static final EngineSize MARINE = new EngineSize("MARINE", 6, 1_500_000.0, 1_100.0, 1_024, 0.30, 0.04, 400_000.0);
    /** Eletricos montados por pecas: sem tanque, com o rotor de cobre ou de imas. */
    public static final EngineSize ELECTRIC_COPPER = new EngineSize("ELECTRIC_COPPER", 7, new MotorDesign(MotorDesign.Casing.COMPACT, MotorDesign.Rotor.COPPER), 90.0);
    public static final EngineSize ELECTRIC_MAGNET = new EngineSize("ELECTRIC_MAGNET", 8, new MotorDesign(MotorDesign.Casing.COMPACT, MotorDesign.Rotor.MAGNET), 90.0);
    public static final EngineSize LARGE_ELECTRIC_COPPER = new EngineSize("LARGE_ELECTRIC_COPPER", 9, new MotorDesign(MotorDesign.Casing.INDUSTRIAL, MotorDesign.Rotor.COPPER), 360.0);
    public static final EngineSize LARGE_ELECTRIC_MAGNET = new EngineSize("LARGE_ELECTRIC_MAGNET", 10, new MotorDesign(MotorDesign.Casing.INDUSTRIAL, MotorDesign.Rotor.MAGNET), 360.0);
    /** A jato, montados por pecas: empurram sozinhos, sem eixo nem helice, e o vento os esfria. */
    public static final EngineSize JET = new EngineSize("JET", 11, 3_000_000.0, 420.0, 1_024, 0.30, 0.10, 40_000.0, 15_000.0);
    public static final EngineSize TURBOFAN = new EngineSize("TURBOFAN", 12, 9_000_000.0, 1_500.0, 2_560, 0.36, 0.08, 100_000.0, 60_000.0);
    /** Propulsores de plasma: eletricos, empurram para um lado, tambem sem ar. */
    public static final EngineSize THRUSTER = new EngineSize("THRUSTER", 13, 600_000.0, 180.0, 0, 0.90, 0.005, 0.0, 30_000.0);
    public static final EngineSize LARGE_THRUSTER = new EngineSize("LARGE_THRUSTER", 14, 6_000_000.0, 1_600.0, 0, 0.92, 0.005, 0.0, 300_000.0);
    /** Reator de plasma: so produz eletricidade, para os cabos. */
    public static final EngineSize REACTOR = new EngineSize("REACTOR", 15, 5_000_000.0, 800.0, 0, 1.0, 0.0, 0.0);

    private static final java.util.List<EngineSize> VALUES = java.util.List.of(COMPACT, ASSEMBLED, STANDARD, V_BLOCK, HEAVY, INDUSTRIAL, MARINE, ELECTRIC_COPPER, ELECTRIC_MAGNET, LARGE_ELECTRIC_COPPER, LARGE_ELECTRIC_MAGNET, JET, TURBOFAN, THRUSTER, LARGE_THRUSTER, REACTOR);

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
    private final String name;
    private final int ordinal;
    /** De que familia de motor montado bloco a bloco veio; nulo nos tamanhos de sempre. */
    private final Built built;
    /** Empuxo parado (N); zero nos que giram um eixo. */
    private final double thrust;

    private EngineSize(String name, int ordinal, double watts, double massKg, int tank, double efficiency, double idle, double airCooling) {
        this(name, ordinal, watts, massKg, tank, efficiency, idle, airCooling, null, 0.0, null);
    }

    private EngineSize(String name, int ordinal, double watts, double massKg, int tank, double efficiency, double idle, double airCooling, double thrust) {
        this(name, ordinal, watts, massKg, tank, efficiency, idle, airCooling, null, thrust, null);
    }

    /** Num veiculo o motor eletrico da o dobro que parado, e gasta 1% so para ficar ligado. */
    private EngineSize(String name, int ordinal, MotorDesign motor, double massKg) {
        this(name, ordinal, 2.0 * motor.casing().watts(), massKg, 0, motor.rotor().efficiency(), 0.01, 0.0, motor, 0.0, null);
    }

    private EngineSize(String name, int ordinal, double watts, double massKg, int tank, double efficiency, double idle, double airCooling, MotorDesign motor, double thrust,
            Built built) {
        this.name = name;
        this.ordinal = ordinal;
        this.built = built;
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
        for (EngineSize s : VALUES) {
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
        return motor == null && built != Built.ELECTRIC ? 48_000.0 : 480.0;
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

    /** O mesmo, para quem grava o motor fora deste pacote (W/K). */
    public double airCoolingWatts() {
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

    /** Familias de motor montado bloco a bloco que tambem funcionam num veiculo. */
    public enum Built { COMBUSTION, ELECTRIC, STEAM, GAS, CORE }

    /**
     * Um motor montado bloco a bloco, com as medidas que ele mesmo calculou pelas pecas.
     *
     * @param watts potencia no eixo (W)
     * @param massKg peso de todas as pecas
     * @param efficiency parte do combustivel, ou da eletricidade, que chega ao eixo
     * @param airCooling calor que perde sozinho por grau (W/K); zero se nao esquenta
     */
    public static EngineSize built(Built family, double watts, double massKg, double efficiency, double airCooling) {
        boolean electric = family == Built.ELECTRIC;
        int tank = electric ? 0 : (int) Math.clamp(watts / 1_000.0, 64.0, 2_048.0);
        return new EngineSize("BUILT_" + family.name(), -1, Math.max(1.0, watts), Math.max(1.0, massKg), tank, Math.clamp(efficiency, 0.01, 1.0),
                electric ? 0.01 : 0.04, Math.max(0.0, airCooling), null, 0.0, family);
    }

    /** O motor eletrico por pecas, nos eletricos; nulo nos outros. */
    public MotorDesign motor() {
        return motor;
    }

    /** Familia do motor montado; nulo nos tamanhos de sempre. */
    public Built builtFamily() {
        return built;
    }

    /** Todos os tamanhos de sempre, do mais fraco ao mais forte (os montados bloco a bloco ficam de fora). */
    public static EngineSize[] values() {
        return VALUES.toArray(new EngineSize[0]);
    }

    public String name() {
        return name;
    }

    /** Posicao entre os tamanhos de sempre; -1 nos montados bloco a bloco. */
    public int ordinal() {
        return ordinal;
    }

    @Override
    public String toString() {
        return built == null ? name : name + "[" + Math.round(watts / 1000.0) + " kW]";
    }

    /** Do mais fraco ao mais forte. */
    @Override
    public int compareTo(EngineSize other) {
        int byPower = Double.compare(watts, other.watts);
        return byPower != 0 ? byPower : Integer.compare(ordinal, other.ordinal);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof EngineSize e && built != null && built == e.built && watts == e.watts && massKg == e.massKg && tank == e.tank && efficiency == e.efficiency
                && idle == e.idle && airCooling == e.airCooling;
    }

    @Override
    public int hashCode() {
        return built == null ? ordinal : java.util.Objects.hash(built, watts, massKg, tank, efficiency, idle, airCooling);
    }
}
