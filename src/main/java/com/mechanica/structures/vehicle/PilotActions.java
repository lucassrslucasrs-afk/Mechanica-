package com.mechanica.structures.vehicle;

/**
 * O que o piloto apertou uma vez, ao contrario de {@link PilotKeys}, que ele segura.
 *
 * @param engine liga ou desliga o motor
 * @param shift 1 sobe a marcha, -1 desce
 * @param clutch solta ou prende a embreagem
 * @param lights acende ou apaga os farois
 * @param horn toca a buzina
 * @param gear recolhe ou baixa o trem de pouso
 * @param flaps passa os flapes para a posicao seguinte
 * @param autopilot liga ou desliga o piloto automatico
 * @param ride passa a suspensao a ar para a altura seguinte
 * @param lock prende ou solta os diferenciais
 * @param park puxa ou solta o freio de estacionamento
 * @param dump esvazia as cacambas
 */
public record PilotActions(boolean engine, int shift, boolean clutch, boolean lights, boolean horn, boolean gear, boolean flaps, boolean autopilot, boolean ride, boolean lock, boolean park, boolean dump) {
    public static final PilotActions NONE = new PilotActions(false, 0, false);

    /** Vem da rede: qualquer valor vira -1, 0 ou 1. */
    public PilotActions {
        shift = Integer.signum(shift);
    }

    public PilotActions(boolean engine, int shift, boolean clutch) {
        this(engine, shift, clutch, false, false);
    }

    public PilotActions(boolean engine, int shift, boolean clutch, boolean lights, boolean horn) {
        this(engine, shift, clutch, lights, horn, false, false, false, false, false, false, false);
    }
}
