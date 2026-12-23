package com.mechanica.thermal.transfer;

import com.mechanica.physics.math.SpdSolver;
import com.mechanica.thermal.ThermalEvent;
import com.mechanica.thermal.ThermalMath;
import com.mechanica.thermal.ThermalSpec;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * Integra um agrupamento conexo: {@code C_i dT_i/dt = P_i - soma G_ij (T_i - T_j) - Q_i(T_i)}.
 *
 * <p>Passo de Euler implicito (estavel para qualquer dt, sem criar extremos falsos), com subdivisao adaptativa e
 * extrapolacao de Richardson. O calor perdido e acumulado a partir dos fluxos, entao o balanco de energia fecha no
 * passo discreto. Corpo unico sem radiacao usa a solucao exata do Modulo 21.
 */
final class ThermalCluster {
    /** Diferenca maxima (K) entre um passo e dois meios passos. */
    static final double STEP_TOLERANCE_KELVIN = 0.05;
    /** Distancia ao regime (K) abaixo da qual o agrupamento adormece. */
    static final double SETTLED_KELVIN = 0.01;
    private static final int MAX_SUBDIVISIONS = 10;
    private static final int MAX_NEWTON = 200;
    private static final double NEWTON_TOLERANCE = 1.0e-11;
    private static final int MAX_CACHED_SOLVERS = 8;

    private record Step(double[] kelvin, double lostJoules) {}

    final ThermalNetwork.Body[] bodies;
    private final int n;
    private final double[] capacity;
    private final double[] power;
    /** Ligacoes a temperaturas fixas: condutancia total e soma(G·T). */
    private final double[] fixedG;
    private final double[] fixedGT;
    private final int[] ea;
    private final int[] eb;
    private final double[] eg;
    private final boolean linear;
    private final Map<Double, SpdSolver> solvers = new HashMap<>();
    private final double[] steady;
    double[] kelvin;
    private boolean settled;

    ThermalCluster(ThermalNetwork.Body[] bodies, double[] fixedG, double[] fixedGT, int[] ea, int[] eb, double[] eg) {
        this.bodies = bodies;
        this.n = bodies.length;
        this.fixedG = fixedG;
        this.fixedGT = fixedGT;
        this.ea = ea;
        this.eb = eb;
        this.eg = eg;
        this.capacity = new double[n];
        this.power = new double[n];
        this.kelvin = new double[n];
        boolean allLinear = true;
        for (int i = 0; i < n; i++) {
            capacity[i] = bodies[i].capacity;
            power[i] = bodies[i].power;
            kelvin[i] = bodies[i].kelvin;
            allLinear &= bodies[i].exchange.isLinear();
        }
        this.linear = allLinear;
        this.steady = computeSteady();
        updateSettled();
    }

    boolean settled() {
        return settled;
    }

    double inputWatts() {
        double sum = 0.0;
        for (double p : power) {
            sum += p;
        }
        return sum;
    }

    double lossWatts() {
        return lossWatts(kelvin);
    }

    private double lossWatts(double[] t) {
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            sum += fixedG[i] * t[i] - fixedGT[i] + bodies[i].exchange.heatLoss(t[i], bodies[i].ambient);
        }
        return sum;
    }

    /** Avanca {@code dt} segundos a partir de {@code start}; retorna o calor perdido (J) e acrescenta os eventos. */
    double advance(double start, double dt, List<ThermalEvent> events) {
        double lost = n == 1 && linear ? advanceExact(start, dt, events) : integrate(start, dt, 0, events);
        for (int i = 0; i < n; i++) {
            bodies[i].kelvin = kelvin[i];
        }
        updateSettled();
        return lost;
    }

    private double advanceExact(double start, double dt, List<ThermalEvent> events) {
        ThermalNetwork.Body b = bodies[0];
        double g = fixedG[0] + b.exchange.linearConductance();
        double ambient = g == 0.0 ? b.ambient : (fixedGT[0] + b.exchange.linearConductance() * b.ambient) / g;
        ThermalSpec spec = new ThermalSpec(capacity[0], g);
        double before = kelvin[0];
        double after = ThermalMath.temperatureAfter(spec, before, ambient, power[0], dt);
        for (double threshold : b.thresholds) {
            OptionalDouble t = ThermalMath.timeToReach(spec, before, ambient, power[0], threshold);
            if (t.isPresent() && t.getAsDouble() <= dt) {
                events.add(new ThermalEvent(b.id, threshold, threshold > before, start + t.getAsDouble()));
            }
        }
        kelvin[0] = after;
        return power[0] * dt - capacity[0] * (after - before);
    }

    private double integrate(double start, double dt, int depth, List<ThermalEvent> events) {
        Step whole = implicitStep(kelvin, dt);
        Step first = implicitStep(kelvin, 0.5 * dt);
        Step second = implicitStep(first.kelvin, 0.5 * dt);
        double error = 0.0;
        for (int i = 0; i < n; i++) {
            error = Math.max(error, Math.abs(whole.kelvin[i] - second.kelvin[i]));
        }
        if (error > STEP_TOLERANCE_KELVIN && depth < MAX_SUBDIVISIONS) {
            return integrate(start, 0.5 * dt, depth + 1, events)
                    + integrate(start + 0.5 * dt, 0.5 * dt, depth + 1, events);
        }
        double[] next = second.kelvin;
        double lost = first.lostJoules + second.lostJoules;
        double[] extrapolated = extrapolate(whole.kelvin, second.kelvin);
        if (extrapolated != null) {
            // combinacao linear de dois resultados que conservam energia tambem conserva
            next = extrapolated;
            lost = 2.0 * lost - whole.lostJoules;
        }
        collectEvents(kelvin, next, start, dt, events);
        kelvin = next;
        return lost;
    }

    /** Segunda ordem; nulo se sair da faixa fisica (abaixo do minimo ou, sem fontes, acima do maximo). */
    private double[] extrapolate(double[] whole, double[] halves) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        boolean sources = false;
        for (int i = 0; i < n; i++) {
            min = Math.min(min, kelvin[i]);
            max = Math.max(max, kelvin[i]);
            if (!bodies[i].exchange.isAdiabatic()) {
                min = Math.min(min, bodies[i].ambient);
                max = Math.max(max, bodies[i].ambient);
            }
            if (fixedG[i] > 0.0) {
                double t = fixedGT[i] / fixedG[i];
                min = Math.min(min, t);
                max = Math.max(max, t);
            }
            sources |= power[i] > 0.0;
        }
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            out[i] = 2.0 * halves[i] - whole[i];
            if (out[i] < min || (!sources && out[i] > max)) {
                return null;
            }
        }
        return out;
    }

    private Step implicitStep(double[] from, double dt) {
        double[] t = newton(from, dt);
        return new Step(t, dt * lossWatts(t));
    }

    /**
     * Resolve o balanco no fim do passo; {@code dt} infinito da o regime permanente. O residuo e uma M-matriz mais
     * termos diagonais convexos, entao depois da primeira iteracao Newton desce monotonicamente ate a solucao.
     */
    private double[] newton(double[] from, double dt) {
        double[] t = from.clone();
        for (int it = 0; it < MAX_NEWTON; it++) {
            double[] rhs = new double[n];
            for (int i = 0; i < n; i++) {
                rhs[i] = power[i] - fixedG[i] * t[i] + fixedGT[i]
                        - bodies[i].exchange.heatLoss(t[i], bodies[i].ambient) - capacity[i] / dt * (t[i] - from[i]);
            }
            for (int k = 0; k < eg.length; k++) {
                double flow = eg[k] * (t[ea[k]] - t[eb[k]]);
                rhs[ea[k]] -= flow;
                rhs[eb[k]] += flow;
            }
            double[] delta = solver(t, dt).solve(rhs);
            double relative = 0.0;
            for (int i = 0; i < n; i++) {
                t[i] += delta[i];
                relative = Math.max(relative, Math.abs(delta[i]) / Math.abs(t[i]));
            }
            if (linear || relative <= NEWTON_TOLERANCE) {
                return t;
            }
        }
        return t;
    }

    private SpdSolver solver(double[] t, double dt) {
        SpdSolver cached = linear ? solvers.get(dt) : null;
        if (cached != null) {
            return cached;
        }
        double[] diag = new double[n];
        for (int i = 0; i < n; i++) {
            diag[i] = capacity[i] / dt + fixedG[i] + bodies[i].exchange.heatLossSlope(t[i], bodies[i].ambient);
        }
        for (int k = 0; k < eg.length; k++) {
            diag[ea[k]] += eg[k];
            diag[eb[k]] += eg[k];
        }
        SpdSolver solver = new SpdSolver(n, diag, ea, eb, eg);
        if (linear) {
            if (solvers.size() >= MAX_CACHED_SOLVERS) {
                solvers.clear();
            }
            solvers.put(dt, solver);
        }
        return solver;
    }

    /** Regime permanente; nulo se nao existe (isolado recebendo calor: esquenta sem parar). */
    private double[] computeSteady() {
        boolean grounded = false;
        for (int i = 0; i < n; i++) {
            grounded |= fixedG[i] > 0.0 || !bodies[i].exchange.isAdiabatic();
        }
        if (grounded) {
            return newton(kelvin, Double.POSITIVE_INFINITY);
        }
        if (inputWatts() > 0.0) {
            return null;
        }
        double[] equal = new double[n];
        Arrays.fill(equal, ThermalMath.equilibriumTemperature(capacity, kelvin));
        return equal;
    }

    private void updateSettled() {
        settled = steady != null;
        for (int i = 0; settled && i < n; i++) {
            settled = Math.abs(kelvin[i] - steady[i]) <= SETTLED_KELVIN;
        }
    }

    private void collectEvents(double[] before, double[] after, double start, double dt, List<ThermalEvent> events) {
        for (int i = 0; i < n; i++) {
            for (double threshold : bodies[i].thresholds) {
                boolean rising = before[i] < threshold && after[i] >= threshold;
                boolean falling = before[i] > threshold && after[i] <= threshold;
                if (rising || falling) {
                    double fraction = (threshold - before[i]) / (after[i] - before[i]);
                    events.add(new ThermalEvent(bodies[i].id, threshold, rising, start + fraction * dt));
                }
            }
        }
    }
}
