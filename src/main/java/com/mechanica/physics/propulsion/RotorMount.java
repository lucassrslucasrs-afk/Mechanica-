package com.mechanica.physics.propulsion;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.math.MathUtil;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Helice presa a um corpo.
 *
 * @param position centro do disco na grade local
 * @param axis sentido do empuxo na grade local, para rotacao positiva (vetor unitario)
 * @param leftHanded pas espelhadas: empurra para o mesmo lado girando ao contrario, e a reacao do motor se inverte. Um par
 *     de cada tipo se anula
 */
public record RotorMount(Propeller propeller, Vector3dc position, Vector3dc axis, boolean leftHanded) {
    public RotorMount {
        if (propeller == null) {
            throw new IllegalArgumentException("propeller obrigatorio");
        }
        position = new Vector3d(MathUtil.requireFinite(position, "position"));
        double length = MathUtil.requireFinite(axis, "axis").length();
        if (!(length > 0.0)) {
            throw new IllegalArgumentException("Eixo nulo");
        }
        axis = new Vector3d(axis).mul(1.0 / length);
    }

    public RotorMount(Propeller propeller, Vector3dc position, Vector3dc axis) {
        this(propeller, position, axis, false);
    }

    /** Velocidade do disco em relacao ao ar, ao longo do eixo de empuxo (m/s). */
    public double airspeed(RigidBody body, AirState air) {
        Vector3d at = body.toWorld(position, new Vector3d());
        Vector3d v = body.velocityAt(at, new Vector3d()).sub(air.wind());
        return v.dot(body.orientation().transform(axis, new Vector3d()));
    }

    /**
     * Aplica ao corpo, para o proximo passo, o empuxo, a reacao do motor e o efeito giroscopico.
     *
     * @param motorTorqueNm torque que o motor faz na helice, no sentido positivo do eixo; o corpo recebe o contrario
     */
    public PropellerState apply(RigidBody body, double omega, double motorTorqueNm, AirState air) {
        PropellerState s = propeller.at(omega, airspeed(body, air), air.density());
        Vector3d direction = body.orientation().transform(axis, new Vector3d());
        body.applyForce(new Vector3d(direction).mul(s.thrustNewtons()), body.toWorld(position, new Vector3d()));
        double hand = leftHanded ? -1.0 : 1.0;
        body.applyTorque(new Vector3d(direction).mul(-hand * motorTorqueNm));
        // girar o corpo gira o momento angular da helice: ele reage com -Omega x H
        Vector3d momentum = new Vector3d(direction).mul(hand * propeller.spec().inertiaKgM2() * omega);
        body.applyTorque(body.angularVelocity().cross(momentum, new Vector3d()).negate());
        return s;
    }
}
