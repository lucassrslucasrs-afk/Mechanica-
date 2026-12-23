package com.mechanica.automation.monitor;

/** Ritmo de um contador que so cresce, medido numa janela de tempo. */
public final class RateMeter {
    private static final double SECONDS_PER_MINUTE = 60.0;

    private final double[] totals;
    private final double sampleSeconds;
    private int next;
    private int size;

    /** @param window amostras na janela */
    public RateMeter(int window, double sampleSeconds) {
        if (window < 1 || !(sampleSeconds > 0.0)) {
            throw new IllegalArgumentException("Janela invalida: " + window + " x " + sampleSeconds);
        }
        this.totals = new double[window + 1];
        this.sampleSeconds = sampleSeconds;
    }

    /** Se o contador diminuiu, a maquina foi trocada: recomeca. */
    public void add(double total) {
        if (size > 0 && total < last()) {
            size = 0;
        }
        totals[next] = total;
        next = (next + 1) % totals.length;
        size = Math.min(size + 1, totals.length);
    }

    private double last() {
        return totals[Math.floorMod(next - 1, totals.length)];
    }

    /** {@code NaN} ate haver duas amostras. */
    public double perMinute() {
        if (size < 2) {
            return Double.NaN;
        }
        double first = totals[Math.floorMod(next - size, totals.length)];
        return (last() - first) * SECONDS_PER_MINUTE / ((size - 1) * sampleSeconds);
    }
}
