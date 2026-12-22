package com.mechanica.thermal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeSet;

/**
 * Temperaturas de muitos corpos com custo orientado a EVENTOS: nada e atualizado por tick. Cada corpo guarda a
 * temperatura do ultimo momento em que suas entradas mudaram; {@link #temperature(int)} calcula a solucao exata
 * no instante atual, e os cruzamentos de limiares sao agendados numa fila de prioridade, de modo que
 * {@link #advanceTo(double)} so toca os corpos com evento vencido.
 *
 * <p>O tempo e em segundos e nunca volta. Nao e thread-safe: usar so na thread de simulacao do servidor.
 * Troca de calor ENTRE corpos (conducao, conveccao, radiacao): {@code thermal.transfer.ThermalNetwork} (Modulo 22).
 */
public final class ThermalSystem {
    private static final class Body {
        ThermalSpec spec;
        double temperature; // em since
        double since;
        double ambient;
        double power;
        int generation;
        final TreeSet<Double> thresholds = new TreeSet<>();
    }

    private record Pending(double time, int id, int generation, double threshold, boolean rising) {}

    private final Map<Integer, Body> bodies = new HashMap<>();
    private final PriorityQueue<Pending> queue = new PriorityQueue<>((a, b) -> {
        int c = Double.compare(a.time, b.time);
        if (c != 0) {
            return c;
        }
        c = Integer.compare(a.id, b.id);
        return c != 0 ? c : Double.compare(a.threshold, b.threshold);
    });
    private double now;
    private int nextId = 1;
    private long reschedules;
    private static final int MIN_COMPACTION_SIZE = 1024;
    private int compactionSize = MIN_COMPACTION_SIZE;

    public double now() {
        return now;
    }

    public int size() {
        return bodies.size();
    }

    /** Numero de reagendamentos de corpos (diagnostico: nao cresce enquanto nada muda). */
    public long rescheduleCount() {
        return reschedules;
    }

    /** Eventos na fila, incluindo obsoletos ainda nao descartados (diagnostico). */
    public int pendingEventCount() {
        return queue.size();
    }

    public int add(ThermalSpec spec, double initialKelvin, double ambientKelvin, double heatWatts) {
        if (spec == null) {
            throw new IllegalArgumentException("spec obrigatoria");
        }
        requirePositive(initialKelvin, "initialKelvin");
        requirePositive(ambientKelvin, "ambientKelvin");
        requireNonNegative(heatWatts, "heatWatts");
        Body b = new Body();
        b.spec = spec;
        b.temperature = initialKelvin;
        b.since = now;
        b.ambient = ambientKelvin;
        b.power = heatWatts;
        int id = nextId++;
        bodies.put(id, b);
        reschedule(id, b);
        return id;
    }

    /** Recria um corpo salvo: durante o tempo descarregado ele apenas relaxa para o ambiente (sem fonte de calor). */
    public int restore(ThermalSpec spec, ThermalSnapshot snapshot, double ambientKelvin) {
        double elapsed = Math.max(0.0, now - snapshot.savedAtSeconds());
        double t = ThermalMath.temperatureAfter(spec, snapshot.temperatureKelvin(), ambientKelvin, 0.0, elapsed);
        return add(spec, t, ambientKelvin, 0.0);
    }

    public ThermalSnapshot snapshot(int id) {
        return new ThermalSnapshot(temperature(id), now);
    }

    public void remove(int id) {
        require(id);
        bodies.remove(id); // eventos pendentes sao descartados ao serem retirados da fila
    }

    public double temperature(int id) {
        Body b = require(id);
        return ThermalMath.temperatureAfter(b.spec, b.temperature, b.ambient, b.power, now - b.since);
    }

    public ThermalSpec spec(int id) {
        return require(id).spec;
    }

    public double heatPower(int id) {
        return require(id).power;
    }

    public void setHeatPower(int id, double watts) {
        requireNonNegative(watts, "watts");
        Body b = require(id);
        if (b.power != watts) {
            materialize(b);
            b.power = watts;
            reschedule(id, b);
        }
    }

    public void setAmbient(int id, double kelvin) {
        requirePositive(kelvin, "kelvin");
        Body b = require(id);
        if (b.ambient != kelvin) {
            materialize(b);
            b.ambient = kelvin;
            reschedule(id, b);
        }
    }

    public void setSpec(int id, ThermalSpec spec) {
        if (spec == null) {
            throw new IllegalArgumentException("spec obrigatoria");
        }
        Body b = require(id);
        materialize(b);
        b.spec = spec;
        reschedule(id, b);
    }

    /** Calor instantaneo (J); negativo retira calor. A temperatura resultante deve permanecer positiva. */
    public void addHeat(int id, double joules) {
        if (!Double.isFinite(joules)) {
            throw new IllegalArgumentException("joules nao finito");
        }
        Body b = require(id);
        materialize(b);
        double before = b.temperature;
        double after = before + joules / b.spec.heatCapacityJPerK();
        if (!(after > 0.0)) {
            throw new IllegalArgumentException("Retirada de calor levaria a temperatura <= 0 K");
        }
        b.temperature = after;
        reschedule(id, b);
        // um salto instantaneo tambem cruza limiares: agenda o evento para agora
        for (double threshold : b.thresholds) {
            boolean rising = before < threshold && after >= threshold;
            boolean falling = before > threshold && after <= threshold;
            if (rising || falling) {
                queue.add(new Pending(now, id, b.generation, threshold, rising));
            }
        }
    }

    public void addThreshold(int id, double kelvin) {
        requirePositive(kelvin, "kelvin");
        Body b = require(id);
        if (b.thresholds.add(kelvin)) {
            materialize(b);
            reschedule(id, b);
        }
    }

    /** Avanca o relogio e retorna, em ordem cronologica, os cruzamentos de limiar ocorridos ate {@code time}. */
    public List<ThermalEvent> advanceTo(double time) {
        if (!(time >= now) || !Double.isFinite(time)) {
            throw new IllegalArgumentException("O tempo nao pode voltar: " + time + " < " + now);
        }
        List<ThermalEvent> events = new ArrayList<>();
        while (!queue.isEmpty() && queue.peek().time <= time) {
            Pending p = queue.poll();
            Body b = bodies.get(p.id);
            if (b == null || b.generation != p.generation) {
                continue; // obsoleto: o corpo mudou ou foi removido
            }
            events.add(new ThermalEvent(p.id, p.threshold, p.rising, p.time));
        }
        now = time;
        return events;
    }

    private void materialize(Body b) {
        b.temperature = ThermalMath.temperatureAfter(b.spec, b.temperature, b.ambient, b.power, now - b.since);
        b.since = now;
    }

    private void reschedule(int id, Body b) {
        b.generation++;
        reschedules++;
        for (double threshold : b.thresholds) {
            ThermalMath.timeToReach(b.spec, b.temperature, b.ambient, b.power, threshold).ifPresent(dt ->
                    queue.add(new Pending(b.since + dt, id, b.generation, threshold, threshold > b.temperature)));
        }
        compactIfNeeded();
    }

    /**
     * Eventos obsoletos so sairiam da fila quando vencessem; sem limpeza, um corpo cuja potencia muda a cada tick
     * faria a fila crescer sem limite. Limpa quando dobra de tamanho (custo amortizado constante por insercao).
     */
    private void compactIfNeeded() {
        if (queue.size() < compactionSize) {
            return;
        }
        queue.removeIf(p -> {
            Body b = bodies.get(p.id);
            return b == null || b.generation != p.generation;
        });
        compactionSize = Math.max(MIN_COMPACTION_SIZE, 2 * queue.size());
    }

    private Body require(int id) {
        Body b = bodies.get(id);
        if (b == null) {
            throw new IllegalArgumentException("Corpo termico inexistente: " + id);
        }
        return b;
    }

    private static void requirePositive(double v, String n) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(n + " deve ser > 0 e finito: " + v);
        }
    }

    private static void requireNonNegative(double v, String n) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(n + " deve ser >= 0 e finito: " + v);
        }
    }
}
