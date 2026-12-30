package com.mechanica.structures.vehicle;

/** O que gira no ar ou na agua e empurra: helice pronta ({@link PropellerSize}) ou rotor de pas avulsas ({@link RotorSpec}). */
public interface Rotor {
    /** De ponta a ponta das pas (m). */
    double diameterMeters();

    /** O que as pas aguentam (W). */
    double maxWatts();

    double massKg();

    /** So empurra dentro d'agua. */
    boolean marine();

    /**
     * Um rotor so, girando para um lado: o motor torce o veiculo para o outro, e alguem precisa segurar (rotor de cauda,
     * outro rotor girando ao contrario). Falso nas helices prontas, que tem dois pares de pas contrarios.
     */
    default boolean single() {
        return false;
    }
}
