package com.mechanica.physics.power;

/**
 * Um estagio de transmissao (engrenagem, polia, redutor) com razao e eficiencia.
 *
 * <p>{@code ratio = omega_entrada / omega_saida}; razao negativa inverte o sentido. Sentido normal de
 * fluxo (potencia entra pela entrada): {@code P_saida = eficiencia x P_entrada}, {@code T_saida = T_entrada x ratio x eficiencia}.
 * Fluxo reverso (a carga acelera a entrada; P_entrada < 0): {@code P_saida = P_entrada / eficiencia}, i.e.
 * perde-se energia nos dois sentidos.
 */
public record Transmission(double ratio, double efficiency) {
    /** Torque e velocidade na saida. */
    public record Output(double torque, double omega) {}

    public Transmission {
        if (!Double.isFinite(ratio) || ratio == 0.0) {
            throw new IllegalArgumentException("ratio deve ser finito e diferente de zero: " + ratio);
        }
        if (!(efficiency > 0.0 && efficiency <= 1.0)) {
            throw new IllegalArgumentException("efficiency fora de (0, 1]: " + efficiency);
        }
    }

    public Output apply(double torqueIn, double omegaIn) {
        if (!Double.isFinite(torqueIn) || !Double.isFinite(omegaIn)) {
            throw new IllegalArgumentException("torque e omega devem ser finitos");
        }
        double omegaOut = omegaIn / ratio;
        double powerIn = torqueIn * omegaIn;
        double torqueOut = powerIn >= 0.0 ? torqueIn * ratio * efficiency : torqueIn * ratio / efficiency;
        return new Output(torqueOut, omegaOut);
    }

    /** Potencia perdida (W, >= 0) para a potencia de entrada dada (positiva ou negativa). */
    public double lossWatts(double powerInWatts) {
        return powerInWatts >= 0.0 ? powerInWatts * (1.0 - efficiency) : -powerInWatts * (1.0 / efficiency - 1.0);
    }
}
