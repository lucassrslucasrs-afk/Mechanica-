package com.mechanica.thermal.grid;

/** Corpo quente de uma maquina, visto por um condutor encostado nela. */
public interface HeatPort {
    double kelvin();

    /** Capacidade termica (J/K). */
    double heatCapacity();

    /** Falso se nao quer mais calor agora; ainda pode ceder. */
    boolean wantsHeat();

    /** Recebe calor, ou cede se negativo (J). */
    void addHeat(double joules);
}
