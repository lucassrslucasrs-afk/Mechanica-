package com.mechanica.physics.propulsion;

/**
 * Funcionamento de uma helice num instante.
 *
 * @param thrustNewtons empuxo ao longo do eixo; negativo = freia ou puxa para tras
 * @param shaftTorqueNm torque que a helice opoe ao eixo; negativo = o ar esta girando a helice
 * @param shaftWatts potencia tirada do eixo; negativa no catavento
 * @param usefulWatts empuxo × velocidade de avanco
 * @param advanceRatio J = V / (n D)
 */
public record PropellerState(Regime regime, double thrustNewtons, double shaftTorqueNm, double shaftWatts, double usefulWatts,
                             double advanceRatio) {
    public enum Regime {
        STOPPED,
        PROPELLING,
        /** O veiculo anda mais rapido do que a helice empurra: ela freia e pode girar o motor. */
        WINDMILL,
        /** Acima da rotacao segura. */
        OVERSPEED
    }

    static final PropellerState STOPPED = new PropellerState(Regime.STOPPED, 0, 0, 0, 0, 0);

    /** Fracao da potencia do eixo que vira avanco; 0 parado ou no catavento. */
    public double efficiency() {
        return shaftWatts > 0.0 && usefulWatts > 0.0 ? usefulWatts / shaftWatts : 0.0;
    }
}
