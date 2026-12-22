package com.mechanica.physics.electrical;

/**
 * Relacoes eletricas fundamentais em unidades SI: tensao em V, corrente em A, resistencia em ohm,
 * potencia em W, energia em J, carga em C, comprimento em m, area em m², condutividade em S/m.
 *
 * <p>Formulas: P = V·I; V = R·I; E = P·t; P = I²·R = V²/R; R = L / (sigma·A) (lei de Pouillet);
 * E = Q·V. Os nomes dos parametros trazem a unidade para evitar misturas.
 */
public final class ElectricalMath {
    /** 1 ampere-hora em coulombs. */
    public static final double COULOMBS_PER_AMPERE_HOUR = 3600.0;

    private ElectricalMath() {}

    /** P = V·I (W). Positiva quando a corrente flui a favor da tensao (potencia entregue ao elemento). */
    public static double power(double voltageVolts, double currentAmperes) {
        return voltageVolts * currentAmperes;
    }

    /** P = I²·R (W): potencia dissipada em uma resistencia. */
    public static double powerFromCurrent(double currentAmperes, double resistanceOhms) {
        return currentAmperes * currentAmperes * resistanceOhms;
    }

    /** P = V²/R (W). */
    public static double powerFromVoltage(double voltageVolts, double resistanceOhms) {
        requirePositive(resistanceOhms, "resistanceOhms");
        return voltageVolts * voltageVolts / resistanceOhms;
    }

    /** V = R·I (V). */
    public static double voltage(double resistanceOhms, double currentAmperes) {
        return resistanceOhms * currentAmperes;
    }

    /** I = V/R (A). Resistencia nula (curto) e indeterminada: use um modelo de fonte com resistencia interna. */
    public static double current(double voltageVolts, double resistanceOhms) {
        requirePositive(resistanceOhms, "resistanceOhms");
        return voltageVolts / resistanceOhms;
    }

    /** R = V/I (ohm). A corrente deve ser nao nula. */
    public static double resistance(double voltageVolts, double currentAmperes) {
        if (!Double.isFinite(voltageVolts) || !Double.isFinite(currentAmperes) || currentAmperes == 0.0) {
            throw new IllegalArgumentException("Resistencia indefinida para V=" + voltageVolts + ", I=" + currentAmperes);
        }
        return voltageVolts / currentAmperes;
    }

    /** E = P·t (J). */
    public static double energy(double powerWatts, double seconds) {
        return powerWatts * seconds;
    }

    public static double seriesResistance(double... resistancesOhms) {
        requireNonEmpty(resistancesOhms);
        double sum = 0.0;
        for (double r : resistancesOhms) {
            requireNonNegative(r, "resistencia");
            sum += r;
        }
        return sum;
    }

    /** Associacao em paralelo: 1/R = sum 1/Ri. Todas as resistencias devem ser > 0. */
    public static double parallelResistance(double... resistancesOhms) {
        requireNonEmpty(resistancesOhms);
        double inverse = 0.0;
        for (double r : resistancesOhms) {
            requirePositive(r, "resistencia");
            inverse += 1.0 / r;
        }
        return 1.0 / inverse;
    }

    /** Resistencia de um condutor: R = L / (sigma·A). */
    public static double wireResistance(double lengthMeters, double crossSectionSquareMeters, double conductivitySiemensPerMeter) {
        requireNonNegative(lengthMeters, "lengthMeters");
        requirePositive(crossSectionSquareMeters, "crossSectionSquareMeters");
        requirePositive(conductivitySiemensPerMeter, "conductivitySiemensPerMeter");
        return lengthMeters / (conductivitySiemensPerMeter * crossSectionSquareMeters);
    }

    /** Ampere-hora -> coulomb. */
    public static double ampereHoursToCoulombs(double ampereHours) {
        return ampereHours * COULOMBS_PER_AMPERE_HOUR;
    }

    /** E = Q·V (J) para carga em coulombs e tensao nominal em volts. */
    public static double energyFromCharge(double chargeCoulombs, double voltageVolts) {
        return chargeCoulombs * voltageVolts;
    }

    /** Q = E/V (C). */
    public static double chargeFromEnergy(double energyJoules, double voltageVolts) {
        requirePositive(voltageVolts, "voltageVolts");
        return energyJoules / voltageVolts;
    }

    private static void requireNonEmpty(double[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("Pelo menos um valor e necessario");
        }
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
