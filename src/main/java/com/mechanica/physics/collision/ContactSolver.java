package com.mechanica.physics.collision;

import com.mechanica.physics.body.RigidBody;
import java.util.List;
import org.joml.Vector3d;

/**
 * Impulsos sequenciais com contato "macio" em subpassos: a penetracao e corrigida como uma mola muito amortecida e uma
 * segunda passada, sem correcao, retira a velocidade que ela criou. Assim corrigir a posicao nao injeta energia.
 */
final class ContactSolver {
    /** Contatos entre dois corpos; {@code a} e nulo para o terreno. */
    record Manifold(RigidBody a, RigidBody b, List<Contact> contacts) {}

    /** Uma ligacao com os corpos dela neste passo ({@code a} nulo: ponto fixo do mundo). */
    record Link(Joint joint, RigidBody a, RigidBody b) {}

    private static final int ITERATIONS = 4;
    private static final int RELAX_ITERATIONS = 2;
    private static final int BOUNCE_ITERATIONS = 8;
    /** Penetracao tolerada, que mantem o contato entre um passo e outro (m). */
    static final double SLOP = 0.005;
    private static final double MAX_PUSH_SPEED = 3.0;
    private static final double CONTACT_HERTZ = 30.0;
    private static final double DAMPING_RATIO = 10.0;
    /** Impactos mais lentos nao quicam (m/s). */
    private static final double BOUNCE_THRESHOLD = 1.0;

    private final Vector3d relative = new Vector3d();
    private final Vector3d other = new Vector3d();
    private final Vector3d impulse = new Vector3d();

    void prepare(List<Manifold> manifolds) {
        for (Manifold m : manifolds) {
            for (Contact c : m.contacts) {
                c.armB.set(c.point).sub(m.b.position());
                m.b.orientation().transformInverse(c.armB, c.localB);
                double k = m.b.inverseEffectiveMass(c.normal, c.armB);
                if (m.a != null) {
                    c.armA.set(c.point).sub(m.a.position());
                    m.a.orientation().transformInverse(c.armA, c.localA);
                    k += m.a.inverseEffectiveMass(c.normal, c.armA);
                } else {
                    c.armA.set(c.point);
                }
                c.normalMass = 1.0 / k;
                c.baseSeparation = c.separation;
                c.approachSpeed = relativeVelocity(m, c).dot(c.normal);
                c.maxNormalImpulse = 0.0;
            }
        }
    }

    /** Um subpasso: forcas, contatos, movimento e relaxamento. */
    void substep(List<RigidBody> bodies, List<Manifold> manifolds, double h) {
        substep(bodies, manifolds, List.of(), h);
    }

    /** Um subpasso com as ligacoes entre corpos resolvidas junto com os contatos. */
    void substep(List<RigidBody> bodies, List<Manifold> manifolds, List<Link> links, double h) {
        for (RigidBody b : bodies) {
            b.integrateVelocities(h);
        }
        for (Manifold m : manifolds) {
            for (Contact c : m.contacts) { // repete os impulsos do subpasso anterior: boa estimativa inicial
                impulse.set(c.friction).fma(c.normalImpulse, c.normal);
                apply(m, c);
            }
        }
        links.forEach(l -> l.joint().startSubstep());
        for (int i = 0; i < ITERATIONS; i++) {
            solve(manifolds, h, true);
            links.forEach(l -> l.joint().solve(l.a(), l.b(), h, true));
        }
        for (RigidBody b : bodies) {
            b.integratePose(h);
        }
        for (Manifold m : manifolds) {
            for (Contact c : m.contacts) {
                follow(m, c);
            }
        }
        links.forEach(l -> l.joint().startSubstep());
        for (int i = 0; i < RELAX_ITERATIONS; i++) {
            solve(manifolds, h, false);
            links.forEach(l -> l.joint().solve(l.a(), l.b(), h, false));
        }
    }

    /** Atualiza bracos e distancia com o movimento dos corpos. */
    private void follow(Manifold m, Contact c) {
        m.b.orientation().transform(c.localB, c.armB);
        relative.set(c.armB).add(m.b.position());
        if (m.a != null) {
            m.a.orientation().transform(c.localA, c.armA);
            other.set(c.armA).add(m.a.position());
        } else {
            other.set(c.armA);
        }
        c.separation = c.baseSeparation + (relative.x - other.x) * c.normal.x + (relative.y - other.y) * c.normal.y
                + (relative.z - other.z) * c.normal.z;
        // acao e reacao no MESMO ponto, no meio dos dois: assim o momento angular se conserva
        relative.add(other).mul(0.5);
        c.armB.set(relative).sub(m.b.position());
        if (m.a != null) {
            c.armA.set(relative).sub(m.a.position());
        }
    }

    private void solve(List<Manifold> manifolds, double h, boolean correct) {
        double hertz = Math.min(CONTACT_HERTZ, 0.25 / h);
        double omega = 2.0 * Math.PI * hertz;
        double a1 = 2.0 * DAMPING_RATIO + h * omega;
        double a2 = h * omega * a1;
        double a3 = 1.0 / (1.0 + a2);
        for (Manifold m : manifolds) {
            for (Contact c : m.contacts) {
                double bias = 0.0;
                double massScale = 1.0;
                double impulseScale = 0.0;
                if (c.separation > 0.0) {
                    bias = c.separation / h; // ainda longe: so impede de atravessar
                } else if (correct) {
                    bias = Math.max(omega / a1 * Math.min(0.0, c.separation + SLOP), -MAX_PUSH_SPEED);
                    massScale = a2 * a3;
                    impulseScale = a3;
                }
                double vn = relativeVelocity(m, c).dot(c.normal);
                double wanted = c.normalImpulse - c.normalMass * massScale * (vn + bias) - impulseScale * c.normalImpulse;
                double total = Math.max(0.0, wanted);
                if (total == 0.0 && c.normalImpulse == 0.0 && c.friction.x == 0.0 && c.friction.y == 0.0 && c.friction.z == 0.0) {
                    continue; // nao se tocam: nada a empurrar nem a raspar
                }
                impulse.set(c.normal).mul(total - c.normalImpulse);
                c.normalImpulse = total;
                c.maxNormalImpulse = Math.max(c.maxNormalImpulse, total);
                apply(m, c);
                rub(m, c);
            }
        }
    }

    /** Atrito de Coulomb: anula o deslizamento, limitado pelo cone mu·N. */
    private void rub(Manifold m, Contact c) {
        relativeVelocity(m, c).fma(-relative.dot(c.normal), c.normal);
        double speed = relative.length();
        if (speed > 1.0e-12) {
            relative.mul(1.0 / speed);
            double k = m.b.inverseEffectiveMass(relative, c.armB) + (m.a == null ? 0.0 : m.a.inverseEffectiveMass(relative, c.armA));
            other.set(c.friction).fma(-speed / k, relative);
        } else {
            other.set(c.friction);
        }
        double limit = c.surface.friction() * c.normalImpulse;
        double length = other.length();
        if (length > limit) {
            other.mul(length > 0.0 ? limit / length : 0.0);
        }
        impulse.set(other).sub(c.friction);
        c.friction.set(other);
        apply(m, c);
    }

    /** Devolve parte da velocidade de impacto; depois dos subpassos, para nao brigar com a correcao. */
    void bounce(List<Manifold> manifolds) {
        for (int i = 0; i < BOUNCE_ITERATIONS; i++) {
            bounceOnce(manifolds);
        }
    }

    private void bounceOnce(List<Manifold> manifolds) {
        for (Manifold m : manifolds) {
            for (Contact c : m.contacts) {
                double e = c.surface.restitution();
                if (e == 0.0 || c.approachSpeed > -BOUNCE_THRESHOLD || c.maxNormalImpulse == 0.0) {
                    continue;
                }
                double vn = relativeVelocity(m, c).dot(c.normal);
                double total = Math.max(0.0, c.normalImpulse - c.normalMass * (vn + e * c.approachSpeed));
                impulse.set(c.normal).mul(total - c.normalImpulse);
                c.normalImpulse = total;
                apply(m, c);
            }
        }
    }

    /** Velocidade de B em relacao a A no contato. */
    private Vector3d relativeVelocity(Manifold m, Contact c) {
        m.b.angularVelocity().cross(c.armB, relative).add(m.b.velocity());
        if (m.a != null) {
            relative.sub(m.a.velocity()).sub(m.a.angularVelocity().cross(c.armA, new Vector3d()));
        }
        return relative;
    }

    private void apply(Manifold m, Contact c) {
        m.b.applyImpulseAt(impulse, c.armB);
        if (m.a != null) {
            m.a.applyImpulseAt(impulse.negate(), c.armA);
        }
    }
}
