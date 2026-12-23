package com.mechanica.industrial.production;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Maquinas iguais, somadas.
 *
 * @param <K> tipo
 * @param working quantas trabalham neste momento
 * @param shares parte do tempo recente em cada atividade, media do grupo
 * @param jobsPerMinute trabalhos terminados por minuto, do grupo todo
 */
public record MachineGroup<K>(K type, int machines, int working, Map<Activity, Double> shares, double jobsPerMinute) {
    /** Medidas de uma maquina. @param jobsPerMinute {@code NaN} se ainda nao se sabe */
    public record Sample(Activity now, ActivityMeter meter, double jobsPerMinute) {}

    public static <K> MachineGroup<K> of(K type, List<Sample> samples) {
        if (samples.isEmpty()) {
            throw new IllegalArgumentException("Grupo vazio: " + type);
        }
        Map<Activity, Double> shares = new EnumMap<>(Activity.class);
        for (Activity a : Activity.values()) {
            shares.put(a, samples.stream().mapToDouble(s -> s.meter().share(a)).average().orElse(0.0));
        }
        return new MachineGroup<>(type, samples.size(), (int) samples.stream().filter(s -> s.now() == Activity.WORKING).count(), shares,
                samples.stream().mapToDouble(Sample::jobsPerMinute).filter(Double::isFinite).sum());
    }

    public double share(Activity a) {
        return shares.getOrDefault(a, 0.0);
    }

    /** Ritmo se todas trabalhassem o tempo todo; {@code NaN} se nada foi feito para poder calcular. */
    public double capacityPerMinute() {
        double busy = share(Activity.WORKING);
        return busy > 0.0 && jobsPerMinute > 0.0 ? jobsPerMinute / busy : Double.NaN;
    }
}
