package com.mechanica.electrical;

/**
 * Carga ligada a um no. Resistiva (R constante) ou de potencia constante (maquinas). Exatamente um tipo.
 *
 * @param resistanceOhms resistencia (> 0) ou 0 se a carga e de potencia constante
 * @param powerWatts potencia exigida (>= 0) ou 0 se a carga e resistiva
 */
public record ElectricalLoad(double resistanceOhms, double powerWatts) {
    public ElectricalLoad {
        boolean resistive = resistanceOhms > 0.0;
        if (!Double.isFinite(resistanceOhms) || !Double.isFinite(powerWatts) || resistanceOhms < 0.0 || powerWatts < 0.0) {
            throw new IllegalArgumentException("Carga invalida: R=" + resistanceOhms + ", P=" + powerWatts);
        }
        if (resistive && powerWatts != 0.0) {
            throw new IllegalArgumentException("Carga deve ser resistiva OU de potencia constante");
        }
    }

    public static ElectricalLoad resistive(double ohms) {
        if (!(ohms > 0.0)) {
            throw new IllegalArgumentException("Resistencia deve ser > 0: " + ohms);
        }
        return new ElectricalLoad(ohms, 0.0);
    }

    public static ElectricalLoad constantPower(double watts) {
        return new ElectricalLoad(0.0, watts);
    }

    public boolean isResistive() {
        return resistanceOhms > 0.0;
    }
}
