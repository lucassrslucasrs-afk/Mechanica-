package com.mechanica.structures.bearing;

import com.mechanica.api.network.Face;
import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.selection.GridPos;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Eixo de giro de uma estrutura presa. O bloco local (0, 0, 0) dela e o que encosta na frente do mancal, e o angulo e contado
 * em torno do sentido positivo do eixo do mundo, a partir de como os blocos estavam colocados.
 *
 * @param bearing posicao do mancal, que fica no mundo
 * @param facing lado do mancal em que a estrutura esta
 */
public record Hinge(GridPos bearing, Face facing) {
    private static final double QUARTER = Math.PI / 2.0;
    private static final double TURN = 2.0 * Math.PI;

    public Hinge {
        if (bearing == null || facing == null) {
            throw new IllegalArgumentException("bearing e facing obrigatorios");
        }
    }

    /** Posicao no mundo do bloco local (0, 0, 0), antes de girar. */
    public GridPos origin() {
        return bearing.relative(facing);
    }

    /** Sentido positivo do eixo de giro. */
    public Vector3d axis() {
        return switch (facing) {
            case WEST, EAST -> new Vector3d(1.0, 0.0, 0.0);
            case DOWN, UP -> new Vector3d(0.0, 1.0, 0.0);
            case NORTH, SOUTH -> new Vector3d(0.0, 0.0, 1.0);
        };
    }

    private Quaterniond rotation(double angle) {
        Vector3d axis = axis();
        return new Quaterniond().fromAxisAngleRad(axis.x, axis.y, axis.z, angle);
    }

    /** Verdadeiro se a estrutura gira deitada, como uma porta. */
    public boolean turnsLevel() {
        return facing == Face.UP || facing == Face.DOWN;
    }

    /**
     * Pose da estrutura girada.
     *
     * @param center centro de massa na grade local
     * @param omega rad/s
     */
    public BodyState pose(Vector3dc center, double angle, double omega) {
        Quaterniond turned = rotation(angle);
        Vector3d arm = turned.transform(new Vector3d(center).sub(0.5, 0.5, 0.5));
        GridPos o = origin();
        Vector3d spin = axis().mul(omega);
        return new BodyState(new Vector3d(o.x() + 0.5, o.y() + 0.5, o.z() + 0.5).add(arm), turned, spin.cross(arm, new Vector3d()), spin);
    }

    /**
     * Angulo mais proximo em que a estrutura pode voltar a ser blocos. Deitada, qualquer quarto de volta; em pe, so a posicao em
     * que foi montada, porque os blocos do jogo nao viram de cabeca para baixo.
     */
    public double rest(double angle) {
        double step = turnsLevel() ? QUARTER : TURN;
        return Math.rint(angle / step) * step;
    }

    /** Torque do peso em torno do eixo (N·m); positivo empurra no sentido positivo. */
    public double weightTorque(MassProperties mass, double angle) {
        Vector3d arm = rotation(angle).transform(new Vector3d(mass.center()).sub(0.5, 0.5, 0.5));
        return arm.cross(new Vector3d(0.0, -mass.massKg() * Constants.STANDARD_GRAVITY, 0.0)).dot(axis());
    }
}
