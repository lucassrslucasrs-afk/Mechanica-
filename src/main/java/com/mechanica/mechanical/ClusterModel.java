package com.mechanica.mechanical;

import com.mechanica.physics.math.Integrators;
import com.mechanica.physics.power.LoadProfile;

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

    final ClusterTopology shape;
    final int n;
    private final double[] rho;
    private final NodeSpec[] specs;
    private final boolean hasSource;
    private final boolean anyPowered;
    final double jEff;
    final Steady steady;

    double omegaRef;
    boolean settled;
    /** Ha quanto tempo nenhuma fonte empurra (s). */
    double idleSeconds;

    /** Nos com fonte. */
    private final int[] sources;
    // cargas e atrito de cada peca rigida, refletidos ao eixo de referencia: a + b |w| + c w²
    private final double[] constant;
    private final double[] linear;
    private final double[] quadratic;

    // resultado do ultimo net()
    private final double[] torque;
    private final double[] loss;

    // estados calculados so para quem pergunta
    private final NodeState[] cache;
    private final int[] cachedAt;
    private int moment = 1;
    private ClusterStatus shownStatus;
    private double shownDirection;
    private boolean shownAtRest;

    ClusterModel(ClusterTopology shape, NodeSpec[] specs) {
        this.shape = shape;
        this.n = shape.size();
        this.rho = shape.rho;
        this.specs = specs;
        this.constant = new double[shape.pieces()];
        this.linear = new double[shape.pieces()];
        this.quadratic = new double[shape.pieces()];
        this.torque = new double[shape.pieces()];
        this.loss = new double[shape.pieces()];
        this.cache = new NodeState[n];
        this.cachedAt = new int[n];
        boolean powered = false;
        double j = 0.0;
        int count = 0;
        for (int i = 0; i < n; i++) {
            NodeSpec s = specs[i];
            double r = Math.abs(rho[i]);
            LoadProfile load = s.effectiveLoad();
            if (load != null) {
                int g = shape.piece[i];
                constant[g] += r * load.staticTorque();
                linear[g] += r * r * load.viscous();
                quadratic[g] += r * r * r * load.quadratic();
            }
            if (s.source() != null) {
                count++;
                powered |= s.inputPowerWatts() > 0.0;
            }
            j += s.inertiaKgM2() * r * r;
        }
        this.sources = new int[count];
        for (int i = 0, k = 0; k < count; i++) {
            if (specs[i].source() != null) {
                sources[k++] = i;
            }
        }
        this.hasSource = count > 0;
        this.anyPowered = powered;
        this.jEff = j;
        this.steady = shape.conflict ? new Steady(0.0, 0, false, false) : computeSteady();
        refresh();
    }

    ClusterStatus status() {
        if (shape.conflict) {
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

    /** Torque da fonte de um no a esta velocidade de referencia. */
    private double sourceTorque(int i, double w) {
        NodeSpec s = specs[i];
        return s.driveSign() * s.source().availableTorque(s.driveSign() * rho[i] * w, s.inputPowerWatts());
    }

    /**
     * Torque liquido refletido N(omega_ref); {@code d} e o sentido do movimento (ou da tendencia, se parado). O atrito segue
     * {@code d}, fixo durante um passo, e nao o sinal instantaneo.
     */
    private double net(double w, double d) {
        double speed = Math.abs(w);
        for (int g = 0; g < torque.length; g++) {
            torque[g] = -d * (constant[g] + (linear[g] + quadratic[g] * speed) * speed);
        }
        for (int i : sources) {
            torque[shape.piece[i]] += rho[i] * sourceTorque(i, w);
        }
        for (int g = torque.length - 1; g >= 1; g--) {
            boolean forward = torque[g] * d >= 0.0;
            double eta = shape.efficiency[g];
            loss[g] = Math.abs(torque[g] * w) * (forward ? 1.0 - eta : 1.0 / eta - 1.0);
            torque[shape.parentPiece[g]] += (forward ? eta : 1.0 / eta) * torque[g];
        }
        return torque[0];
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
        for (int i : sources) {
            double dr = specs[i].driveSign() * rho[i];
            if (dr * s > 0.0) {
                uMax = Math.max(uMax, specs[i].source().noLoadOmega() / Math.abs(dr));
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
                if (mid == lo || mid == hi) {
                    break; // chegou ao limite dos numeros
                }
                if (s * net(s * mid, s) >= 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
            u = lo;
        }
        double w = s * u;
        boolean overload = false;
        for (int i : sources) {
            overload |= specs[i].driveSign() * sourceTorque(i, w) > specs[i].source().ratedTorque() * (1.0 + 1e-9);
        }
        return new Steady(w, s, false, overload);
    }

    /** A velocidade mudou: os estados serao recalculados quando alguem perguntar. */
    private void refresh() {
        moment++;
        shownStatus = status();
        shownAtRest = shape.conflict || omegaRef == 0.0 && (shownStatus == ClusterStatus.IDLE || shownStatus == ClusterStatus.UNPOWERED
                || shownStatus == ClusterStatus.STALLED);
        if (!shownAtRest) {
            shownDirection = omegaRef != 0.0 ? Math.signum(omegaRef) : steady.direction();
            net(omegaRef, shownDirection);
        }
    }

    double omega(int i) {
        return shownAtRest ? 0.0 : rho[i] * omegaRef;
    }

    /** Estado de um no depois do ultimo passo. */
    NodeState state(int i) {
        if (cachedAt[i] != moment) {
            cachedAt[i] = moment;
            cache[i] = shownAtRest ? NodeState.atRest(shownStatus) : moving(i);
        }
        return cache[i];
    }

    private NodeState moving(int i) {
        double w = rho[i] * omegaRef;
        double t = specs[i].source() == null ? 0.0 : sourceTorque(i, omegaRef);
        LoadProfile load = specs[i].effectiveLoad();
        if (load != null) {
            t -= Math.signum(rho[i]) * shownDirection * load.requiredTorque(Math.abs(w));
        }
        int g = shape.piece[i];
        return new NodeState(w, t, t * w, shownStatus, g > 0 && shape.head[g] == i ? loss[g] : 0.0);
    }

    /** Verdadeiro se alguma fonte recebe potencia agora. */
    boolean powered() {
        return anyPowered;
    }

    /** Freio de quem ficou sem fonte, depois do passo: some uma parte da rotacao e mais um tanto fixo, e o eixo para de vez. */
    void brake(IdleBrake brake, double dt) {
        if (anyPowered || omegaRef == 0.0) {
            idleSeconds = 0.0;
            return;
        }
        settled = false; // sem atrito tambem precisa parar
        idleSeconds += dt;
        if (idleSeconds > brake.graceSeconds()) {
            omegaRef = brake.slow(omegaRef, dt);
            settled = omegaRef == 0.0;
            refresh();
        }
    }

    /** Comeca nesta velocidade de referencia. */
    void start(double omega) {
        omegaRef = omega;
        refresh();
    }

    /** Travado por ligacoes incompativeis. */
    void jam() {
        settled = true;
        start(0.0);
    }

    /** Define a velocidade como a de regime (modo quase-estatico). */
    void settleToSteady() {
        settled = true;
        start(steady.omega());
    }

    /**
     * Avanca {@code dt} s da dinamica. Retorna true se o estado mudou. Marca o agrupamento como "em regime"
     * quando o torque liquido some ou quando nao ha como se mover (travado/parado).
     */
    boolean advance(double dt) {
        boolean moved = step(dt);
        if (moved) {
            refresh();
        }
        return moved;
    }

    private boolean step(double dt) {
        if (settled) {
            return false;
        }
        if (shape.conflict) {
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
