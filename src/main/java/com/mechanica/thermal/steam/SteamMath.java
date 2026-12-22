package com.mechanica.thermal.steam;

import com.mechanica.physics.Constants;

/**
 * Propriedades da agua e do vapor. Modelo simplificado e COERENTE entre si: liquido de densidade e calor especifico
 * constantes, vapor como gas ideal de calor especifico constante; o calor latente e a diferenca entre as entalpias.
 * A pressao de saturacao usa a equacao da regiao 4 da IAPWS-IF97. Energia zero: liquido a {@link #MIN_KELVIN}.
 */
public final class SteamMath {
    /** Ponto triplo; abaixo disso a agua congelaria. */
    public static final double MIN_KELVIN = 273.16;
    public static final double CRITICAL_KELVIN = 647.096;
    public static final double LIQUID_DENSITY = 1000.0;
    /** J/(kg·K). */
    public static final double LIQUID_SPECIFIC_HEAT = 4186.0;
    /** J/(kg·K), pressao constante. */
    public static final double VAPOR_SPECIFIC_HEAT = 2000.0;
    /** J/(kg·K). */
    public static final double GAS_CONSTANT = Constants.GAS_CONSTANT / 0.018015;
    /** cp / cv. */
    public static final double KAPPA = VAPOR_SPECIFIC_HEAT / (VAPOR_SPECIFIC_HEAT - GAS_CONSTANT);

    private static final double BOILING_KELVIN = 373.15;
    /** Calor latente a 100 °C (J/kg). */
    private static final double LATENT_AT_BOILING = 2.257e6;
    private static final double VAPOR_ENTHALPY_AT_MIN = LATENT_AT_BOILING
            + (LIQUID_SPECIFIC_HEAT - VAPOR_SPECIFIC_HEAT) * (BOILING_KELVIN - MIN_KELVIN);
    private static final int BISECTIONS = 100;

    private static final double[] N = {0.11670521452767e4, -0.72421316703206e6, -0.17073846940092e2, 0.12020824702470e5,
            -0.32325550322333e7, 0.14915108613530e2, -0.48232657361591e4, 0.40511340542057e6, -0.23855557567849,
            0.65017534844798e3};

    private SteamMath() {}

    /** Pressao de saturacao (Pa), de {@link #MIN_KELVIN} ao ponto critico. */
    public static double saturationPressure(double kelvin) {
        if (!(kelvin >= MIN_KELVIN && kelvin <= CRITICAL_KELVIN)) {
            throw new IllegalArgumentException("Fora da faixa de saturacao: " + kelvin + " K");
        }
        double v = kelvin + N[8] / (kelvin - N[9]);
        double a = v * v + N[0] * v + N[1];
        double b = N[2] * v * v + N[3] * v + N[4];
        double c = N[5] * v * v + N[6] * v + N[7];
        double q = 2.0 * c / (-b + Math.sqrt(b * b - 4.0 * a * c));
        return 1.0e6 * q * q * q * q;
    }

    /** Temperatura de ebulicao (K) na pressao dada, limitada a faixa do modelo. */
    public static double saturationTemperature(double pressurePa) {
        double low = MIN_KELVIN;
        double high = CRITICAL_KELVIN;
        for (int i = 0; i < BISECTIONS && high - low > 1.0e-12 * high; i++) {
            double mid = 0.5 * (low + high);
            if (saturationPressure(mid) < pressurePa) {
                low = mid;
            } else {
                high = mid;
            }
        }
        return 0.5 * (low + high);
    }

    /** Energia interna do liquido (J/kg). */
    public static double liquidEnergy(double kelvin) {
        return LIQUID_SPECIFIC_HEAT * (kelvin - MIN_KELVIN);
    }

    /** Entalpia do liquido, com o trabalho para faze-lo entrar na pressao dada (J/kg). */
    public static double liquidEnthalpy(double kelvin, double pressurePa) {
        return liquidEnergy(kelvin) + pressurePa / LIQUID_DENSITY;
    }

    /** Entalpia do vapor (J/kg); so depende da temperatura. */
    public static double vaporEnthalpy(double kelvin) {
        return VAPOR_ENTHALPY_AT_MIN + VAPOR_SPECIFIC_HEAT * (kelvin - MIN_KELVIN);
    }

    /** Energia interna do vapor (J/kg). */
    public static double vaporEnergy(double kelvin) {
        return vaporEnthalpy(kelvin) - GAS_CONSTANT * kelvin;
    }

    public static double latentHeat(double kelvin) {
        return vaporEnthalpy(kelvin) - liquidEnergy(kelvin);
    }

    public static double vaporDensity(double pressurePa, double kelvin) {
        return pressurePa / (GAS_CONSTANT * kelvin);
    }

    /** Queda de entalpia (J/kg) de uma expansao ideal, sem perdas, de {@code inletPa} a {@code outletPa}. */
    public static double isentropicDrop(double inletPa, double inletKelvin, double outletPa) {
        return outletPa >= inletPa ? 0.0 : VAPOR_SPECIFIC_HEAT * inletKelvin
                * (1.0 - Math.pow(outletPa / inletPa, GAS_CONSTANT / VAPOR_SPECIFIC_HEAT));
    }

    /**
     * Vazao (kg/s) por um orificio que descarrega em {@code outletPa}: sonica quando a queda de pressao e grande,
     * subsonica perto do equilibrio.
     */
    public static double orificeFlow(double areaM2, double inletPa, double inletKelvin, double outletPa) {
        if (outletPa >= inletPa) {
            return 0.0;
        }
        double critical = Math.pow(2.0 / (KAPPA + 1.0), KAPPA / (KAPPA - 1.0));
        double r = Math.max(critical, outletPa / inletPa);
        return areaM2 * inletPa * Math.sqrt(2.0 * KAPPA / (KAPPA - 1.0) / (GAS_CONSTANT * inletKelvin)
                * (Math.pow(r, 2.0 / KAPPA) - Math.pow(r, (KAPPA + 1.0) / KAPPA)));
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
