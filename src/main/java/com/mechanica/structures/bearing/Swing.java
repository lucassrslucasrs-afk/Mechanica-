package com.mechanica.structures.bearing;

import com.mechanica.api.network.Face;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.selection.GridPos;
import org.joml.Vector3dc;

/** Giro de uma estrutura num mancal (rad). */
public final class Swing extends Mount {
    private static final double HOMING_SPEED = 1.5;
    private static final double TURN = 2.0 * Math.PI;
    /** O canto de um bloco que gira encostado numa parede ja entra 0,21. */
    private static final double MAX_DEPTH = 0.3;

    private final Hinge hinge;

    public Swing(Hinge hinge, double angle, int side) {
        super(angle, side);
        if (hinge == null) {
            throw new IllegalArgumentException("hinge obrigatorio");
        }
        this.hinge = hinge;
    }

    @Override
    public GridPos anchor() {
        return hinge.bearing();
    }

    @Override
    public Face facing() {
        return hinge.facing();
    }

    @Override
    public BodyState pose(Vector3dc center, double angle, double omega) {
        return hinge.pose(center, angle, omega);
    }

    @Override
    public double rest(double angle) {
        return hinge.rest(angle);
    }

    @Override
    public double speed(double shaftOmega) {
        return WormGear.output(shaftOmega);
    }

    @Override
    public double shaftTorque(MassProperties mass, double omega, boolean slipping) {
        return WormGear.shaftTorque(mass.massKg(), slipping ? 0.0 : hinge.weightTorque(mass, value()), omega);
    }

    @Override
    public double maxDepth() {
        return MAX_DEPTH;
    }

    @Override
    protected double homingSpeed() {
        return HOMING_SPEED;
    }

    @Override
    public void moveTo(double next) {
        // uma volta inteira nao muda nada, e o angulo nao perde precisao com o tempo
        super.moveTo(Math.abs(next) > TURN ? Math.IEEEremainder(next, TURN) : next);
    }
}
