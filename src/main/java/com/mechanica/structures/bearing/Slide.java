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
 * Avanco de uma estrutura num pistao de rosca (m). O eixo gira um parafuso que empurra a haste: o primeiro sentido em que ele gira
 * estica, e o contrario recolhe. Parado, a rosca segura o peso.
 */
public final class Slide extends Mount {
    /** Avanco por volta do eixo (m). */
    public static final double PITCH = 0.2;
    private static final double EFFICIENCY = 0.6;
    /** Atrito das guias, em relacao ao peso. */
    private static final double FRICTION = 0.05;
    private static final double HOMING_SPEED = 1.0;
    /** Anda reto: encostar numa parede ao lado nao conta, bater de frente para logo. */
    private static final double MAX_DEPTH = 0.05;

    private final GridPos piston;
    private final Face facing;

    /** @param offset avanco, com o sinal do lado */
    public Slide(GridPos piston, Face facing, double offset, int side) {
        super(offset, side);
        if (piston == null || facing == null) {
            throw new IllegalArgumentException("piston e facing obrigatorios");
        }
        this.piston = piston;
        this.facing = facing;
    }

    @Override
    public GridPos anchor() {
        return piston;
    }

    @Override
    public Face facing() {
        return facing;
    }

    private Vector3d direction() {
        GridPos d = new GridPos(0, 0, 0).relative(facing);
        return new Vector3d(d.x(), d.y(), d.z());
    }

    @Override
    public BodyState pose(Vector3dc center, double offset, double speed) {
        GridPos front = piston.relative(facing);
        double outward = offset == 0.0 ? Math.abs(speed) : Math.signum(offset) * speed; // recolhido, so ha um lado para ir
        Vector3d at = new Vector3d(center).add(front.x(), front.y(), front.z()).fma(Math.abs(offset), direction());
        return new BodyState(at, new Quaterniond(), direction().mul(outward), new Vector3d());
    }

    @Override
    public double rest(double offset) {
        return Math.rint(offset);
    }

    @Override
    public double speed(double shaftOmega) {
        return shaftOmega * PITCH / (2.0 * Math.PI);
    }

    @Override
    public double shaftTorque(MassProperties mass, double speed, boolean slipping) {
        double weight = mass.massKg() * Constants.STANDARD_GRAVITY;
        double pull = -weight * direction().y * side(); // positivo ajuda quem aumenta o valor
        double lift = slipping || direction().y == 0.0 ? 0.0 : speed == 0.0 || side() == 0 ? weight : Math.max(0.0, -pull * Math.signum(speed));
        return (lift + FRICTION * weight) * PITCH / (2.0 * Math.PI * EFFICIENCY);
    }

    @Override
    public double maxDepth() {
        return MAX_DEPTH;
    }

    @Override
    protected double homingSpeed() {
        return HOMING_SPEED;
    }
}
