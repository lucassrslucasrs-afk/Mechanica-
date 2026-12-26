package com.mechanica.physics.aero;

import com.mechanica.api.network.Face;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3d;

/**
 * Resistencia do ar de um corpo de blocos. Para cada um dos seis lados guarda a silhueta (so o primeiro bloco de cada
 * coluna pega vento) em poucos paineis; cada painel usa a velocidade do ar no seu centro, o que freia tambem a rotacao.
 * Imutavel; refazer quando a estrutura mudar.
 */
public final class BodyDrag {
    /** Coeficiente do lado que recebe o vento e do lado oposto, que e sugado. Juntos dao ~1,1, o de um bloco cubico. */
    private static final double WINDWARD = 0.75;
    private static final double LEEWARD = 0.35;
    /** Parte do vento que um bloco inclinado ainda recebe de frente ou de tras. */
    private static final double SLOPED = 0.4;
    /** Paineis por lado, no maximo, em cada direcao da silhueta. */
    private static final int MAX_TILES = 4;

    private record Panel(Vector3d center, Vector3d normal, double area) {}

    private final List<Panel> panels = new ArrayList<>();
    private final Map<Face, Double> areas = new HashMap<>();

    public BodyDrag(Set<GridPos> blocks) {
        this(blocks, Set.of());
    }

    /** @param sloped quais deles sao inclinados: o vento escorrega por eles */
    public BodyDrag(Set<GridPos> blocks, Set<GridPos> sloped) {
        if (blocks.isEmpty()) {
            throw new IllegalArgumentException("Corpo sem blocos");
        }
        for (Face face : Face.values()) {
            addSide(blocks, sloped, face);
        }
    }

    private void addSide(Set<GridPos> blocks, Set<GridPos> sloped, Face face) {
        GridPos step = new GridPos(0, 0, 0).relative(face);
        Map<GridPos, GridPos> front = new LinkedHashMap<>(); // coluna -> bloco mais avancado
        for (GridPos p : blocks) {
            GridPos column = new GridPos(step.x() != 0 ? 0 : p.x(), step.y() != 0 ? 0 : p.y(), step.z() != 0 ? 0 : p.z());
            front.merge(column, p, (a, b) -> depth(a, step) >= depth(b, step) ? a : b);
        }
        areas.put(face, (double) front.size());
        int minA = Integer.MAX_VALUE;
        int maxA = Integer.MIN_VALUE;
        int minB = Integer.MAX_VALUE;
        int maxB = Integer.MIN_VALUE;
        for (GridPos c : front.keySet()) {
            int a = step.x() != 0 ? c.y() : c.x();
            int b = step.z() != 0 ? c.y() : c.z();
            minA = Math.min(minA, a);
            maxA = Math.max(maxA, a);
            minB = Math.min(minB, b);
            maxB = Math.max(maxB, b);
        }
        int sizeA = Math.ceilDiv(maxA - minA + 1, MAX_TILES);
        int sizeB = Math.ceilDiv(maxB - minB + 1, MAX_TILES);
        Map<Integer, double[]> tiles = new LinkedHashMap<>(); // soma dos centros e quantidade
        for (Map.Entry<GridPos, GridPos> e : front.entrySet()) {
            GridPos c = e.getKey();
            GridPos p = e.getValue();
            int a = ((step.x() != 0 ? c.y() : c.x()) - minA) / sizeA;
            int b = ((step.z() != 0 ? c.y() : c.z()) - minB) / sizeB;
            double[] t = tiles.computeIfAbsent(a * MAX_TILES + b, k -> new double[4]);
            double area = step.y() == 0 && sloped.contains(p) ? SLOPED : 1.0;
            t[0] += area * (p.x() + 0.5 + 0.5 * step.x());
            t[1] += area * (p.y() + 0.5 + 0.5 * step.y());
            t[2] += area * (p.z() + 0.5 + 0.5 * step.z());
            t[3] += area;
        }
        Vector3d normal = new Vector3d(step.x(), step.y(), step.z());
        for (double[] t : tiles.values()) {
            panels.add(new Panel(new Vector3d(t[0], t[1], t[2]).mul(1.0 / t[3]), normal, t[3]));
        }
    }

    private static int depth(GridPos p, GridPos step) {
        return p.x() * step.x() + p.y() * step.y() + p.z() * step.z();
    }

    /** Area da silhueta vista de um lado (m²): a area de referencia do arrasto naquele sentido. */
    public double referenceArea(Face side) {
        return areas.get(side);
    }

    public int panelCount() {
        return panels.size();
    }

    /** Aplica o arrasto para o proximo passo; retorna a forca total no mundo (N). */
    public Vector3d apply(RigidBody body, AirState air) {
        Vector3d total = new Vector3d();
        if (air.density() == 0.0) {
            return total;
        }
        Vector3d point = new Vector3d();
        Vector3d v = new Vector3d();
        Vector3d n = new Vector3d();
        for (Panel p : panels) {
            body.toWorld(p.center, point);
            body.velocityAt(point, v).sub(air.wind());
            body.orientation().transform(p.normal, n);
            double facing = v.dot(n);
            if (facing == 0.0) {
                continue;
            }
            // |v| v_n: num vento obliquo a face continua recebendo a pressao da velocidade inteira
            double magnitude = -0.5 * air.density() * p.area * (facing > 0.0 ? WINDWARD : LEEWARD) * v.length() * facing;
            n.mul(magnitude);
            body.applyForce(n, point);
            total.add(n);
        }
        return total;
    }
}
