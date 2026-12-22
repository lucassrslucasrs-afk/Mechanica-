package com.mechanica.physics.electrical;

/**
 * Solucao de um circuito serie: fonte real (E, r), linha (R_linha) e carga. Conserva a energia:
 * {@code E·I = P_carga + I²·r + I²·R_linha}.
 */
public final class SeriesCircuit {
    private SeriesCircuit() {}

    /** Carga resistiva de resistencia {@code loadOhms} (> 0). */
    public static CircuitSolution solveResistive(SourceModel source, double lineOhms, double loadOhms) {
        ElectricalMath.requireNonNegative(lineOhms, "lineOhms");
        ElectricalMath.requirePositive(loadOhms, "loadOhms");
        double total = source.internalResistanceOhms() + lineOhms + loadOhms;
        double current = source.emfVolts() / total;
        return build(source, lineOhms, current, true);
    }

    /**
     * Carga de potencia constante (maquinas), {@code loadPowerWatts} >= 0. Resolve
     * {@code E·I - Rs·I² = P} pelo ramo estavel (menor corrente). Se P excede E²/(4·Rs) nao ha solucao:
     * reporta o ponto de maxima transferencia com {@code demandMet = false}.
     */
    public static CircuitSolution solveConstantPower(SourceModel source, double lineOhms, double loadPowerWatts) {
        ElectricalMath.requireNonNegative(lineOhms, "lineOhms");
        ElectricalMath.requireNonNegative(loadPowerWatts, "loadPowerWatts");
        double rs = source.internalResistanceOhms() + lineOhms;
        double e = source.emfVolts();
        if (loadPowerWatts == 0.0) {
            return build(source, lineOhms, 0.0, true);
        }
        if (rs == 0.0) {
            return build(source, lineOhms, loadPowerWatts / e, true);
        }
        double discriminant = e * e - 4.0 * rs * loadPowerWatts;
        if (discriminant < 0.0) {
            return build(source, lineOhms, e / (2.0 * rs), false);
        }
        double current = (e - Math.sqrt(discriminant)) / (2.0 * rs);
        return build(source, lineOhms, current, true);
    }

    /** Maxima potencia que o circuito entrega a uma carga: E²/(4·Rs), em R_carga = Rs. */
    public static double maxDeliverablePower(SourceModel source, double lineOhms) {
        ElectricalMath.requireNonNegative(lineOhms, "lineOhms");
        double rs = source.internalResistanceOhms() + lineOhms;
        return rs == 0.0 ? Double.POSITIVE_INFINITY : source.emfVolts() * source.emfVolts() / (4.0 * rs);
    }

    private static CircuitSolution build(SourceModel source, double lineOhms, double current, boolean demandMet) {
        double sourcePower = source.emfVolts() * current;
        double sourceLoss = ElectricalMath.powerFromCurrent(current, source.internalResistanceOhms());
        double lineLoss = ElectricalMath.powerFromCurrent(current, lineOhms);
        double loadPower = sourcePower - sourceLoss - lineLoss;
        double loadVoltage = current == 0.0 ? source.emfVolts() : loadPower / current;
        double efficiency = sourcePower > 0.0 ? loadPower / sourcePower : 0.0;
        return new CircuitSolution(current, loadVoltage, loadPower, sourcePower, sourceLoss, lineLoss, efficiency, demandMet);
    }
}
