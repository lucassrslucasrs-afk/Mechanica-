package com.mechanica.fluid;

import com.mechanica.physics.math.SpdSolver;
import java.util.Arrays;
import java.util.List;

/**
 * Agrupamento de nos ligados por tubos abertos. Cada passo resolve, por Euler implicito, a conservacao de massa em
 * todos os nos: {@code (m_i(phi_i) - m_i_antigo)/dt + soma das vazoes que saem = 0}.
 *
 * <p>Massa e vazao crescem com o potencial, entao o sistema e o gradiente de uma funcao convexa: Newton com busca em
 * linha converge de qualquer partida. A massa nova sai das vazoes, e o que deixa um no entra no outro.
 */
final class FluidCluster {
    static final double MAX_STEP_SECONDS = 0.25;
    private static final int MAX_SUBSTEPS = 400;
    private static final int MAX_NEWTON = 200;
    private static final int MAX_BISECTIONS = 60;
    /** Vazao (kg/s) abaixo da qual o agrupamento e considerado parado. */
    static final double STILL_KG_PER_S = 1.0e-6;
    private static final double RESIDUAL_ABSOLUTE = 1.0e-9;
    private static final double RESIDUAL_RELATIVE = 1.0e-10;
    /**
     * Armazenamento ficticio (kg por unidade de potencial) usado SO na direcao de busca: um no vazio ou cheio com as
     * retencoes fechadas nao tem derivada, e a direcao seria infinita. Nao altera a solucao.
     */
    private static final double VIRTUAL_STORAGE_LIQUID = 1.0e-10;
    private static final double VIRTUAL_STORAGE_GAS = 1.0e-15;
    /** Variacao relativa do potencial abaixo da qual so resta arredondamento. */
    private static final double ROUNDING = 1.0e-14;
    private static final int MAX_MIXING_SWEEPS = 10_000;
    private static final double MIXING_TOLERANCE = 1.0e-13;

    /** So os nos com incognita; contornos ficam nas pontas dos tubos. */
    final List<FluidNode> nodes;
    final List<FluidPipe> pipes;
    private final int n;
    private final int[] from;
    private final int[] to;
    private FlowLaw[] laws;
    private boolean still;
    /** Massa e energia (m c T) recebidas de contornos no ultimo avanco. */
    double boundaryKg;
    double boundaryJoules;
    /** Passos do ultimo avanco em que o solver parou no limite de iteracoes. */
    int unconverged;

    /** @param from indice do no de entrada de cada tubo, ou -1 se for contorno; idem {@code to} */
    FluidCluster(List<FluidNode> nodes, List<FluidPipe> pipes, int[] from, int[] to) {
        this.nodes = nodes;
        this.pipes = pipes;
        this.n = nodes.size();
        this.from = from;
        this.to = to;
        this.still = pipes.isEmpty();
    }

    boolean still() {
        return still;
    }

    void advance(double seconds) {
        boundaryKg = 0.0;
        boundaryJoules = 0.0;
        unconverged = 0;
        int steps = (int) Math.min(MAX_SUBSTEPS, Math.ceil(seconds / MAX_STEP_SECONDS));
        for (int i = 0; i < steps && !still; i++) {
            step(seconds / steps);
        }
    }

    private void step(double dt) {
        int m = pipes.size();
        laws = new FlowLaw[m];
        for (int k = 0; k < m; k++) {
            laws[k] = pipes.get(k).law();
        }
        double[] phi = new double[n];
        for (int i = 0; i < n; i++) {
            phi[i] = nodes.get(i).potential;
        }
        double[] flow = solve(phi, dt);
        double[] change = new double[n];
        double max = 0.0;
        for (int k = 0; k < m; k++) {
            FluidPipe p = pipes.get(k);
            p.massFlow = flow[k];
            max = Math.max(max, Math.abs(flow[k]));
            if (from[k] >= 0) {
                change[from[k]] -= flow[k] * dt;
            } else {
                boundaryKg += flow[k] * dt;
            }
            if (to[k] >= 0) {
                change[to[k]] += flow[k] * dt;
            } else {
                boundaryKg -= flow[k] * dt;
            }
        }
        mix(flow, dt);
        for (int i = 0; i < n; i++) {
            FluidNode node = nodes.get(i);
            node.potential = phi[i];
            // o residuo do solver pode deixar uma massa da ordem de 1e-9 kg abaixo de zero
            node.mass = node.tank.volumeM3() == 0.0 ? 0.0 : Math.max(0.0, node.mass + change[i]);
        }
        still = max < STILL_KG_PER_S;
        if (still) {
            pipes.forEach(p -> p.massFlow = 0.0);
        }
    }

    private double difference(int k, double[] phi) {
        double a = from[k] >= 0 ? phi[from[k]] : pipes.get(k).from.potential;
        double b = to[k] >= 0 ? phi[to[k]] : pipes.get(k).to.potential;
        return a - b;
    }

    private double[] flows(double[] phi) {
        double[] flow = new double[laws.length];
        for (int k = 0; k < flow.length; k++) {
            flow[k] = laws[k].flow(difference(k, phi));
        }
        return flow;
    }

    private double[] residual(double[] phi, double[] flow, double dt) {
        double[] r = new double[n];
        for (int i = 0; i < n; i++) {
            r[i] = (nodes.get(i).massAt(phi[i]) - nodes.get(i).mass) / dt;
        }
        for (int k = 0; k < flow.length; k++) {
            if (from[k] >= 0) {
                r[from[k]] += flow[k];
            }
            if (to[k] >= 0) {
                r[to[k]] -= flow[k];
            }
        }
        return r;
    }

    /** Ajusta {@code phi} ate a solucao e retorna as vazoes. */
    private double[] solve(double[] phi, double dt) {
        double[] flow = flows(phi);
        double[] r = residual(phi, flow, dt);
        for (int it = 0; it < MAX_NEWTON; it++) {
            if (converged(r, flow)) {
                break;
            }
            double[] direction = direction(phi, flow, r, dt);
            double slope = -dot(r, direction); // > 0: descida
            double low = 0.0;
            double high = Double.NaN;
            double alpha = 1.0;
            double[] next = null;
            for (int b = 0; b < MAX_BISECTIONS; b++) {
                next = new double[n];
                for (int i = 0; i < n; i++) {
                    next[i] = phi[i] + alpha * direction[i];
                }
                flow = flows(next);
                r = residual(next, flow, dt);
                double along = dot(r, direction); // derivada da funcao convexa nesta direcao
                if (along <= 0.5 * slope && (along >= -0.5 * slope || Double.isNaN(high))) {
                    break; // passou pouco do minimo, ou ainda desce com o passo inteiro
                }
                if (along > 0.0) {
                    high = alpha;
                } else {
                    low = alpha;
                }
                alpha = 0.5 * (low + high);
            }
            double moved = 0.0;
            for (int i = 0; i < n; i++) {
                moved = Math.max(moved, Math.abs(next[i] - phi[i]));
            }
            double size = maxAbs(next);
            System.arraycopy(next, 0, phi, 0, n);
            if (moved <= ROUNDING * size) {
                return flow;
            }
        }
        if (!converged(r, flow)) {
            unconverged++;
        }
        return flow;
    }

    private static boolean converged(double[] r, double[] flow) {
        return maxAbs(r) <= RESIDUAL_ABSOLUTE + RESIDUAL_RELATIVE * maxAbs(flow);
    }

    private double[] direction(double[] phi, double[] flow, double[] r, double dt) {
        double[] diag = new double[n];
        for (int i = 0; i < n; i++) {
            diag[i] = nodes.get(i).massSlope(phi[i]) / dt;
        }
        int inner = 0;
        double[] slope = new double[flow.length];
        for (int k = 0; k < flow.length; k++) {
            slope[k] = laws[k].slope(difference(k, phi), flow[k]);
            if (from[k] >= 0) {
                diag[from[k]] += slope[k];
            }
            if (to[k] >= 0) {
                diag[to[k]] += slope[k];
            }
            inner += from[k] >= 0 && to[k] >= 0 ? 1 : 0;
        }
        int[] ea = new int[inner];
        int[] eb = new int[inner];
        double[] eg = new double[inner];
        int e = 0;
        for (int k = 0; k < flow.length; k++) {
            if (from[k] >= 0 && to[k] >= 0) {
                ea[e] = from[k];
                eb[e] = to[k];
                eg[e++] = slope[k];
            }
        }
        double floor = (nodes.get(0).fluid.isGas() ? VIRTUAL_STORAGE_GAS : VIRTUAL_STORAGE_LIQUID) / dt;
        double[] rhs = new double[n];
        for (int i = 0; i < n; i++) {
            diag[i] += floor;
            rhs[i] = -r[i];
        }
        return new SpdSolver(n, diag, ea, eb, eg).solve(rhs);
    }

    /**
     * Transporte de calor pelo fluido: cada no fica na media ponderada entre o que tinha e o que entrou. Implicito, por
     * aproximacoes sucessivas; nenhuma temperatura sai da faixa das que participam.
     */
    private void mix(double[] flow, double dt) {
        double[] own = new double[n];
        double[] total = new double[n];
        double[] kelvin = new double[n];
        for (int i = 0; i < n; i++) {
            own[i] = nodes.get(i).mass;
            total[i] = own[i];
            kelvin[i] = nodes.get(i).kelvin;
        }
        for (int k = 0; k < flow.length; k++) {
            int into = flow[k] > 0.0 ? to[k] : from[k];
            if (into >= 0) {
                total[into] += Math.abs(flow[k]) * dt;
            }
        }
        double[] in = new double[n];
        for (int sweep = 0; sweep < MAX_MIXING_SWEEPS; sweep++) {
            Arrays.fill(in, 0.0);
            for (int k = 0; k < flow.length; k++) {
                boolean forward = flow[k] > 0.0;
                int into = forward ? to[k] : from[k];
                int source = forward ? from[k] : to[k];
                if (into >= 0) {
                    double t = source >= 0 ? kelvin[source] : (forward ? pipes.get(k).from : pipes.get(k).to).kelvin;
                    in[into] += Math.abs(flow[k]) * dt * t;
                }
            }
            double change = 0.0;
            for (int i = 0; i < n; i++) {
                if (total[i] > 0.0) {
                    double t = (own[i] * nodes.get(i).kelvin + in[i]) / total[i];
                    change = Math.max(change, Math.abs(t - kelvin[i]) / t);
                    kelvin[i] = t;
                }
            }
            if (change <= MIXING_TOLERANCE) {
                break;
            }
        }
        for (int k = 0; k < flow.length; k++) {
            if (from[k] < 0 || to[k] < 0) {
                double t = flow[k] > 0.0 ? (from[k] >= 0 ? kelvin[from[k]] : pipes.get(k).from.kelvin)
                        : (to[k] >= 0 ? kelvin[to[k]] : pipes.get(k).to.kelvin);
                double joules = flow[k] * dt * pipes.get(k).from.fluid.specificHeat() * t;
                boundaryJoules += (from[k] < 0 ? joules : 0.0) - (to[k] < 0 ? joules : 0.0);
            }
        }
        for (int i = 0; i < n; i++) {
            nodes.get(i).kelvin = kelvin[i];
        }
    }

    private static double maxAbs(double[] v) {
        double m = 0.0;
        for (double x : v) {
            m = Math.max(m, Math.abs(x));
        }
        return m;
    }

    private static double dot(double[] a, double[] b) {
        double s = 0.0;
        for (int i = 0; i < a.length; i++) {
            s += a[i] * b[i];
        }
        return s;
    }
}
