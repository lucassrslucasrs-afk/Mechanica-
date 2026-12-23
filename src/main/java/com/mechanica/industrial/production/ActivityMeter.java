package com.mechanica.industrial.production;

/** Parte do tempo recente que uma maquina passou em cada atividade. */
public final class ActivityMeter {
    private final Activity[] ring;
    private final int[] counts = new int[Activity.values().length];
    private int next;
    private int size;

    /** @param window amostras lembradas */
    public ActivityMeter(int window) {
        if (window < 1) {
            throw new IllegalArgumentException("window: " + window);
        }
        ring = new Activity[window];
    }

    public void add(Activity a) {
        if (size == ring.length) {
            counts[ring[next].ordinal()]--;
        } else {
            size++;
        }
        ring[next] = a;
        counts[a.ordinal()]++;
        next = (next + 1) % ring.length;
    }

    /** De 0 a 1; 0 sem amostras. */
    public double share(Activity a) {
        return size == 0 ? 0.0 : (double) counts[a.ordinal()] / size;
    }
}
