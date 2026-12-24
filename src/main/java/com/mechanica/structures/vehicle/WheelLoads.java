package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.MassProperties;
import java.util.List;
import org.joml.Vector3d;

/** Quanto do veiculo cada roda sustenta parada: as mais perto do peso levam mais. */
final class WheelLoads {
    /** Nenhuma roda fica com menos que isto de uma parte igual: ela ainda precisa agarrar. */
    private static final double LEAST = 0.15;
    /** Poe um pouco de rigidez onde as rodas estao numa linha so (m2). */
    private static final double RIDGE = 0.01;

    private WheelLoads() {}

    /** Massa (kg) sobre cada roda, na ordem delas. */
    static double[] of(List<Wheel> wheels, MassProperties mass, FlightAxes axes) {
        // a carga varia por igual de uma roda a outra: a soma e o peso, e ele nao tomba para nenhum lado
        int n = wheels.size();
        double[] front = new double[n];
        double[] right = new double[n];
        double f = 0.0;
        double r = 0.0;
        double ff = RIDGE;
        double rr = RIDGE;
        double fr = 0.0;
        for (int i = 0; i < n; i++) {
            Vector3d arm = new Vector3d(wheels.get(i).mount()).sub(mass.center());
            front[i] = arm.dot(axes.forward());
            right[i] = arm.dot(axes.right());
            f += front[i];
            r += right[i];
            ff += front[i] * front[i];
            rr += right[i] * right[i];
            fr += front[i] * right[i];
        }
        double even = ff * rr - fr * fr;
        double byFront = r * fr - f * rr;
        double byRight = f * fr - r * ff;
        double scale = mass.massKg() / (n * even + f * byFront + r * byRight);
        double[] out = new double[n];
        double total = 0.0;
        for (int i = 0; i < out.length; i++) {
            out[i] = Math.max(LEAST * mass.massKg() / out.length, scale * (even + byFront * front[i] + byRight * right[i]));
            total += out[i];
        }
        for (int i = 0; i < out.length; i++) {
            out[i] *= mass.massKg() / total;
        }
        return out;
    }
}
