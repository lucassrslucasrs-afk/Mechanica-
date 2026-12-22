package com.mechanica.thermal.transfer;

import com.mechanica.materials.PhysicalProperties;
import com.mechanica.physics.Constants;
import java.util.List;

/** Leis de troca de calor em SI. Condutancias em W/K, de modo que o fluxo e {@code G (T_quente - T_frio)}. */
public final class HeatTransferMath {
    /** Abaixo deste numero de Biot a temperatura interna e praticamente uniforme (criterio usual). */
    public static final double LUMPED_BIOT_LIMIT = 0.1;

    private HeatTransferMath() {}

    /** Lei de Fourier em parede plana: G = k A / L. Zero se o material nao conduz. */
    public static double conduction(double conductivityWPerMK, double areaM2, double lengthMeters) {
        requireNonNegative(conductivityWPerMK, "conductivityWPerMK");
        requirePositive(areaM2, "areaM2");
        requirePositive(lengthMeters, "lengthMeters");
        return conductivityWPerMK * areaM2 / lengthMeters;
    }

    /**
     * Condutancia entre os centros de dois corpos encostados: cada um contribui com a distancia do proprio centro
     * a face, em serie. O pior condutor domina.
     */
    public static double betweenBodies(PhysicalProperties a, double centerToFaceA, PhysicalProperties b,
                                       double centerToFaceB, double contactAreaM2) {
        return series(conduction(a.thermalConductivity(), contactAreaM2, centerToFaceA),
                conduction(b.thermalConductivity(), contactAreaM2, centerToFaceB));
    }

    /** Condutancias em serie: 1/G = soma(1/Gi). Zero se alguma for zero; infinitas nao resistem. */
    public static double series(double... conductances) {
        if (conductances.length == 0) {
            throw new IllegalArgumentException("Nenhuma condutancia");
        }
        double resistance = 0.0;
        for (double g : conductances) {
            if (!(g >= 0.0)) {
                throw new IllegalArgumentException("Condutancia deve ser >= 0: " + g);
            }
            if (g == 0.0) {
                return 0.0;
            }
            resistance += 1.0 / g;
        }
        return resistance == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / resistance;
    }

    /** Condutancia de um conjunto de camadas em serie sobre a mesma area. */
    public static double layers(double areaM2, List<InsulationLayer> layers) {
        requirePositive(areaM2, "areaM2");
        double resistance = 0.0;
        for (InsulationLayer layer : layers) {
            resistance += layer.areaResistance();
        }
        return resistance == 0.0 ? Double.POSITIVE_INFINITY : areaM2 / resistance;
    }

    /** Lei de Newton do resfriamento: G = h A. */
    public static double convection(double coefficientWPerM2K, double areaM2) {
        requireNonNegative(coefficientWPerM2K, "coefficientWPerM2K");
        requireNonNegative(areaM2, "areaM2");
        return coefficientWPerM2K * areaM2;
    }

    /**
     * Radiacao liquida (W) de uma superficie cinza pequena para uma vizinhanca grande a {@code surroundingsKelvin}:
     * {@code eps sigma A (T^4 - Tv^4)}. Negativa se a vizinhanca e mais quente.
     */
    public static double radiation(double emissivity, double areaM2, double surfaceKelvin, double surroundingsKelvin) {
        double t2 = surfaceKelvin * surfaceKelvin;
        double s2 = surroundingsKelvin * surroundingsKelvin;
        // fatorado: evita cancelamento quando as temperaturas sao proximas
        return emissivity * Constants.STEFAN_BOLTZMANN * areaM2
                * (t2 + s2) * (surfaceKelvin + surroundingsKelvin) * (surfaceKelvin - surroundingsKelvin);
    }

    /**
     * Condutancia equivalente (W/K), referida a temperatura de ENTRADA, de um refrigerante que passa pelo corpo:
     * {@code m cp (1 - e^(-UA/(m cp)))}. Limitada por m·cp (o fluido so leva o que consegue aquecer) e por UA.
     */
    public static double coolantStream(double massFlowKgPerS, double specificHeatJPerKgK, double uaWPerK) {
        requireNonNegative(massFlowKgPerS, "massFlowKgPerS");
        requirePositive(specificHeatJPerKgK, "specificHeatJPerKgK");
        requireNonNegative(uaWPerK, "uaWPerK");
        double capacityRate = massFlowKgPerS * specificHeatJPerKgK;
        return capacityRate == 0.0 ? 0.0 : -capacityRate * Math.expm1(-uaWPerK / capacityRate);
    }

    /**
     * Calor (J) que passa de A para B em {@code seconds}, solucao exata para dois corpos ligados por
     * {@code conductanceWPerK} e isolados do resto. Nunca inverte a diferenca de temperatura. {@code capacityB}
     * infinita representa um B de temperatura fixa.
     */
    public static double twoBodyExchange(double capacityA, double kelvinA, double capacityB, double kelvinB,
                                         double conductanceWPerK, double seconds) {
        requirePositive(capacityA, "capacityA");
        requireNonNegative(conductanceWPerK, "conductanceWPerK");
        requireNonNegative(seconds, "seconds");
        double reduced = series(capacityA, capacityB);
        return -reduced * (kelvinA - kelvinB) * Math.expm1(-conductanceWPerK * seconds / reduced);
    }

    /** Numero de Biot h L / k, com L = volume / area. Acima de {@link #LUMPED_BIOT_LIMIT}, dividir o corpo em partes. */
    public static double biot(double coefficientWPerM2K, double volumeM3, double areaM2, double conductivityWPerMK) {
        requireNonNegative(coefficientWPerM2K, "coefficientWPerM2K");
        requirePositive(volumeM3, "volumeM3");
        requirePositive(areaM2, "areaM2");
        requirePositive(conductivityWPerMK, "conductivityWPerMK");
        return coefficientWPerM2K * volumeM3 / areaM2 / conductivityWPerMK;
    }

    static void requirePositive(double v, String name) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser > 0 e finito: " + v);
        }
    }

    static void requireNonNegative(double v, String name) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser >= 0 e finito: " + v);
        }
    }
}
