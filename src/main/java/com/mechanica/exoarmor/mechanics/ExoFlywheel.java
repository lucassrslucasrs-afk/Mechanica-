package com.mechanica.exoarmor.mechanics;

/**
 * Volante de aco nas costas do peitoral: guarda energia mecanica carregada por um eixo do mod e solta para os atuadores sem
 * passar pela bateria. Um disco de aco de 2 kg e 8 cm de raio a 30 000 rpm guarda ~30 kJ (E = ½ I ω²); a MK-I leva dois em
 * sentidos opostos (para nao virar um giroscopio), ~60 kJ. Os mancais perdem ~0,2% por segundo, como volantes sem vacuo.
 */
public final class ExoFlywheel {
    private ExoFlywheel() {}

    public static final double CAPACITY = 60_000.0;
    public static final double LOSS_PER_SECOND = 0.002;
    /** Potencia maxima que o carregador passa para o volante (W): ~30 s do vazio ao cheio. */
    public static final double MAX_CHARGE = 2_000.0;
    /** Rendimento da embreagem do carregador. */
    public static final double CHARGE_EFFICIENCY = 0.90;

    /** Energia depois de um tempo parado (J). */
    public static double coast(double joules, double dt) {
        return Math.max(0.0, joules * Math.exp(-LOSS_PER_SECOND * dt));
    }

    /** Potencia que o carregador pede ao eixo para encher o que falta neste passo (W). */
    public static double chargeWatts(double joules, double dt) {
        double room = Math.max(0.0, CAPACITY - joules);
        return Math.min(MAX_CHARGE, room / (CHARGE_EFFICIENCY * dt));
    }

    /** Energia que entra no volante com essa potencia do eixo (J). */
    public static double charged(double joules, double shaftWatts, double dt) {
        return Math.min(CAPACITY, joules + Math.max(0.0, shaftWatts) * CHARGE_EFFICIENCY * dt);
    }
}
