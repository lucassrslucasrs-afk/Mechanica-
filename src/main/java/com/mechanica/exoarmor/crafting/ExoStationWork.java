package com.mechanica.exoarmor.crafting;

/**
 * Andamento de uma etapa: o material ja foi tirado ({@code fed}) e a energia que o eixo deu ate agora. Sem material a etapa
 * espera; sem rotacao ela nao anda.
 */
public record ExoStationWork(int stage, double energy, boolean fed) {
    public static final ExoStationWork START = new ExoStationWork(0, 0.0, false);

    public ExoStationWork feed() {
        return new ExoStationWork(stage, energy, true);
    }

    /** Soma a energia; ao completar a etapa, passa para a proxima ainda sem material. */
    public ExoStationWork add(double joules, double stageEnergy) {
        if (!fed) {
            return this;
        }
        double e = energy + Math.max(0.0, joules);
        return e >= stageEnergy ? new ExoStationWork(stage + 1, 0.0, false) : new ExoStationWork(stage, e, true);
    }

    public boolean finished(int stages) {
        return stage >= stages;
    }

    public double progress(double stageEnergy) {
        return stageEnergy <= 0.0 ? 0.0 : Math.min(1.0, energy / stageEnergy);
    }
}
