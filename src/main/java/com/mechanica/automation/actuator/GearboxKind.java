package com.mechanica.automation.actuator;

import java.util.List;
import java.util.Locale;

/** Caixas de marchas. As relacoes sao a rotacao da saida dividida pela da entrada, da marcha mais forte para a mais rapida. */
public enum GearboxKind {
    /** O variador. */
    COMMON(List.of(0.35, 0.6, 1.0, 1.7, 2.8), 0.95, Double.POSITIVE_INFINITY, 0.3, 60, true),
    HEAVY(List.of(0.18, 0.3, 0.5, 0.8, 1.25, 2.0, 3.2), 0.97, Double.POSITIVE_INFINITY, 0.3, 180, true),
    /** So o piloto troca; a que menos perde forca, e com uma embreagem na linha engata depressa. */
    MANUAL(List.of(0.3, 0.5, 0.8, 1.2, 1.8, 2.6), 0.985, 12_000, 0.25, 55, false),
    /** Troca quase sem soltar a forca, mas o oleo dela esquenta: perde um pouco sempre. */
    AUTOMATIC(List.of(0.3, 0.48, 0.75, 1.15, 1.75, 2.6), 0.91, 10_000, 0.05, 85, true),
    /** Marchas bem juntas: o motor fica sempre perto da forca toda. */
    MULTI(List.of(0.12, 0.165, 0.225, 0.31, 0.42, 0.57, 0.78, 1.07, 1.45, 2.0, 2.7, 3.7), 0.96, 35_000, 0.2, 240, true),
    /** Poucas marchas, todas muito fortes. */
    INDUSTRIAL(List.of(0.06, 0.12, 0.25, 0.5), 0.97, 90_000, 0.5, 420, true);

    /** Sem embreagem, os dentes raspam ate engatar: a troca na mao demora mais (s). */
    public static final double GRINDING_SECONDS = 0.9;

    private final List<Double> ratios;
    private final double efficiency;
    private final double inputNm;
    private final double shiftSeconds;
    private final double massKg;
    private final boolean automatic;

    GearboxKind(List<Double> ratios, double efficiency, double inputNm, double shiftSeconds, double massKg, boolean automatic) {
        this.ratios = ratios;
        this.efficiency = efficiency;
        this.inputNm = inputNm;
        this.shiftSeconds = shiftSeconds;
        this.massKg = massKg;
        this.automatic = automatic;
    }

    /** Nome do bloco. */
    public String id() {
        return switch (this) {
            case COMMON -> "speed_controller";
            case HEAVY, MANUAL, AUTOMATIC -> name().toLowerCase(Locale.ROOT) + "_gearbox";
            case MULTI -> "multi_gearbox";
            case INDUSTRIAL -> "industrial_transmission";
        };
    }

    public List<Double> ratios() {
        return ratios;
    }

    public double efficiency() {
        return efficiency;
    }

    /** Torque que ela aguenta na entrada (N m); acima disso as embreagens dela patinam. */
    public double inputNm() {
        return inputNm;
    }

    /** Tempo sem forca enquanto a marcha entra (s). */
    public double shiftSeconds() {
        return shiftSeconds;
    }

    public double massKg() {
        return massKg;
    }

    /** Sabe trocar sozinha num veiculo. */
    public boolean automatic() {
        return automatic;
    }

    /** Numa fabrica, as duas primeiras seguem {@link SpeedRatio}; as outras tem so as marchas delas. */
    public boolean stepless() {
        return this == COMMON || this == HEAVY;
    }

    /** A marcha mais perto de girar igual a entrada. */
    public int direct() {
        int best = 0;
        for (int i = 1; i < ratios.size(); i++) {
            best = Math.abs(Math.log(ratios.get(i))) < Math.abs(Math.log(ratios.get(best))) ? i : best;
        }
        return best;
    }
}
