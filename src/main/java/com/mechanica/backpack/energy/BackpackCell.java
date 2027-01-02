package com.mechanica.backpack.energy;

/**
 * As baterias da mochila. Cada uma tem capacidade (J), limite de fornecimento (W), velocidade de recarga (W), rendimento de
 * carga, peso e a geracao minima da mochila que aguenta o controlador dela. A auxiliar nao e uma geracao: e o modulo de
 * reserva com celula propria, gerenciado a parte.
 *
 * <p>Balanceamento: cada geracao tem ~3x a energia da anterior com peso parecido (a densidade e o que evolui), como chumbo-acido
 * (~30 Wh/kg), niquel, litio, litio de alta densidade e a quantica "experimental". A primitiva alimenta a lanterna media por
 * ~6 horas de jogo; a quantica segura propulsao (modulo 3) por minutos.
 */
public enum BackpackCell {
    PRIMITIVE(180_000.0, 120.0, 60.0, 0.80, 5.0, 2),
    INDUSTRIAL(600_000.0, 400.0, 200.0, 0.85, 6.0, 2),
    ADVANCED(1_500_000.0, 1_000.0, 500.0, 0.90, 5.0, 3),
    HIGH_DENSITY(4_000_000.0, 2_500.0, 1_200.0, 0.93, 5.0, 4),
    QUANTUM(12_000_000.0, 6_000.0, 3_000.0, 0.97, 4.0, 5),
    /** Bateria auxiliar: reserva que so entra quando as outras acabam e recarrega das outras quando sobra. */
    AUXILIARY(400_000.0, 300.0, 150.0, 0.95, 3.0, 2);

    private final double capacity;
    private final double maxOutput;
    private final double maxCharge;
    private final double efficiency;
    private final double massKg;
    private final int minGeneration;

    BackpackCell(double capacity, double maxOutput, double maxCharge, double efficiency, double massKg, int minGeneration) {
        this.capacity = capacity;
        this.maxOutput = maxOutput;
        this.maxCharge = maxCharge;
        this.efficiency = efficiency;
        this.massKg = massKg;
        this.minGeneration = minGeneration;
    }

    public double capacity() {
        return capacity;
    }

    public double maxOutput() {
        return maxOutput;
    }

    public double maxCharge() {
        return maxCharge;
    }

    public double efficiency() {
        return efficiency;
    }

    public double massKg() {
        return massKg;
    }

    public int minGeneration() {
        return minGeneration;
    }

    public boolean auxiliary() {
        return this == AUXILIARY;
    }

    public String id() {
        return this == AUXILIARY ? "backpack_aux_battery" : "backpack_battery_" + name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Carga depois de receber {@code watts} por {@code dt} s na entrada: limitada pela velocidade de recarga e pela capacidade,
     * com o rendimento de carga.
     */
    public double charged(double charge, double watts, double dt) {
        if (!(watts > 0.0) || !(dt > 0.0)) {
            return charge;
        }
        double in = Math.min(watts, maxCharge) * dt * efficiency;
        return Math.min(capacity, charge + in);
    }

    /** Potencia que a bateria ainda aceita na entrada (W), para o carregador pedir so o que precisa. */
    public double wants(double charge, double dt) {
        double room = capacity - charge;
        return room <= 0.0 ? 0.0 : Math.min(maxCharge, room / (efficiency * dt));
    }
}
