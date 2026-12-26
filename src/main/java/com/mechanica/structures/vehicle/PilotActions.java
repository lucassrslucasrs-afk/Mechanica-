package com.mechanica.structures.vehicle;

/**
 * O que o piloto apertou uma vez, ao contrario de {@link PilotKeys}, que ele segura.
 *
 * @param engine liga ou desliga o motor
 * @param shift 1 sobe a marcha, -1 desce
 * @param clutch solta ou prende a embreagem
 * @param lights acende ou apaga os farois
 * @param horn toca a buzina
 */
public record PilotActions(boolean engine, int shift, boolean clutch, boolean lights, boolean horn) {
    public static final PilotActions NONE = new PilotActions(false, 0, false);

    /** Vem da rede: qualquer valor vira -1, 0 ou 1. */
    public PilotActions {
        shift = Integer.signum(shift);
    }

    public PilotActions(boolean engine, int shift, boolean clutch) {
        this(engine, shift, clutch, false, false);
    }
}
