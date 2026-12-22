package com.mechanica.thermal.transfer;

import com.mechanica.physics.Constants;
import com.mechanica.thermal.ThermalSpec;
import java.util.List;

/**
 * Troca de um corpo com o ambiente: isolamento em serie com (conveccao + radiacao) na superficie externa.
 *
 * @param convectionWPerK condutancia de conveccao h·A (>= 0)
 * @param radiatingAreaM2 area emissora efetiva, emissividade × area (>= 0; 0 = troca linear)
 * @param insulationWPerK condutancia do isolamento (> 0; infinita = sem isolamento)
 */
public record SurfaceExchange(double convectionWPerK, double radiatingAreaM2, double insulationWPerK) {
    private static final int MAX_ITERATIONS = 100;

    /** Sem troca com o ambiente. */
    public static final SurfaceExchange ADIABATIC = new SurfaceExchange(0.0, 0.0, Double.POSITIVE_INFINITY);

    public SurfaceExchange {
        HeatTransferMath.requireNonNegative(convectionWPerK, "convectionWPerK");
        HeatTransferMath.requireNonNegative(radiatingAreaM2, "radiatingAreaM2");
        if (!(insulationWPerK > 0.0)) {
            throw new IllegalArgumentException("insulationWPerK deve ser > 0: " + insulationWPerK);
        }
    }

    public static SurfaceExchange of(double areaM2, ConvectionMode convection, SurfaceFinish finish) {
        return new SurfaceExchange(HeatTransferMath.convection(convection.coefficientWPerM2K(), areaM2),
                finish.emissivity() * areaM2, Double.POSITIVE_INFINITY);
    }

    /** Mesma troca do Modulo 21: uma condutancia constante. */
    public static SurfaceExchange linear(ThermalSpec spec) {
        return new SurfaceExchange(spec.ambientConductanceWPerK(), 0.0, Double.POSITIVE_INFINITY);
    }

    /** Copia com camadas isolantes de area {@code areaM2}, substituindo o isolamento anterior; lista vazia retira. */
    public SurfaceExchange insulated(double areaM2, List<InsulationLayer> layers) {
        return new SurfaceExchange(convectionWPerK, radiatingAreaM2, HeatTransferMath.layers(areaM2, layers));
    }

    public boolean isAdiabatic() {
        return convectionWPerK == 0.0 && radiatingAreaM2 == 0.0;
    }

    /** Verdadeiro se o fluxo e proporcional a diferenca de temperatura (sem radiacao). */
    public boolean isLinear() {
        return radiatingAreaM2 == 0.0;
    }

    /** Potencia (W) que sai do corpo; negativa quando o ambiente aquece o corpo. */
    public double heatLoss(double bodyKelvin, double ambientKelvin) {
        if (isAdiabatic()) {
            return 0.0;
        }
        if (isLinear()) {
            return linearConductance() * (bodyKelvin - ambientKelvin);
        }
        return film(outerSurface(bodyKelvin, ambientKelvin), ambientKelvin);
    }

    /** Derivada de {@link #heatLoss} em relacao a temperatura do corpo (W/K). */
    double heatLossSlope(double bodyKelvin, double ambientKelvin) {
        if (isAdiabatic()) {
            return 0.0;
        }
        return isLinear() ? linearConductance()
                : HeatTransferMath.series(insulationWPerK, filmSlope(outerSurface(bodyKelvin, ambientKelvin)));
    }

    /** Temperatura da face externa: a do corpo sem isolamento; com isolamento, entre a do corpo e a do ambiente. */
    public double outerSurface(double bodyKelvin, double ambientKelvin) {
        if (Double.isInfinite(insulationWPerK) || isAdiabatic()) {
            return bodyKelvin;
        }
        if (isLinear()) {
            return ambientKelvin + (bodyKelvin - ambientKelvin) * insulationWPerK / (insulationWPerK + convectionWPerK);
        }
        // g(s) = film(s) - G_iso (T - s) e crescente e convexa; partindo do lado g >= 0, Newton desce monotonicamente
        double s = Math.max(bodyKelvin, ambientKelvin);
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            double step = (film(s, ambientKelvin) - insulationWPerK * (bodyKelvin - s)) / (filmSlope(s) + insulationWPerK);
            s -= step;
            if (Math.abs(step) <= 1.0e-13 * s) {
                break;
            }
        }
        return s;
    }

    double linearConductance() {
        return HeatTransferMath.series(insulationWPerK, convectionWPerK);
    }

    private double film(double surface, double ambient) {
        return convectionWPerK * (surface - ambient)
                + HeatTransferMath.radiation(1.0, radiatingAreaM2, surface, ambient);
    }

    private double filmSlope(double surface) {
        return convectionWPerK + 4.0 * Constants.STEFAN_BOLTZMANN * radiatingAreaM2 * surface * surface * surface;
    }
}
