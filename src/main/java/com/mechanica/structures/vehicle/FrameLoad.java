package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.selection.GridPos;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3d;

/**
 * Quanto o peso dobra um veiculo parado sobre as rodas, como uma viga: em cada corte atravessado, o peso dos dois lados e as rodas puxam
 * para lados opostos, e os blocos que passam pelo corte seguram. Mais altura entre eles segura mais, e mais um eixo encurta o vao.
 *
 * @param ratio esforco no pior corte, em relacao ao que ele aguenta: 1 = no limite
 * @param weakest blocos dos dois lados do pior corte
 * @param toughness quanto o pior corte demora para entortar
 */
public record FrameLoad(double ratio, Set<GridPos> weakest, double toughness) {
    public static final FrameLoad NONE = new FrameLoad(0.0, Set.of(), 1.0);
    /** Quanto um bloco acima ou abaixo do meio do corte vale a mais, por metro. */
    private static final double LEVERAGE = 2.0;
    /** Cortes sem nenhum bloco inteiro passando, como uma correia: aguentam so isto (N m). */
    private static final double THREAD = 30_000.0;
    private static final double GRAVITY = Constants.STANDARD_GRAVITY;

    /**
     * Um bloco.
     *
     * @param strengthNm momento que aguenta
     * @param toughness quanto demora para entortar; 0 se nao e um chassi
     */
    public record Piece(double massKg, double strengthNm, double toughness) {}

    /** De um veiculo montado. */
    public static FrameLoad of(Map<GridPos, Piece> pieces, Vehicle vehicle, MassProperties mass) {
        List<Wheel> wheels = vehicle.parts().wheels();
        return of(pieces, wheels, wheels.isEmpty() ? new double[0] : WheelLoads.of(wheels, mass, vehicle.axes()), vehicle.axes());
    }

    /** @param restKg massa sobre cada roda, na ordem delas */
    static FrameLoad of(Map<GridPos, Piece> pieces, List<Wheel> wheels, double[] restKg, FlightAxes axes) {
        if (wheels.size() < 2) {
            return NONE;
        }
        Vector3d step = new Vector3d(axes.forward());
        int sx = (int) Math.round(step.x);
        int sy = (int) Math.round(step.y);
        int sz = (int) Math.round(step.z);
        int first = Integer.MAX_VALUE;
        int last = Integer.MIN_VALUE;
        for (GridPos p : pieces.keySet()) {
            int at = p.x() * sx + p.y() * sy + p.z() * sz;
            first = Math.min(first, at);
            last = Math.max(last, at);
        }
        int cuts = last - first; // o corte c passa entre as fatias c e c + 1
        if (cuts == 0) {
            return NONE;
        }
        double[] ahead = new double[cuts];
        double[] behind = new double[cuts];
        double[] strength = new double[cuts];
        double[] middle = new double[cuts];
        double[] capacity = new double[cuts];
        double[] tough = new double[cuts];
        for (Map.Entry<GridPos, Piece> e : pieces.entrySet()) {
            GridPos p = e.getKey();
            double at = p.x() * sx + p.y() * sy + p.z() * sz - first;
            bend(ahead, behind, at, e.getValue().massKg());
            Piece next = pieces.get(new GridPos(p.x() + sx, p.y() + sy, p.z() + sz));
            if (next != null) {
                double s = Math.min(e.getValue().strengthNm(), next.strengthNm());
                strength[(int) at] += s;
                middle[(int) at] += s * height(p, axes);
            }
        }
        for (int i = 0; i < wheels.size(); i++) {
            // mount e o meio do topo do bloco: na conta dos cortes, a fatia dele
            double at = wheels.get(i).mount().dot(axes.forward()) - 0.5 * (sx + sy + sz) - first;
            bend(ahead, behind, at, -restKg[i]);
        }
        for (Map.Entry<GridPos, Piece> e : pieces.entrySet()) {
            GridPos p = e.getKey();
            int cut = p.x() * sx + p.y() * sy + p.z() * sz - first;
            Piece next = pieces.get(new GridPos(p.x() + sx, p.y() + sy, p.z() + sz));
            if (next != null) {
                double s = Math.min(e.getValue().strengthNm(), next.strengthNm());
                capacity[cut] += s * (1.0 + LEVERAGE * Math.abs(height(p, axes) - middle[cut] / strength[cut]));
                tough[cut] = Math.max(tough[cut], Math.max(e.getValue().toughness(), next.toughness()));
            }
        }
        int worst = 0;
        double ratio = 0.0;
        for (int c = 0; c < cuts; c++) {
            double moment = GRAVITY * Math.min(Math.abs(ahead[c]), Math.abs(behind[c]));
            double r = moment / Math.max(THREAD, capacity[c]);
            if (r > ratio) {
                ratio = r;
                worst = c;
            }
        }
        Set<GridPos> weakest = new HashSet<>();
        for (GridPos p : pieces.keySet()) {
            int slice = p.x() * sx + p.y() * sy + p.z() * sz - first;
            if (slice == worst || slice == worst + 1) {
                weakest.add(p);
            }
        }
        return new FrameLoad(ratio, Set.copyOf(weakest), Math.max(1.0, tough[worst]));
    }

    /** Momento (kg m) que uma massa na fatia {@code at} faz em cada corte. */
    private static void bend(double[] ahead, double[] behind, double at, double kg) {
        for (int c = 0; c < ahead.length; c++) {
            double arm = at - (c + 0.5);
            if (arm > 0.0) {
                ahead[c] += kg * arm;
            } else {
                behind[c] -= kg * arm;
            }
        }
    }

    private static double height(GridPos p, FlightAxes axes) {
        return p.x() * axes.up().x() + p.y() * axes.up().y() + p.z() * axes.up().z();
    }
}
