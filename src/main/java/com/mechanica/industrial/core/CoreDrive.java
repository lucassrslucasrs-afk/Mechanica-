package com.mechanica.industrial.core;

/**
 * Instabilidade dos nucleos de fluxo e de eter: sobe quando faltam estabilizadores e o nucleo esta ligado, desce quando
 * sobram ou ele esta parado. Em 100% o controle de seguranca desliga o nucleo por 30 s. Nada explode: e um sistema
 * ficticio, e o desligamento so custa o tempo parado.
 */
public final class CoreDrive {
    /** Quanto a instabilidade sobe por segundo para cada estabilizador que falta. */
    public static final double RISE_PER_MISSING = 0.04;
    public static final double DECAY = 0.10;
    public static final double SCRAM_SECONDS = 30.0;

    private double instability;
    private double scramLeft;

    public double instability() {
        return instability;
    }

    public boolean scrammed() {
        return scramLeft > 0.0;
    }

    public void restore(double savedInstability, double savedScram) {
        instability = Math.clamp(savedInstability, 0.0, 1.0);
        scramLeft = Math.max(0.0, savedScram);
    }

    public double scramLeft() {
        return scramLeft;
    }

    /**
     * @param running verdadeiro se o nucleo esta entregando forca neste passo
     * @param level nivel de potencia: menos potencia, menos instabilidade
     */
    public void update(CoreLayout l, boolean running, double level, double seconds) {
        if (scramLeft > 0.0) {
            scramLeft = Math.max(0.0, scramLeft - seconds);
            instability = Math.max(0.0, instability - DECAY * seconds);
            return;
        }
        if (l.kind() == null || !l.kind().unstable() || !running) {
            instability = Math.max(0.0, instability - DECAY * seconds);
            return;
        }
        double missing = CorePerformance.stabilizersNeeded(l) * Math.clamp(level, 0.0, 1.0) - l.count(CorePart.STABILIZER);
        instability = missing > 0.0 ? instability + RISE_PER_MISSING * missing * seconds : Math.max(0.0, instability - DECAY * seconds);
        if (instability >= 1.0) {
            instability = 1.0;
            scramLeft = SCRAM_SECONDS;
        }
    }
}
