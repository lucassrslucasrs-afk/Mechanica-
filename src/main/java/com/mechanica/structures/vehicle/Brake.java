package com.mechanica.structures.vehicle;

import java.util.Locale;

/**
 * Freios. Cada um segura ate certa forca na roda, esquenta com a energia que tira do veiculo e, quente demais, perde forca. A ordem nao
 * muda: ela esta guardada nos blocos.
 */
public enum Brake {
    /** Cabos e alavancas: simples e barato. */
    MECHANICAL(5000, 9_000, 45, 5, 300, 600, 80.0e6),
    /** Leve e aberto ao vento: esfria depressa. */
    DISC(7000, 10_000, 90, 25, 450, 800, 150.0e6),
    /** Fechado: guarda muito calor, mas demora a perde-lo. */
    DRUM(14_000, 28_000, 60, 6, 350, 650, 400.0e6),
    /** Oleo sob pressao, com ajuda do motor: desligado, sobra pouco. */
    HYDRAULIC(26_000, 24_000, 120, 25, 450, 800, 400.0e6),
    INDUSTRIAL(60_000, 110_000, 350, 40, 500, 900, 3.0e9),
    /** De estacionamento: fica ao lado de outro, e uma tecla o prende. */
    PARKING(25_000, 20_000, 60, 6, 350, 650, 100.0e6);

    /** A partir daqui o painel avisa. */
    public static final double WORN = 0.8;
    /** Abaixo desta parte da forca, por causa do calor, o painel avisa. */
    static final double FADED = 0.85;
    private static final double GRAVITY = 9.80665;
    /** Sobra isto quente demais, gasto de todo e, no hidraulico, com o motor desligado. */
    private static final double HOT_LEFT = 0.3;
    private static final double WORN_LEFT = 0.4;
    private static final double UNASSISTED = 0.4;
    // o que vem no cubo de toda roda: basta para veiculos leves, nao se gasta, mas esquenta depressa
    private static final double[] HUB_KG = {3500, 8000, 18_000};
    private static final double[] HUB_HEAT = {4000, 9000, 20_000};
    private static final double HUB_COOLING = 40.0;
    private static final double HUB_FADES = 250.0;
    private static final double HUB_ENDS = 450.0;

    private final double ratedKg;
    private final double heatCapacity;
    private final double cooling;
    private final double windCooling;
    private final double fades;
    private final double ends;
    private final double lifeJoules;

    /**
     * @param ratedKg peso por roda que ele para com forca de sobra
     * @param heatCapacity J por grau
     * @param cooling W por grau, parado
     * @param windCooling W por grau, para cada m/s
     * @param fades graus acima do ar em que comeca a perder forca
     * @param ends graus em que ja perdeu tudo que perde
     */
    Brake(double ratedKg, double heatCapacity, double cooling, double windCooling, double fades, double ends, double lifeJoules) {
        this.ratedKg = ratedKg;
        this.heatCapacity = heatCapacity;
        this.cooling = cooling;
        this.windCooling = windCooling;
        this.fades = fades;
        this.ends = ends;
        this.lifeJoules = lifeJoules;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_brake";
    }

    public double ratedKg() {
        return ratedKg;
    }

    /** Graus em que comeca a perder forca. */
    public double fadesAt() {
        return fades;
    }

    /** Precisa do motor ligado. */
    public boolean assisted() {
        return this == HYDRAULIC;
    }

    private static int hub(Tire tire) {
        return Math.min(HUB_KG.length, tire.diameter()) - 1;
    }

    private static double left(double heat, double from, double to) {
        return 1.0 - (1.0 - HOT_LEFT) * Math.clamp((heat - from) / (to - from), 0.0, 1.0);
    }

    /** Parte da forca que o calor deixa. @param brake nulo = o do cubo */
    static double fade(Brake brake, double heat) {
        return brake == null ? left(heat, HUB_FADES, HUB_ENDS) : left(heat, brake.fades, brake.ends);
    }

    /** Forca que ele faz no chao (N). @param brake nulo = o do cubo */
    static double newtons(Brake brake, Tire tire, double heat, double wear, boolean running) {
        if (brake == null) {
            return HUB_KG[hub(tire)] * GRAVITY * fade(null, heat);
        }
        return brake.ratedKg * GRAVITY * fade(brake, heat) * (1.0 - (1.0 - WORN_LEFT) * wear) * (brake.assisted() && !running ? UNASSISTED : 1.0);
    }

    /** Temperatura depois de tirar esta energia do veiculo, em graus acima do ar. */
    static double heat(Brake brake, Tire tire, double heat, double joules, double speed, double seconds) {
        double capacity = brake == null ? HUB_HEAT[hub(tire)] : brake.heatCapacity;
        double loses = brake == null ? HUB_COOLING * tire.diameter() : brake.cooling + brake.windCooling * speed;
        return (heat + joules / capacity) * Math.exp(-loses * seconds / capacity);
    }

    /** Quanto o calor esta perto do fim: 1 = perdeu tudo que perde. */
    static double strain(Brake brake, double heat) {
        return heat / (brake == null ? HUB_ENDS : brake.ends);
    }

    /** O do cubo nao se gasta. */
    static double wear(Brake brake, double joules) {
        return brake == null ? 0.0 : joules / brake.lifeJoules;
    }
}
