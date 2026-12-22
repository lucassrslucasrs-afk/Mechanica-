package com.mechanica.physics.electrical;

/**
 * Fonte real (equivalente de Thevenin): forca eletromotriz em serie com uma resistencia interna.
 * A tensao nos terminais cai com a corrente: V = E - r·I.
 *
 * @param emfVolts forca eletromotriz (V, > 0)
 * @param internalResistanceOhms resistencia interna (ohm, >= 0)
 */
public record SourceModel(double emfVolts, double internalResistanceOhms) {
    public SourceModel {
        ElectricalMath.requirePositive(emfVolts, "emfVolts");
        ElectricalMath.requireNonNegative(internalResistanceOhms, "internalResistanceOhms");
    }

    /** Tensao nos terminais para a corrente dada. */
    public double terminalVoltage(double currentAmperes) {
        return emfVolts - internalResistanceOhms * currentAmperes;
    }

    /** Corrente de curto-circuito nos terminais (E/r); infinita se r = 0. */
    public double shortCircuitCurrent() {
        return internalResistanceOhms == 0.0 ? Double.POSITIVE_INFINITY : emfVolts / internalResistanceOhms;
    }
}
