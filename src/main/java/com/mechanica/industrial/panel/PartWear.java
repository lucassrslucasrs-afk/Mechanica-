package com.mechanica.industrial.panel;

import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Desgaste das pecas que mais trabalham num motor montado, bloco a bloco. Cada bloco gasta um pouco diferente do outro, para
 * um falhar antes. Trocar o bloco (quebrar e por outro no lugar) zera o dele; a manutencao zera todos.
 *
 * <p>A plena carga e na temperatura normal, uma peca dura 20 horas de jogo ligado. Carga e calor aceleram; parado so o tempo
 * nao gasta. Acima de metade gasto, o motor perde ate 20% da forca; com uma peca em 100%, ela esta danificada e o motor para.
 */
public final class PartWear {
    /** Fracao gasta por segundo, a plena carga e frio. */
    public static final double BASE_RATE = 1.0 / (20 * 3600.0);
    public static final double MAX_LOSS = 0.2;
    private static final double SPREAD = 0.2;

    private final Map<GridPos, Double> wear = new HashMap<>();

    /** Quanto mais rapido gasta com a carga (0 a 1) e a temperatura (fracao do limite, 0 a 1). */
    public static double rate(double load, double heat) {
        double hot = Math.clamp((heat - 0.8) / 0.2, 0.0, 1.0);
        return BASE_RATE * (0.2 + 0.8 * Math.clamp(load, 0.0, 1.0)) * (1.0 + 3.0 * hot);
    }

    /** Cada bloco gasta entre 80% e 120% do normal, sempre igual para a mesma posicao. */
    static double spread(GridPos p) {
        long h = p.x() * 73856093L ^ p.y() * 19349663L ^ p.z() * 83492791L;
        return 1.0 - SPREAD + 2.0 * SPREAD * ((h & 0xFFFF) / 65535.0);
    }

    /** Acerta os blocos: os que sumiram saem, os novos entram novos. */
    public void track(Set<GridPos> parts) {
        wear.keySet().retainAll(parts);
        parts.forEach(p -> wear.putIfAbsent(p, 0.0));
    }

    /** @param running so gasta ligado */
    public void work(boolean running, double load, double heat, double seconds) {
        if (!running) {
            return;
        }
        double r = rate(load, heat) * seconds;
        wear.replaceAll((p, w) -> Math.min(1.0, w + r * spread(p)));
    }

    public void service() {
        wear.replaceAll((p, w) -> 0.0);
    }

    public double worst() {
        return wear.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
    }

    public double average() {
        return wear.values().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    /** Fracao da forca que sobra pelo desgaste. */
    public double factor() {
        return damaged() ? 0.0 : 1.0 - MAX_LOSS * Math.clamp((average() - 0.5) / 0.5, 0.0, 1.0);
    }

    public boolean damaged() {
        return worst() >= 1.0;
    }

    /** As mais gastas primeiro. */
    public List<Map.Entry<GridPos, Double>> ranking(int limit) {
        return wear.entrySet().stream().sorted(Map.Entry.<GridPos, Double>comparingByValue().reversed()).limit(limit).toList();
    }

    public Map<GridPos, Double> snapshot() {
        return Map.copyOf(wear);
    }

    public void restore(Map<GridPos, Double> saved) {
        wear.clear();
        saved.forEach((p, w) -> wear.put(p, Math.clamp(w, 0.0, 1.0)));
    }
}
