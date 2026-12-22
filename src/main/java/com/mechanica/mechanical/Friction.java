package com.mechanica.mechanical;

/**
 * Atrito de um no (mancais, buchas, vedacoes): parcela de Coulomb (seca, constante, tambem e o atrito de
 * descolamento) e parcela viscosa proporcional a velocidade.
 *
 * @param coulombTorque N·m (>= 0)
 * @param viscousCoefficient N·m·s/rad (>= 0)
 */
public record Friction(double coulombTorque, double viscousCoefficient) {
    public Friction {
        if (!(coulombTorque >= 0.0) || !(viscousCoefficient >= 0.0)
                || !Double.isFinite(coulombTorque) || !Double.isFinite(viscousCoefficient)) {
            throw new IllegalArgumentException("Atrito deve ser finito e >= 0");
        }
    }
}
