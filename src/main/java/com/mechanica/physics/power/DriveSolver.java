package com.mechanica.physics.power;

/**
 * Encontra o ponto de operacao em regime permanente: omega onde o torque disponivel iguala o exigido.
 * O torque disponivel decresce com omega e o exigido cresce, entao a raiz e unica (bisseccao).
 */
public final class DriveSolver {
    private static final int ITERATIONS = 200;

    private DriveSolver() {}

    public static OperatingPoint solve(TorqueSource source, LoadProfile load, double inputPowerWatts) {
        if (!Double.isFinite(inputPowerWatts)) {
            throw new IllegalArgumentException("Potencia de entrada nao finita");
        }
        double startRequired = load.requiredTorque(0.0);
        double startAvailable = source.availableTorque(0.0, inputPowerWatts);
        double startMargin = startRequired > 0.0 ? startAvailable / startRequired : Double.POSITIVE_INFINITY;

        if (inputPowerWatts <= 0.0) {
            return new OperatingPoint(0.0, 0.0, 0.0, 0.0, OverloadStatus.UNPOWERED, 0.0, startMargin);
        }
        if (startAvailable < startRequired) {
            double ratio = startAvailable / source.ratedTorque();
            return new OperatingPoint(0.0, startAvailable, 0.0, 0.0, OverloadStatus.STALLED, ratio, startMargin);
        }
        double lo = 0.0;
        double hi = source.noLoadOmega();
        if (source.availableTorque(hi, inputPowerWatts) - load.requiredTorque(hi) >= 0.0) {
            lo = hi; // raiz na borda (carga nula): gira na velocidade a vazio
        } else {
            for (int i = 0; i < ITERATIONS; i++) {
                double mid = 0.5 * (lo + hi);
                if (source.availableTorque(mid, inputPowerWatts) - load.requiredTorque(mid) >= 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
        }
        double omega = lo;
        double torque = load.requiredTorque(omega);
        double mech = MechanicalPower.power(torque, omega);
        double ratio = torque / source.ratedTorque();
        OverloadStatus status = ratio > 1.0 ? OverloadStatus.OVERLOAD : OverloadStatus.NORMAL;
        return new OperatingPoint(omega, torque, mech, mech / source.efficiency(), status, ratio, startMargin);
    }
}
