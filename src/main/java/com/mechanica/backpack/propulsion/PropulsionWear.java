package com.mechanica.backpack.propulsion;

/**
 * Desgaste dos componentes. Cada modulo tem duas pecas que gastam: caldeira (calor) e valvulas (uso e aberturas da valvula de
 * seguranca); motores (uso) e conectores (corrente perto do limite das baterias); turbina (rotacao e calor acima do limite) e
 * alimentacao (fluxo de combustivel). A toda, continuamente, uma peca vai de 100% a 0 em ~40 min; a sobrecarga gasta cinco
 * vezes mais. Gasto, o modulo perde desempenho (ate metade), mas nunca quebra nem some: a manutencao devolve.
 */
public final class PropulsionWear {
    private PropulsionWear() {}

    /** Por segundo a toda. */
    public static final double RATE = 1.0 / 2400.0;
    public static final double OVERLOAD = 5.0;
    /** Abaixo disto o painel pede manutencao. */
    public static final double SERVICE = 0.15;

    /** Nome das duas pecas de cada modulo (chaves de traducao). */
    public static String[] parts(PropulsionKind kind) {
        return switch (kind) {
            case STEAM -> new String[] {"boiler", "valves"};
            case ELECTRIC -> new String[] {"motors", "connectors"};
            case FUEL -> new String[] {"turbine", "feed"};
            case HYBRID -> new String[] {"turbine", "motors"};
        };
    }

    /** Fracao do empuxo que as pecas ainda dao: inteiro ate 50% de condicao, cai ate metade em 0. */
    public static double health(double a, double b) {
        return Math.min(1.0, 0.5 + Math.min(a, b));
    }

    /**
     * Um passo de desgaste.
     *
     * @param load fracao do empuxo maximo usada
     * @param overloadA a primeira peca esta em sobrecarga (valvula aberta, turbina quente)
     * @param overloadB a segunda peca esta em sobrecarga (corrente perto do limite)
     * @param hot a caldeira esta acima de 100 C (so o vapor)
     * @return {condicao A, condicao B}
     */
    public static double[] step(PropulsionKind kind, double a, double b, double load, boolean hot, boolean overloadA, boolean overloadB, double dt) {
        load = Math.clamp(load, 0.0, 1.0);
        double wa;
        double wb;
        switch (kind) {
            case STEAM -> {
                wa = (hot ? 0.3 : 0.0) + load;       // caldeira: calor, mesmo parada quente
                wb = load * load + (overloadA ? OVERLOAD : 0.0);
            }
            case ELECTRIC -> {
                wa = load;
                wb = load * load + (overloadB ? OVERLOAD : 0.0);
            }
            default -> {
                wa = load * load + (overloadA ? OVERLOAD : 0.0);
                wb = load;
            }
        }
        return new double[] {Math.max(0.0, a - wa * RATE * dt), Math.max(0.0, b - wb * RATE * dt)};
    }

    /** Pecas da manutencao completa na estacao (id, quantidade). */
    public static java.util.List<java.util.Map.Entry<String, Integer>> service(PropulsionKind kind) {
        return switch (kind) {
            case STEAM -> java.util.List.of(java.util.Map.entry("mechanica:valve", 1), java.util.Map.entry("mechanica:copper_plate", 2), java.util.Map.entry("mechanica:steam_pipe", 1));
            case ELECTRIC -> java.util.List.of(java.util.Map.entry("mechanica:copper_wire", 4), java.util.Map.entry("mechanica:bearing", 2));
            case FUEL -> java.util.List.of(java.util.Map.entry("mechanica:bearing", 2), java.util.Map.entry("mechanica:nozzle", 1), java.util.Map.entry("mechanica:steel_plate", 1));
            case HYBRID -> java.util.List.of(java.util.Map.entry("mechanica:bearing", 2), java.util.Map.entry("mechanica:copper_wire", 4), java.util.Map.entry("mechanica:nozzle", 1));
        };
    }

    /** Reparo em campo com uma peca do compartimento de reposicao: +25% na peca pior, ate 85%. */
    public static double[] fieldRepair(double a, double b) {
        if (a <= b) {
            return new double[] {a >= 0.85 ? a : Math.min(0.85, a + 0.25), b};
        }
        return new double[] {a, b >= 0.85 ? b : Math.min(0.85, b + 0.25)};
    }
}
