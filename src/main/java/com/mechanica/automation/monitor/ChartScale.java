package com.mechanica.automation.monitor;

/** Faixa vertical de um grafico, com pontas redondas. */
public record ChartScale(double min, double max) {
    /** Menor faixa mostrada, em relacao ao valor: sem ela, um valor estavel pareceria tremer. */
    private static final double MIN_SPAN = 0.05;
    private static final double[] STEPS = {1.0, 2.0, 5.0, 10.0};

    /** Faixa que cobre a serie; de 0 a 1 se ela esta vazia. */
    public static ChartScale of(float[] series) {
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        for (float v : series) {
            if (Float.isFinite(v)) {
                low = Math.min(low, v);
                high = Math.max(high, v);
            }
        }
        if (low > high) {
            return new ChartScale(0.0, 1.0);
        }
        double span = Math.max(high - low, MIN_SPAN * Math.max(Math.abs(high), Math.abs(low)));
        if (span == 0.0) {
            return new ChartScale(0.0, 1.0);
        }
        double step = roundUp(span / 4.0);
        double middle = (low + high) / 2.0;
        double min = Math.floor(Math.min(low, middle - span / 2.0) / step) * step;
        double max = Math.ceil(Math.max(high, middle + span / 2.0) / step) * step;
        return new ChartScale(low >= 0.0 ? Math.max(0.0, min) : min, max);
    }

    private static double roundUp(double v) {
        double power = Math.pow(10.0, Math.floor(Math.log10(v)));
        for (double s : STEPS) {
            if (s * power >= v) {
                return s * power;
            }
        }
        return STEPS[STEPS.length - 1] * power;
    }

    /** Altura de um valor, de 0 (embaixo) a 1. */
    public double fraction(double value) {
        return Math.clamp((value - min) / (max - min), 0.0, 1.0);
    }
}
