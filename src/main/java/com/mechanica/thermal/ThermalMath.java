package com.mechanica.thermal;

import java.util.OptionalDouble;

/**
 * Solucao EXATA de {@code C dT/dt = P - h (T - T_amb)} para potencia e ambiente constantes:
 * {@code T(t) = T_inf + (T0 - T_inf) e^(-h t / C)}, com {@code T_inf = T_amb + P/h}; se h = 0,
 * {@code T(t) = T0 + P t / C}. Nao ha erro de integracao nem limite de passo, o que permite atualizar um
 * corpo somente quando algo muda.
 */
public final class ThermalMath {
    private ThermalMath() {}

    /** Temperatura de regime; infinita se o corpo e isolado e recebe calor; T0 nao participa. */
    public static double steadyTemperature(ThermalSpec spec, double ambientKelvin, double heatWatts) {
        if (spec.ambientConductanceWPerK() == 0.0) {
            return heatWatts > 0.0 ? Double.POSITIVE_INFINITY : Double.NaN;
        }
        return ambientKelvin + heatWatts / spec.ambientConductanceWPerK();
    }

    public static double temperatureAfter(ThermalSpec spec, double startKelvin, double ambientKelvin,
                                          double heatWatts, double seconds) {
        double h = spec.ambientConductanceWPerK();
        if (h == 0.0) {
            return startKelvin + heatWatts * seconds / spec.heatCapacityJPerK();
        }
        double steady = ambientKelvin + heatWatts / h;
        return steady + (startKelvin - steady) * Math.exp(-h * seconds / spec.heatCapacityJPerK());
    }

    /**
     * Segundos ate a temperatura chegar a {@code targetKelvin} partindo de {@code startKelvin}; vazio se nunca
     * chega (o alvo esta fora do intervalo aberto entre o inicio e o regime, ou e o proprio regime).
     */
    public static OptionalDouble timeToReach(ThermalSpec spec, double startKelvin, double ambientKelvin,
                                             double heatWatts, double targetKelvin) {
        double h = spec.ambientConductanceWPerK();
        if (targetKelvin == startKelvin) {
            return OptionalDouble.empty();
        }
        if (h == 0.0) {
            if (heatWatts <= 0.0 || targetKelvin < startKelvin) {
                return OptionalDouble.empty();
            }
            return OptionalDouble.of((targetKelvin - startKelvin) * spec.heatCapacityJPerK() / heatWatts);
        }
        double steady = ambientKelvin + heatWatts / h;
        double ratio = (targetKelvin - steady) / (startKelvin - steady);
        if (!(ratio > 0.0 && ratio < 1.0)) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(-spec.heatCapacityJPerK() / h * Math.log(ratio));
    }

    /** Temperatura de equilibrio de corpos postos em contato e isolados do ambiente: sum(C T) / sum(C). */
    public static double equilibriumTemperature(double[] capacitiesJPerK, double[] temperaturesKelvin) {
        if (capacitiesJPerK.length != temperaturesKelvin.length || capacitiesJPerK.length == 0) {
            throw new IllegalArgumentException("Vetores vazios ou de tamanhos diferentes");
        }
        double energy = 0.0;
        double capacity = 0.0;
        for (int i = 0; i < capacitiesJPerK.length; i++) {
            if (!(capacitiesJPerK[i] > 0.0) || !(temperaturesKelvin[i] > 0.0)
                    || !Double.isFinite(capacitiesJPerK[i] * temperaturesKelvin[i])) {
                throw new IllegalArgumentException("Capacidade e temperatura devem ser > 0");
            }
            energy += capacitiesJPerK[i] * temperaturesKelvin[i];
            capacity += capacitiesJPerK[i];
        }
        return energy / capacity;
    }
}
