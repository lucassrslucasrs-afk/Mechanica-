package com.mechanica.exoarmor.mechanics;

import com.mechanica.exoarmor.core.ExoPiece;

/**
 * Articulacoes motorizadas da MK-I. Torques nominais na faixa dos exoesqueletos reais de assistencia (joelho e quadril de 40
 * a 80 N·m; ombro de 20 a 30 N·m). Nas pernas a rotacao cresce com a velocidade de andar ({@code rpm} por m/s); nos bracos e a
 * rotacao de trabalho. {@code share} e a parte da potencia do membro que a articulacao leva.
 */
public enum ExoJoint {
    /** Ombro: atuador rotativo. */
    SHOULDER(ExoPiece.ARMS, 25.0, 30.0, 0.50),
    /** Cotovelo: atuador linear. */
    ELBOW(ExoPiece.ARMS, 20.0, 40.0, 0.35),
    /** Punho: microatuadores. */
    WRIST(ExoPiece.ARMS, 5.0, 60.0, 0.15),
    /** Quadril: articulacao reforcada. */
    HIP(ExoPiece.LEGGINGS, 40.0, 14.0, 0.35),
    /** Joelho: pistoes e amortecedores. */
    KNEE(ExoPiece.LEGGINGS, 60.0, 20.0, 0.45),
    /** Tornozelo: estabilizadores. */
    ANKLE(ExoPiece.BOOTS, 30.0, 12.0, 0.20);

    private final ExoPiece piece;
    private final double ratedTorque;
    private final double rpm;
    private final double share;

    ExoJoint(ExoPiece piece, double ratedTorque, double rpm, double share) {
        this.piece = piece;
        this.ratedTorque = ratedTorque;
        this.rpm = rpm;
        this.share = share;
    }

    public ExoPiece piece() {
        return piece;
    }

    /** Torque maximo do atuador (N·m). */
    public double ratedTorque() {
        return ratedTorque;
    }

    public double rpm() {
        return rpm;
    }

    public double share() {
        return share;
    }

    public boolean leg() {
        return piece != ExoPiece.ARMS;
    }
}
