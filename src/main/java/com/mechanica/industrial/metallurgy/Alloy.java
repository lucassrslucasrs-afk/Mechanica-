package com.mechanica.industrial.metallurgy;

import java.util.Map;
import java.util.TreeMap;

/**
 * Liga.
 *
 * @param result material formado
 * @param parts fracao em massa de cada ingrediente; soma 1
 * @param minKelvin temperatura minima do banho
 * @param rateKgPerS velocidade com que se forma
 */
public record Alloy(String result, Map<String, Double> parts, double minKelvin, double rateKgPerS) {
    private static final double SUM_TOLERANCE = 1.0e-6;

    public Alloy {
        parts = Map.copyOf(new TreeMap<>(parts));
        double sum = parts.values().stream().mapToDouble(Double::doubleValue).sum();
        if (result == null || result.isEmpty() || parts.size() < 2 || parts.containsKey(result) || Math.abs(sum - 1.0) > SUM_TOLERANCE
                || parts.values().stream().anyMatch(f -> !(f > 0.0)) || !(minKelvin > 0.0) || !(rateKgPerS > 0.0)
                || !Double.isFinite(minKelvin + rateKgPerS)) {
            throw new IllegalArgumentException("Liga invalida: " + result + " " + parts);
        }
    }
}
