package com.mechanica.electrical;

import com.mechanica.physics.math.SpdSolver;
import java.util.Arrays;
import java.util.List;

/**
 * Agrupamento eletricamente conectado (nos ligados por cabos FECHADOS). Resolve as tensoes nodais por
 * analise nodal: {@code G V = I}, com G a matriz de condutancias aterrada pelas fontes e cargas resistivas.
 *
 * <p>Fontes viram equivalentes de Norton (condutancia 1/r e injecao E/r). Cargas de potencia constante sao
 * correntes {@code lambda·P/V} resolvidas por iteracao de ponto fixo, reutilizando a fatoracao de G. Se a
 * demanda excede o que a rede consegue entregar (colapso), uma bisseccao em {@code lambda} encontra a maior
 * fracao atendivel, igual para todas as cargas de potencia constante.
 */
final class ElectricalCluster {
    record Result(NodeElectricalState[] nodes, CableState[] cables, ClusterReport report) {}

    private static final int MAX_FIXED_POINT = 500;
    private static final int BISECTIONS = 50;
    private static final double TOLERANCE = 1.0e-12;

    private final int n;
    private final double[] srcE;
    private final double[] srcG;
    private final double[] srcR;
    private final double[] loadG;
    private final double[] cp;
    private final int[] ea;
    private final int[] eb;
    private final double[] cableR;
    private final double[] cableImax;
    private final boolean anySource;
    private final boolean anyConstantPower;
    private final double eMax;

    ElectricalCluster(List<Integer> ids, ElectricalNodeSpec[] specs, int[] ea, int[] eb, double[] cableR, double[] cableImax) {
        this.n = ids.size();
        this.ea = ea;
        this.eb = eb;
        this.cableR = cableR;
        this.cableImax = cableImax;
        srcE = new double[n];
        srcG = new double[n];
        srcR = new double[n];
        loadG = new double[n];
        cp = new double[n];
        boolean src = false;
        boolean power = false;
        double emax = 0.0;
        for (int i = 0; i < n; i++) {
            if (specs[i].source() != null) {
                src = true;
                srcE[i] = specs[i].source().emfVolts();
                srcR[i] = Math.max(specs[i].source().internalResistanceOhms(), ElectricalNodeSpec.MIN_SOURCE_RESISTANCE);
                srcG[i] = 1.0 / srcR[i];
                emax = Math.max(emax, srcE[i]);
            }
            ElectricalLoad l = specs[i].load();
            if (l != null) {
                if (l.isResistive()) {
                    loadG[i] = 1.0 / l.resistanceOhms();
                } else {
                    cp[i] = l.powerWatts();
                    power |= cp[i] > 0.0;
                }
            }
        }
        this.anySource = src;
        this.anyConstantPower = power;
        this.eMax = emax;
    }

    Result solve() {
        if (!anySource) {
            return dead();
        }
        double[] diag = new double[n];
        for (int i = 0; i < n; i++) {
            diag[i] = srcG[i] + loadG[i];
        }
        double[] g = new double[ea.length];
        for (int k = 0; k < ea.length; k++) {
            g[k] = 1.0 / cableR[k];
            diag[ea[k]] += g[k];
            diag[eb[k]] += g[k];
        }
        SpdSolver solver = new SpdSolver(n, diag, ea, eb, g);
        double[] b0 = new double[n];
        for (int i = 0; i < n; i++) {
            b0[i] = srcE[i] * srcG[i];
        }
        double[] v0 = solver.solve(b0);
        double[] v = v0;
        double lambda = 1.0;
        if (anyConstantPower) {
            double[] full = iterate(solver, b0, v0, 1.0);
            if (full != null) {
                v = full;
            } else {
                double lo = 0.0;
                double hi = 1.0;
                double[] best = v0;
                for (int it = 0; it < BISECTIONS; it++) {
                    double mid = 0.5 * (lo + hi);
                    double[] trial = iterate(solver, b0, v0, mid);
                    if (trial != null) {
                        lo = mid;
                        best = trial;
                    } else {
                        hi = mid;
                    }
                }
                lambda = lo;
                v = best;
            }
        }
        return assemble(v, lambda, g);
    }

    private double[] iterate(SpdSolver solver, double[] b0, double[] start, double lambda) {
        double vMin = 1.0e-3 * eMax;
        double[] v = start;
        for (int it = 0; it < MAX_FIXED_POINT; it++) {
            double[] rhs = b0.clone();
            for (int i = 0; i < n; i++) {
                if (cp[i] > 0.0) {
                    if (v[i] <= vMin) {
                        return null;
                    }
                    rhs[i] -= lambda * cp[i] / v[i];
                }
            }
            double[] next = solver.solve(rhs);
            double delta = 0.0;
            for (int i = 0; i < n; i++) {
                if (cp[i] > 0.0 && next[i] <= vMin) {
                    return null;
                }
                delta = Math.max(delta, Math.abs(next[i] - v[i]));
            }
            v = next;
            if (delta <= TOLERANCE * eMax) {
                return v;
            }
        }
        return null;
    }

    private Result assemble(double[] v, double lambda, double[] g) {
        // correntes dos cabos primeiro: a corrente de cada fonte sai da lei dos nos (KCL), que e bem condicionada;
        // g·(E - V) sofre cancelamento catastrofico quando a resistencia interna e minuscula (g ~ 1e6 S)
        CableState[] cables = new CableState[ea.length];
        double[] outflow = new double[n];
        double cableLoss = 0.0;
        for (int k = 0; k < ea.length; k++) {
            double current = g[k] * (v[ea[k]] - v[eb[k]]);
            double loss = current * current * cableR[k];
            double fraction = Math.abs(current) / cableImax[k];
            cables[k] = new CableState(current, loss, fraction, fraction > 1.0 + 1.0e-9);
            cableLoss += loss;
            outflow[ea[k]] += current;
            outflow[eb[k]] -= current;
        }
        NodeElectricalState[] nodes = new NodeElectricalState[n];
        double generated = 0.0;
        double served = 0.0;
        double demand = 0.0;
        double sourceLoss = 0.0;
        ElectricalStatus status = lambda < 1.0 - 1.0e-9 ? ElectricalStatus.BROWNOUT : ElectricalStatus.OK;
        for (int i = 0; i < n; i++) {
            double iLoad = loadG[i] * v[i];
            double pLoad = loadG[i] * v[i] * v[i];
            double pDemand = pLoad;
            if (cp[i] > 0.0) {
                iLoad += lambda * cp[i] / v[i];
                pLoad += lambda * cp[i];
                pDemand += cp[i];
            }
            double iSrc = srcG[i] > 0.0 ? outflow[i] + iLoad : 0.0;
            double pSrc = srcE[i] * iSrc;
            nodes[i] = new NodeElectricalState(v[i], iSrc, pSrc, iLoad, pLoad, pDemand, status);
            generated += pSrc;
            served += pLoad;
            demand += pDemand;
            sourceLoss += iSrc * iSrc * srcR[i];
        }
        return new Result(nodes, cables, new ClusterReport(status, generated, served, demand, cableLoss, sourceLoss, lambda));
    }

    private Result dead() {
        NodeElectricalState[] nodes = new NodeElectricalState[n];
        double demand = 0.0;
        for (int i = 0; i < n; i++) {
            nodes[i] = NodeElectricalState.dead(cp[i]);
            demand += cp[i];
        }
        CableState[] cables = new CableState[ea.length];
        Arrays.fill(cables, CableState.IDLE);
        return new Result(nodes, cables, ClusterReport.dead(demand));
    }
}
