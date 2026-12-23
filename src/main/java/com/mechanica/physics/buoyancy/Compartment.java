package com.mechanica.physics.buoyancy;

import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Espaco que segura gas leve. Guarda as celulas em poucas caixas, para achar rapido onde o gas fica quando o veiculo
 * inclina.
 */
public final class Compartment {
    /** Caixas por direcao, no maximo. */
    private static final int MAX_BOXES = 4;
    private static final int LEVEL_ITERATIONS = 50;

    private record Box(Vector3d center, Vector3d halfSize, double volume) {}

    private final Set<GridPos> cells;
    private final double skinArea;
    private final boolean open;
    private final List<Box> boxes;

    Compartment(Set<GridPos> cells, double skinArea, boolean open) {
        this.cells = Set.copyOf(cells);
        this.skinArea = skinArea;
        this.open = open;
        this.boxes = split(this.cells);
    }

    private static List<Box> split(Set<GridPos> cells) {
        int[] min = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] max = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (GridPos p : cells) {
            int[] c = {p.x(), p.y(), p.z()};
            for (int i = 0; i < 3; i++) {
                min[i] = Math.min(min[i], c[i]);
                max[i] = Math.max(max[i], c[i]);
            }
        }
        int[] size = new int[3];
        for (int i = 0; i < 3; i++) {
            size[i] = Math.ceilDiv(max[i] - min[i] + 1, MAX_BOXES);
        }
        // por caixa: soma dos centros, quantidade, minimos e maximos
        Map<Integer, double[]> sums = new HashMap<>();
        for (GridPos p : cells) {
            int[] c = {p.x(), p.y(), p.z()};
            int key = 0;
            for (int i = 0; i < 3; i++) {
                key = key * MAX_BOXES + (c[i] - min[i]) / size[i];
            }
            double[] s = sums.computeIfAbsent(key, k -> new double[] {0, 0, 0, 0, 1e9, 1e9, 1e9, -1e9, -1e9, -1e9});
            for (int i = 0; i < 3; i++) {
                s[i] += c[i] + 0.5;
                s[4 + i] = Math.min(s[4 + i], c[i]);
                s[7 + i] = Math.max(s[7 + i], c[i] + 1.0);
            }
            s[3]++;
        }
        // ordem fixa: a soma em ponto flutuante nao pode depender da ordem do conjunto
        return sums.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e -> {
            double[] s = e.getValue();
            return new Box(new Vector3d(s[0], s[1], s[2]).mul(1.0 / s[3]),
                    new Vector3d(s[7] - s[4], s[8] - s[5], s[9] - s[6]).mul(0.5), s[3]);
        }).toList();
    }

    public Set<GridPos> cells() {
        return cells;
    }

    /** m³. */
    public double volume() {
        return cells.size();
    }

    /** Pele que separa o gas do resto (m²), sem a boca. */
    public double skinArea() {
        return skinArea;
    }

    /** Aberto embaixo, como um balao de ar quente. */
    public boolean open() {
        return open;
    }

    /**
     * Centro do gas. Ele sobe para a parte mais alta, entao num compartimento meio cheio o centro anda quando o veiculo
     * inclina: e o que desestabiliza dirigiveis sem divisorias.
     *
     * @param up cima do mundo, na grade local (unitario)
     * @param gasVolume m³ ocupados pelo gas
     */
    public Vector3d gasCenter(Vector3dc up, double gasVolume) {
        double wanted = Math.clamp(gasVolume, 0.0, volume());
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        for (Box b : boxes) {
            double h = b.center.dot(up);
            low = Math.min(low, h - reach(b, up));
            high = Math.max(high, h + reach(b, up));
        }
        if (wanted == 0.0) {
            wanted = 1.0e-6 * volume(); // ainda da o ponto para onde o gas iria
        }
        // nivel abaixo do qual nao ha gas
        double bottom = low;
        double top = high;
        for (int i = 0; i < LEVEL_ITERATIONS; i++) {
            double middle = 0.5 * (bottom + top);
            double above = 0.0;
            for (Box b : boxes) {
                above += b.volume * filled(b, up, middle);
            }
            if (above > wanted) {
                bottom = middle;
            } else {
                top = middle;
            }
        }
        Vector3d sum = new Vector3d();
        double total = 0.0;
        for (Box b : boxes) {
            double f = filled(b, up, bottom);
            double v = b.volume * f;
            // a parte cheia da caixa fica no alto dela
            sum.fma(v, b.center).fma(v * (1.0 - f) * reach(b, up), up);
            total += v;
        }
        return sum.mul(1.0 / total);
    }

    /** Meia altura da caixa na direcao de {@code up}. */
    private static double reach(Box b, Vector3dc up) {
        return Math.abs(up.x()) * b.halfSize.x + Math.abs(up.y()) * b.halfSize.y + Math.abs(up.z()) * b.halfSize.z;
    }

    private static double filled(Box b, Vector3dc up, double level) {
        double r = reach(b, up);
        return Math.clamp((b.center.dot(up) + r - level) / (2.0 * r), 0.0, 1.0);
    }

    /** Soma o conteudo, espalhado por igual, a uma conta de massa. */
    void addContents(MassProperties.Accumulator sum, double massKg) {
        for (Box b : boxes) {
            sum.add(MassProperties.box(massKg * b.volume / volume(), b.center, 2.0 * b.halfSize.x, 2.0 * b.halfSize.y, 2.0 * b.halfSize.z));
        }
    }
}
