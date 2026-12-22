package com.mechanica.mechanical;

import com.mechanica.physics.math.Integrators;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.TorqueSource;
import java.util.List;

/**
 * Modelo de um agrupamento de nos acoplados (uma arvore geradora BFS com razoes {@code rho_i = omega_i / omega_ref}).
 *
 * <p>Todos os torques sao refletidos ao eixo de referencia. Perdas: a potencia que atravessa cada ligacao e
 * multiplicada por {@code eta} no sentido normal (do lado que fornece para o que absorve), isto e, se a
 * subarvore filha fornece potencia o pai recebe {@code eta x P}; se absorve, o pai precisa fornecer {@code P / eta}.
 * A perda de cada ligacao e a diferenca. Dinamica: {@code J_ef · d(omega_ref)/dt = N(omega_ref)}, com
 * {@code J_ef = sum J_i rho_i²} e {@code N} o torque liquido refletido (fontes - cargas - atrito - perdas).
 *
 * <p>Nao e thread-safe (usa vetores de trabalho internos).
 */
final class ClusterModel {
    /** Torque liquido refletido abaixo do qual o agrupamento e considerado em regime (N·m). */
    static final double SETTLE_TORQUE = 1.0e-9;
    private static final int ITERATIONS = 200;

    record Steady(double omega, int direction, boolean stalled, boolean overload) {}

    final List<Integer> ids;
    final int n;
    private final double[] rho;
    private final int[] parent;
    private final double[] eta;
    private final NodeSpec[] specs;
    private final LoadProfile[] loads;
    private final boolean conflict;
    private final boolean hasSource;
    private final boolean anyPowered;
    final double jEff;
    final Steady steady;

    double omegaRef;
    boolean settled;

    // vetores de trabalho
    private final double[] nodeTorque;
    private final double[] q;
    private final double[] loss;

    ClusterModel(List<Integer> ids, double[] rho, int[] parent, double[] eta, NodeSpec[] specs, boolean conflict) {
        this.ids = ids;
        this.n = ids.size();
        this.rho = rho;
        this.parent = parent;
        this.eta = eta;
        this.specs = specs;
        this.conflict = conflict;
        this.loads = new LoadProfile[n];
        boolean src = false;
        boolean powered = false;
        double j = 0.0;
        for (int i = 0; i < n; i++) {
            loads[i] = specs[i].effectiveLoad();
            if (specs[i].source() != null) {
                src = true;
                powered |= specs[i].inputPowerWatts() > 0.0;
            }
            j += specs[i].inertiaKgM2() * rho[i] * rho[i];
        }
        this.hasSource = src;
        this.anyPowered = powered;
        this.jEff = j;
        this.nodeTorque = new double[n];
        this.q = new double[n];
        this.loss = new double[n];
        this.steady = conflict ? new Steady(0.0, 0, false, false) : computeSteady();
    }

    ClusterStatus status() {
        if (conflict) {
            return ClusterStatus.JAMMED;
        }
        if (!hasSource) {
            return ClusterStatus.IDLE;
        }
        if (!anyPowered) {
            return ClusterStatus.UNPOWERED;
        }
        if (steady.stalled()) {
            return ClusterStatus.STALLED;
        }
        return steady.overload() ? ClusterStatus.OVERLOAD : ClusterStatus.NORMAL;
    }

    /** Momento angular refletido ao eixo de referencia: sum J_i rho_i omega_i (kg·m²/s por rad/s de referencia). */
    static double projectOmega(double[] rho, NodeSpec[] specs, double[] nodeOmega, double jEff) {
        double num = 0.0;
        for (int i = 0; i < rho.length; i++) {
            num += specs[i].inertiaKgM2() * rho[i] * nodeOmega[i];
        }
        return num / jEff;
    }

    /** Torque liquido refletido N(omega_ref); {@code d} e o sentido do movimento (ou da tendencia, se parado). */
    private double net(double w, double d) {
        for (int i = 0; i < n; i++) {
            double wi = rho[i] * w;
            double t = 0.0;
            TorqueSource src = specs[i].source();
            if (src != null) {
                t += specs[i].driveSign() * src.availableTorque(specs[i].driveSign() * wi, specs[i].inputPowerWatts());
            }
            LoadProfile l = loads[i];
            if (l != null) {
                // o sentido do atrito segue o sentido do movimento d (fixo durante um passo), nao o sinal instantaneo
                t -= Math.signum(rho[i]) * d * l.requiredTorque(Math.abs(wi));
            }
            nodeTorque[i] = t;
            q[i] = rho[i] * t;
        }
        for (int i = n - 1; i >= 1; i--) {
            boolean forward = q[i] * d >= 0.0;
            double factor = forward ? eta[i] : 1.0 / eta[i];
            loss[i] = Math.abs(q[i] * w) * (forward ? 1.0 - eta[i] : 1.0 / eta[i] - 1.0);
            q[parent[i]] += factor * q[i];
        }
        loss[0] = 0.0;
        return q[0];
    }

    private Steady computeSteady() {
        if (!hasSource || !anyPowered) {
            return new Steady(0.0, 0, false, false);
        }
        int s = 0;
        if (net(0.0, 1.0) > 0.0) {
            s = 1;
        } else if (-net(0.0, -1.0) > 0.0) {
            s = -1;
        }
        if (s == 0) {
            return new Steady(0.0, 0, true, false);
        }
        double uMax = 0.0;
        for (int i = 0; i < n; i++) {
            TorqueSource src = specs[i].source();
            if (src != null) {
                double dr = specs[i].driveSign() * rho[i];
                if (dr * s > 0.0) {
                    uMax = Math.max(uMax, src.noLoadOmega() / Math.abs(dr));
                }
            }
        }
        double u;
        if (s * net(s * uMax, s) >= 0.0) {
            u = uMax;
        } else {
            double lo = 0.0;
            double hi = uMax;
            for (int k = 0; k < ITERATIONS; k++) {
                double mid = 0.5 * (lo + hi);
                if (s * net(s * mid, s) >= 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
            u = lo;
        }
        double w = s * u;
        net(w, s);
        boolean overload = false;
        for (int i = 0; i < n; i++) {
            TorqueSource src = specs[i].source();
            if (src != null) {
                double t = src.availableTorque(specs[i].driveSign() * rho[i] * w, specs[i].inputPowerWatts());
                overload |= t > src.ratedTorque() * (1.0 + 1e-9);
            }
        }
        return new Steady(w, s, false, overload);
    }

    /** Estados dos nos para a velocidade de referencia atual. */
    NodeState[] states() {
        ClusterStatus st = status();
        NodeState[] out = new NodeState[n];
        boolean atRest = omegaRef == 0.0 && (conflict || st == ClusterStatus.IDLE || st == ClusterStatus.UNPOWERED
                || st == ClusterStatus.STALLED);
        if (conflict || atRest) {
            for (int i = 0; i < n; i++) {
                out[i] = NodeState.atRest(st);
            }
            return out;
        }
        double d = omegaRef != 0.0 ? Math.signum(omegaRef) : steady.direction();
        net(omegaRef, d);
        for (int i = 0; i < n; i++) {
            double wi = rho[i] * omegaRef;
            out[i] = new NodeState(wi, nodeTorque[i], nodeTorque[i] * wi, st, loss[i]);
        }
        return out;
    }

    /** Define a velocidade como a de regime (modo quase-estatico). */
    void settleToSteady() {
        omegaRef = steady.omega();
        settled = true;
    }

    /**
     * Avanca {@code dt} s da dinamica. Retorna true se o estado mudou. Marca o agrupamento como "em regime"
     * quando o torque liquido some ou quando nao ha como se mover (travado/parado).
     */
    boolean advance(double dt) {
        if (settled) {
            return false;
        }
        if (conflict) {
            settled = true;
            return false;
        }
        if (jEff <= 0.0) {
            settleToSteady();
            return true;
        }
        double w = omegaRef;
        if (w == 0.0 && steady.direction() == 0) {
            settled = true; // nada o poe em movimento
            return false;
        }
        // sentido do movimento fixo durante o passo: evita que a RK4 veja o atrito inverter no meio do passo
        final double dir = w != 0.0 ? Math.signum(w) : steady.direction();
        double next = Integrators.rk4((t, y) -> net(y, dir) / jEff, 0.0, w, dt);
        if (w != 0.0 && w * next <= 0.0) {
            next = 0.0; // atrito nao inverte o movimento: o eixo para
        }
        omegaRef = next;
        if (next == 0.0) {
            // parou: so continua se houver torque para partir
            if (steady.direction() == 0) {
                settled = true;
            }
            return true;
        }
        double nNow = net(next, Math.signum(next));
        if (Math.abs(nNow) <= SETTLE_TORQUE) {
            settled = true;
        }
        return true;
    }
}
