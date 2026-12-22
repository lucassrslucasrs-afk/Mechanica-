package com.mechanica.physics.power;

/**
 * Fonte de torque (motor, roda d'agua, turbina...) com curva torque-velocidade linear e limite de potencia.
 *
 * <p>Torque disponivel em omega >= 0, com potencia de entrada {@code Pin}:
 * <pre>
 * curva(omega) = stall x (1 - omega/omegaNoLoad)   (0 <= omega < omegaNoLoad; 0 acima; stall se omega <= 0)
 * s            = clamp(Pin / ratedInputPower, 0, 1)
 * T(omega)     = min( s x curva(omega),  efficiency x Pin / omega )
 * </pre>
 * Garantias (testadas): sem potencia de entrada o torque e ZERO, inclusive em rotor travado, e a potencia
 * mecanica entregue nunca excede {@code efficiency x Pin} (nao ha potencia sem fonte).
 *
 * @param stallTorque torque com o rotor travado a plena alimentacao (N·m)
 * @param noLoadOmega velocidade a vazio, onde o torque se anula (rad/s)
 * @param ratedTorque torque continuo nominal, <= stallTorque (N·m); acima disso ha sobrecarga
 * @param efficiency eficiencia entrada->mecanica em (0, 1]
 * @param ratedInputPower potencia de entrada para a qual a curva plena e valida (W)
 */
public record TorqueSource(double stallTorque, double noLoadOmega, double ratedTorque, double efficiency, double ratedInputPower) {

    public TorqueSource {
        requirePositive(stallTorque, "stallTorque");
        requirePositive(noLoadOmega, "noLoadOmega");
        requirePositive(ratedTorque, "ratedTorque");
        requirePositive(ratedInputPower, "ratedInputPower");
        if (ratedTorque > stallTorque) {
            throw new IllegalArgumentException("ratedTorque > stallTorque");
        }
        if (!(efficiency > 0.0 && efficiency <= 1.0)) {
            throw new IllegalArgumentException("efficiency fora de (0, 1]: " + efficiency);
        }
    }

    private static void requirePositive(double v, String name) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser > 0 e finito: " + v);
        }
    }

    /** Torque da curva a plena alimentacao. */
    public double curveTorque(double omega) {
        if (omega <= 0.0) {
            return stallTorque;
        }
        if (omega >= noLoadOmega) {
            return 0.0;
        }
        return stallTorque * (1.0 - omega / noLoadOmega);
    }

    /** Torque disponivel (N·m) na velocidade {@code omega} com potencia de entrada {@code inputPowerWatts}. */
    public double availableTorque(double omega, double inputPowerWatts) {
        if (!Double.isFinite(omega) || !Double.isFinite(inputPowerWatts)) {
            throw new IllegalArgumentException("omega e potencia devem ser finitos");
        }
        if (inputPowerWatts <= 0.0) {
            return 0.0;
        }
        double supply = Math.min(1.0, inputPowerWatts / ratedInputPower);
        double t = supply * curveTorque(omega);
        if (omega > 0.0) {
            t = Math.min(t, efficiency * inputPowerWatts / omega);
        }
        return t;
    }
}
