package com.mechanica.physics.collision;

import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Ligacao entre dois corpos (ou um corpo e um ponto fixo do mundo), resolvida junto com os contatos, nos mesmos subpassos e
 * com a mesma restricao "macia" (uma mola muito amortecida): corrige a distancia sem injetar energia.
 *
 * <p>Tres tipos, todos com a mesma conta de uma distancia ao longo de uma direcao:
 * <ul>
 *   <li>{@link Kind#ROPE cabo}: so puxa, e so quando esticado (frouxo, nao faz nada). Um guincho muda o comprimento.</li>
 *   <li>{@link Kind#SPRING mola}: comprimento de repouso, rigidez (N/m) e amortecimento (N·s/m) de verdade. Vira uma restricao
 *   macia de frequencia {@code sqrt(k/m)/2π}, que e exatamente a mola, so que estavel em qualquer passo.</li>
 *   <li>{@link Kind#HITCH engate}: os dois pontos juntos, girando livre (uma bola de reboque). Resolvido nos tres eixos.</li>
 * </ul>
 *
 * <p>Toda ligacao tem uma forca maxima: passou dela (cabo arrebentando, imã soltando), {@link #broken()} fica verdadeiro e ela
 * para de agir.
 */
public final class Joint {
    public enum Kind { ROPE, ROD, SPRING, HITCH }

    /** Restricoes rigidas (cabo esticado, engate): tao firmes quanto os contatos. */
    private static final double RIGID_HERTZ = 30.0;
    private static final double RIGID_DAMPING = 1.0;
    private static final double MAX_PUSH_SPEED = 3.0;
    /** Esticada tolerada de um cabo antes de corrigir (m): mantem o cabo tenso de um passo ao outro sem quicar. */
    private static final double SLOP = 0.005;

    private final Kind kind;
    final int a;
    final int b;
    /** Pontos de ancoragem no corpo (coordenadas locais) ou no mundo, se o corpo e o terreno (id 0). */
    private final Vector3d localA;
    private final Vector3d localB;
    private double length;
    private final double stiffness;
    private final double damping;
    private final double maxForce;
    private boolean broken;
    /** Impulso acumulado no subpasso, por eixo (o cabo e a mola usam so o primeiro). */
    private final double[] accumulated = new double[3];
    private double lastForce;

    private Joint(Kind kind, int a, Vector3dc localA, int b, Vector3dc localB, double length, double stiffness, double damping, double maxForce) {
        if (b <= 0) {
            throw new IllegalArgumentException("o corpo B precisa existir");
        }
        this.kind = kind;
        this.a = a;
        this.b = b;
        this.localA = new Vector3d(localA);
        this.localB = new Vector3d(localB);
        this.length = length;
        this.stiffness = stiffness;
        this.damping = damping;
        this.maxForce = maxForce;
    }

    /** Cabo de comprimento {@code length} (m). {@code a} = 0 prende num ponto do mundo. */
    public static Joint rope(int a, Vector3dc anchorA, int b, Vector3dc anchorB, double length, double maxForce) {
        return new Joint(Kind.ROPE, a, anchorA, b, anchorB, Math.max(0.0, length), 0.0, 0.0, maxForce);
    }

    /** Barra de reboque: comprimento fixo, puxa e empurra, as pontas giram livres. */
    public static Joint rod(int a, Vector3dc anchorA, int b, Vector3dc anchorB, double length, double maxForce) {
        return new Joint(Kind.ROD, a, anchorA, b, anchorB, Math.max(0.0, length), 0.0, 0.0, maxForce);
    }

    /** Mola de repouso {@code rest} (m), rigidez (N/m) e amortecimento (N·s/m). */
    public static Joint spring(int a, Vector3dc anchorA, int b, Vector3dc anchorB, double rest, double stiffness, double damping, double maxForce) {
        return new Joint(Kind.SPRING, a, anchorA, b, anchorB, Math.max(0.0, rest), stiffness, damping, maxForce);
    }

    /** Engate de bola: os dois pontos juntos. */
    public static Joint hitch(int a, Vector3dc anchorA, int b, Vector3dc anchorB, double maxForce) {
        return new Joint(Kind.HITCH, a, anchorA, b, anchorB, 0.0, 0.0, 0.0, maxForce);
    }

    public Kind kind() {
        return kind;
    }

    public int bodyA() {
        return a;
    }

    public int bodyB() {
        return b;
    }

    public double length() {
        return length;
    }

    /** Guincho: muda o comprimento do cabo (ou o repouso da mola). */
    public void setLength(double meters) {
        length = Math.max(0.0, meters);
    }

    public boolean broken() {
        return broken;
    }

    /** Forca que a ligacao fez no ultimo passo (N): o que um dinamometro no cabo leria. */
    public double force() {
        return lastForce;
    }

    // ---------- conta ----------

    private final Vector3d pa = new Vector3d();
    private final Vector3d pb = new Vector3d();
    private final Vector3d armA = new Vector3d();
    private final Vector3d armB = new Vector3d();
    private final Vector3d dir = new Vector3d();
    private final Vector3d va = new Vector3d();
    private final Vector3d vb = new Vector3d();
    private final Vector3d imp = new Vector3d();
    private double stepImpulse;
    private boolean solved;

    private void points(RigidBody A, RigidBody B) {
        if (A == null) {
            pa.set(localA);
            armA.zero();
        } else {
            A.toWorld(localA, pa);
            armA.set(pa).sub(A.position());
        }
        B.toWorld(localB, pb);
        armB.set(pb).sub(B.position());
    }

    private double relativeSpeed(RigidBody A, RigidBody B, Vector3dc n) {
        B.velocityAt(pb, vb);
        if (A != null) {
            A.velocityAt(pa, va);
        } else {
            va.zero();
        }
        return vb.sub(va).dot(n);
    }

    private void push(RigidBody A, RigidBody B, Vector3dc n, double lambda) {
        imp.set(n).mul(lambda);
        B.applyImpulseAt(imp, armB);
        if (A != null) {
            imp.negate();
            A.applyImpulseAt(imp, armA);
        }
    }

    /** Comeco de um passo: esquece a forca do passo anterior. */
    void begin() {
        stepImpulse = 0.0;
        solved = false;
    }

    /** Fim de um passo de {@code dt}: mede a forca e arrebenta se passou do limite. */
    void end(double dt) {
        if (!solved) {
            return; // as duas pontas dormem: a forca e a de quando pararam
        }
        lastForce = stepImpulse / dt;
        if (maxForce > 0.0 && lastForce > maxForce) {
            broken = true;
        }
    }

    /** Subpasso: mola como forca (antes de tudo), restricoes com impulsos. */
    void solve(RigidBody A, RigidBody B, double h, boolean correct) {
        if (broken) {
            return;
        }
        solved = true;
        points(A, B);
        switch (kind) {
            case ROPE -> axis(A, B, h, correct, 0, true);
            case ROD -> axis(A, B, h, correct, 0, false);
            case SPRING -> spring(A, B, h, correct);
            case HITCH -> {
                for (int i = 0; i < 3; i++) {
                    axisFixed(A, B, h, correct, i);
                }
            }
        }
    }

    /** Distancia entre os pontos ao longo da linha que os une. {@code pullOnly}: so quando esticado. */
    private void axis(RigidBody A, RigidBody B, double h, boolean correct, int slot, boolean pullOnly) {
        dir.set(pb).sub(pa);
        double d = dir.length();
        if (d < 1.0e-9) {
            return;
        }
        dir.div(d);
        double c = d - length; // positivo: esticado alem do comprimento
        rigid(A, B, h, correct, slot, dir, c, pullOnly);
    }

    private void axisFixed(RigidBody A, RigidBody B, double h, boolean correct, int i) {
        dir.set(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0);
        double c = i == 0 ? pb.x - pa.x : i == 1 ? pb.y - pa.y : pb.z - pa.z;
        rigid(A, B, h, correct, i, dir, c, false);
    }

    private void rigid(RigidBody A, RigidBody B, double h, boolean correct, int slot, Vector3dc n, double c, boolean pullOnly) {
        double k = B.inverseEffectiveMass(n, armB) + (A == null ? 0.0 : A.inverseEffectiveMass(n, armA));
        if (k <= 0.0) {
            return;
        }
        double mass = 1.0 / k;
        double hertz = Math.min(RIGID_HERTZ, 0.25 / h);
        double omega = 2.0 * Math.PI * hertz;
        double a1 = 2.0 * RIGID_DAMPING + h * omega;
        double a2 = h * omega * a1;
        double a3 = 1.0 / (1.0 + a2);
        double bias = 0.0;
        double massScale = 1.0;
        double impulseScale = 0.0;
        if (pullOnly && c < 0.0) {
            bias = c / h; // frouxo: pode ir ate esticar neste subpasso, como um contato ainda longe (sem mola, sem quique)
        } else if (correct) {
            bias = Math.clamp(omega / a1 * Math.max(0.0, c - SLOP) * (pullOnly ? 1.0 : 0.0) + (pullOnly ? 0.0 : omega / a1 * c), -MAX_PUSH_SPEED, MAX_PUSH_SPEED);
            massScale = a2 * a3;
            impulseScale = a3;
        }
        double v = relativeSpeed(A, B, n);
        double lambda = -mass * massScale * (v + bias) - impulseScale * accumulated[slot];
        double old = accumulated[slot];
        double total = old + lambda;
        if (pullOnly) {
            total = Math.min(0.0, total); // cabo so puxa B para A (impulso contra a direcao de A para B)
        }
        accumulated[slot] = total;
        lambda = total - old;
        push(A, B, n, lambda);
        stepImpulse += Math.abs(lambda);
    }

    /**
     * A mola como restricao macia com a frequencia e o amortecimento dela (a forma estavel de Box2D): k e c viram hertz e
     * razao de amortecimento com a massa efetiva das duas pontas.
     */
    private void spring(RigidBody A, RigidBody B, double h, boolean correct) {
        dir.set(pb).sub(pa);
        double d = dir.length();
        if (d < 1.0e-9) {
            return;
        }
        dir.div(d);
        double kInv = B.inverseEffectiveMass(dir, armB) + (A == null ? 0.0 : A.inverseEffectiveMass(dir, armA));
        if (kInv <= 0.0 || !correct) {
            return; // a mola nao tem passada de relaxamento: ela e a propria correcao
        }
        double mass = 1.0 / kInv;
        double omega = Math.sqrt(stiffness / mass);
        double zeta = damping / (2.0 * Math.sqrt(stiffness * mass));
        double a1 = 2.0 * zeta + h * omega;
        double a2 = h * omega * a1;
        double a3 = 1.0 / (1.0 + a2);
        double c = d - length;
        double bias = omega / a1 * c;
        double v = relativeSpeed(A, B, dir);
        double lambda = -mass * a2 * a3 * (v + bias) - a3 * accumulated[0];
        accumulated[0] += lambda;
        push(A, B, dir, lambda);
        stepImpulse += Math.abs(lambda);
    }

    /** Comeco de um subpasso: o impulso acumulado nao passa de um subpasso ao outro. */
    void startSubstep() {
        accumulated[0] = 0.0;
        accumulated[1] = 0.0;
        accumulated[2] = 0.0;
    }
}
