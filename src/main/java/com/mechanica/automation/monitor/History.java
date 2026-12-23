package com.mechanica.automation.monitor;

import com.mechanica.api.sensor.Quantity;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/** Ultimas amostras de cada grandeza, em memoria fixa. */
public final class History {
    private final int capacity;
    private final Map<Quantity, float[]> rings = new EnumMap<>(Quantity.class);
    private int next;
    private int size;

    public History(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity: " + capacity);
        }
        this.capacity = capacity;
    }

    /** Uma amostra; grandeza ausente fica com um vazio no grafico. */
    public void add(Map<Quantity, Double> readings) {
        for (Quantity q : readings.keySet()) {
            rings.computeIfAbsent(q, k -> {
                float[] empty = new float[capacity];
                Arrays.fill(empty, Float.NaN);
                return empty;
            });
        }
        rings.forEach((q, ring) -> ring[next] = readings.getOrDefault(q, Double.NaN).floatValue());
        next = (next + 1) % capacity;
        size = Math.min(size + 1, capacity);
    }

    /** Amostras da mais antiga para a mais nova; {@code NaN} onde nao havia leitura. */
    public float[] series(Quantity q) {
        float[] out = new float[size];
        float[] ring = rings.get(q);
        for (int i = 0; i < size; i++) {
            out[i] = ring == null ? Float.NaN : ring[Math.floorMod(next - size + i, capacity)];
        }
        return out;
    }
}
