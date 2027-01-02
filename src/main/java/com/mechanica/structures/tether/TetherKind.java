package com.mechanica.structures.tether;

/**
 * Tipos de ligacao e os numeros de cada uma, de pecas reais:
 * <ul>
 *   <li>cabo de aco de 16 mm: carga de ruptura ~160 kN, ate 32 m;</li>
 *   <li>barra de reboque de tubo de aco: ~400 kN, ate 4 m;</li>
 *   <li>mola de suspensao pesada: 60 kN/m, amortecida (5 kN·s/m), ate 8 m;</li>
 *   <li>corda de canhamo de 12 mm: ~20 kN, ate 16 m.</li>
 * </ul>
 */
public enum TetherKind {
    CABLE(32.0, 160_000.0, 0.0, 0.0),
    TOW_BAR(4.0, 400_000.0, 0.0, 0.0),
    SPRING(8.0, 250_000.0, 60_000.0, 5_000.0),
    ROPE(16.0, 20_000.0, 0.0, 0.0);

    /** So puxa: cabo e corda. */
    public boolean slack() {
        return this == CABLE || this == ROPE;
    }

    private final double maxLength;
    private final double breakingForce;
    private final double stiffness;
    private final double damping;

    TetherKind(double maxLength, double breakingForce, double stiffness, double damping) {
        this.maxLength = maxLength;
        this.breakingForce = breakingForce;
        this.stiffness = stiffness;
        this.damping = damping;
    }

    public double maxLength() {
        return maxLength;
    }

    public double breakingForce() {
        return breakingForce;
    }

    public double stiffness() {
        return stiffness;
    }

    public double damping() {
        return damping;
    }
}
