package com.mechanica.physics.math;

/**
 * Resolve {@code A x = b} para A simetrica positiva definida da forma
 * {@code A = diag(d) - sum_arestas g (e_a e_b^T + e_b e_a^T)} (matriz de condutancias aterrada,
 * eletrica ou termica).
 * Ate {@link #DENSE_LIMIT} nos usa Cholesky denso (fatorado uma vez); acima disso, gradiente conjugado com
 * pre-condicionador de Jacobi.
 */
public final class SpdSolver {
    public static final int DENSE_LIMIT = 128;
    private static final double CG_TOLERANCE = 1.0e-14;

    private final int n;
    private final double[] diag;
    private final int[] ea;
    private final int[] eb;
    private final double[] eg;
    private final double[][] chol; // triangular inferior, so no caminho denso

    public SpdSolver(int n, double[] diag, int[] ea, int[] eb, double[] eg) {
        this.n = n;
        this.diag = diag;
        this.ea = ea;
        this.eb = eb;
        this.eg = eg;
        this.chol = n <= DENSE_LIMIT ? factor() : null;
    }

    private double[][] factor() {
        double[][] a = new double[n][n];
        for (int i = 0; i < n; i++) {
            a[i][i] = diag[i];
        }
        for (int k = 0; k < ea.length; k++) {
            a[ea[k]][eb[k]] -= eg[k];
            a[eb[k]][ea[k]] -= eg[k];
        }
        double[][] l = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= i; j++) {
                double sum = a[i][j];
                for (int k = 0; k < j; k++) {
                    sum -= l[i][k] * l[j][k];
                }
                if (i == j) {
                    if (!(sum > 0.0)) {
                        throw new IllegalStateException("Matriz de condutancias nao positiva definida (agrupamento sem terra?)");
                    }
                    l[i][i] = Math.sqrt(sum);
                } else {
                    l[i][j] = sum / l[j][j];
                }
            }
        }
        return l;
    }

    public double[] solve(double[] b) {
        return chol != null ? solveDense(b) : solveCg(b);
    }

    private double[] solveDense(double[] b) {
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            double s = b[i];
            for (int k = 0; k < i; k++) {
                s -= chol[i][k] * y[k];
            }
            y[i] = s / chol[i][i];
        }
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double s = y[i];
            for (int k = i + 1; k < n; k++) {
                s -= chol[k][i] * x[k];
            }
            x[i] = s / chol[i][i];
        }
        return x;
    }

    private void multiply(double[] x, double[] out) {
        for (int i = 0; i < n; i++) {
            out[i] = diag[i] * x[i];
        }
        for (int k = 0; k < ea.length; k++) {
            out[ea[k]] -= eg[k] * x[eb[k]];
            out[eb[k]] -= eg[k] * x[ea[k]];
        }
    }

    private double[] solveCg(double[] b) {
        double[] x = new double[n];
        double[] r = b.clone();
        double[] z = new double[n];
        double[] p = new double[n];
        double[] ap = new double[n];
        double bNorm = 0.0;
        for (double v : b) {
            bNorm += v * v;
        }
        bNorm = Math.sqrt(bNorm);
        if (bNorm == 0.0) {
            return x;
        }
        for (int i = 0; i < n; i++) {
            z[i] = r[i] / diag[i];
            p[i] = z[i];
        }
        double rz = dot(r, z);
        int maxIter = 20 * n + 200;
        for (int it = 0; it < maxIter; it++) {
            multiply(p, ap);
            double alpha = rz / dot(p, ap);
            double rNorm = 0.0;
            for (int i = 0; i < n; i++) {
                x[i] += alpha * p[i];
                r[i] -= alpha * ap[i];
                rNorm += r[i] * r[i];
            }
            if (Math.sqrt(rNorm) <= CG_TOLERANCE * bNorm) {
                return x;
            }
            for (int i = 0; i < n; i++) {
                z[i] = r[i] / diag[i];
            }
            double rzNew = dot(r, z);
            double beta = rzNew / rz;
            rz = rzNew;
            for (int i = 0; i < n; i++) {
                p[i] = z[i] + beta * p[i];
            }
        }
        return x; // melhor estimativa; o chamador valida o balanco de energia nos testes
    }

    private static double dot(double[] a, double[] b) {
        double s = 0.0;
        for (int i = 0; i < a.length; i++) {
            s += a[i] * b[i];
        }
        return s;
    }
}
