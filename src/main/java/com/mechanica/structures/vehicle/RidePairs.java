package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import java.util.Arrays;
import java.util.List;
import org.joml.Vector3d;

/** Rodas que dependem uma da outra: as de um eixo rigido, lado a lado, e as de uma balanca, uma atras da outra. */
final class RidePairs {
    private static final double SAME = 0.1;
    /** Uma balanca junta rodas ate esta distancia (m). */
    private static final double BOGIE = 4.5;
    /** Aderencia perdida por metro de diferenca de altura entre as duas pontas de um eixo rigido, e o maximo. */
    private static final double TILT_LOSS = 0.9;
    private static final double MOST_LOST = 0.35;
    /** O mesmo para a roda independente, que inclina com a carroceria. */
    private static final double LEAN_LOSS = 0.4;
    private static final double MOST_LEANED = 0.12;
    /** A balanca vira ate este tanto para cada lado (m). */
    private static final double SWING = 0.6;

    private final List<Wheel> wheels;
    /** A outra roda de cada uma, ou -1. */
    private final int[] partner;
    private final boolean lone;

    RidePairs(List<Wheel> wheels, FlightAxes axes) {
        this.wheels = wheels;
        this.partner = new int[wheels.size()];
        Arrays.fill(partner, -1);
        boolean alone = false;
        for (int i = 0; i < partner.length; i++) {
            Rig rig = wheels.get(i).rig();
            if (rig == null || partner[i] >= 0) {
                continue;
            }
            boolean bogie = rig.kind() == SuspensionKind.ARTICULATED;
            if (!bogie && !rig.kind().solidAxle()) {
                continue;
            }
            int best = -1;
            double nearest = Double.POSITIVE_INFINITY;
            for (int j = 0; j < partner.length; j++) {
                Rig other = wheels.get(j).rig();
                if (j == i || partner[j] >= 0 || other == null || other.kind() != rig.kind()) {
                    continue;
                }
                Vector3d d = new Vector3d(wheels.get(j).mount()).sub(wheels.get(i).mount());
                double along = Math.abs(d.dot(axes.forward()));
                double across = Math.abs(d.dot(axes.right()));
                boolean fits = Math.abs(d.dot(axes.up())) < SAME && (bogie ? across < SAME && along < BOGIE : along < SAME);
                if (fits && d.length() < nearest) {
                    nearest = d.length();
                    best = j;
                }
            }
            if (best >= 0) {
                partner[i] = best;
                partner[best] = i;
            }
            alone |= bogie && best < 0;
        }
        this.lone = alone;
    }

    /** Ha uma balanca com uma roda so. */
    boolean lone() {
        return lone;
    }

    /** Reparte o apoio das balancas e diz quanto cada roda inclina. */
    void settle(Wheel.Touch[] touches, WheelState[] now, RigidBody body, FlightAxes axes) {
        double lean = Math.abs(body.orientation().transform(axes.right(), new Vector3d()).y);
        for (int i = 0; i < partner.length; i++) {
            Rig rig = wheels.get(i).rig();
            now[i].upright = 1.0;
            if (rig == null || touches[i] == null) {
                continue;
            }
            int j = partner[i];
            if (rig.kind().solidAxle()) { // no plano, o eixo mantem as rodas em pe mesmo com a carroceria inclinada
                double step = j < 0 || touches[j] == null ? 0.0 : Math.abs(touches[i].height() - touches[j].height());
                now[i].upright = 1.0 - Math.min(MOST_LOST, TILT_LOSS * step);
            } else {
                now[i].upright = 1.0 - Math.min(MOST_LEANED, LEAN_LOSS * lean);
            }
            if (rig.kind() == SuspensionKind.ARTICULATED && j > i && touches[j] != null) {
                double a = touches[i].distance();
                double b = touches[j].distance();
                double swing = Math.clamp(0.5 * (b - a), -SWING, SWING);
                touches[i] = touches[i].at(a + swing);
                touches[j] = touches[j].at(b - swing);
            }
        }
    }
}
