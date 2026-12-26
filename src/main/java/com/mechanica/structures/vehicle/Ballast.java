package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Tanques de lastro de um submarino. Enchem para ele descer e se esvaziam para subir; sem comando, seguram a profundidade em que o piloto
 * soltou a tecla. Cada um leva a agua que o deixa nivelado. Desligado, o ar comprimido os esvazia, e ele volta sozinho a superficie.
 */
public final class Ballast {
    /** Agua que cabe num tanque (kg). */
    public static final double CAPACITY = 1000.0;
    /** Parte do tanque por segundo. */
    private static final double FLOOD_RATE = 0.2;
    private static final double BLOW_RATE = 0.3;
    /** Bomba de cada tanque, enquanto troca agua (W). */
    private static final double PUMP_WATTS = 2000.0;
    /** Subida e descida (m/s), e o controle delas. */
    private static final double DIVE_SPEED = 2.0;
    private static final double DEPTH_GAIN = 0.4;
    private static final double SPEED_GAIN = 1.5;
    /** Diferenca que vale ligar a bomba. */
    private static final double DEAD_BAND = 1.0e-3;
    /** Passadas para repartir o que nao coube num tanque cheio ou vazio. */
    private static final int PASSES = 6;

    private final List<Vector3dc> tanks;
    private final FlightAxes axes;
    private final double[] fill;
    private boolean diving;
    private double hold = Double.NaN;

    Ballast(List<Vector3dc> tanks, FlightAxes axes) {
        this.tanks = List.copyOf(tanks);
        this.axes = axes;
        this.fill = new double[tanks.size()];
    }

    /** O casco no passo anterior. @param lift empuxo da agua (N) @param middle onde ele age, na grade local @param submerged nada ficou para fora */
    public record Water(double lift, Vector3dc middle, boolean submerged) {
        static final Water NONE = new Water(0.0, new Vector3d(), false);
    }

    /** Quanto dos tanques esta cheio, de 0 a 1. */
    double level() {
        return Arrays.stream(fill).average().orElse(0.0);
    }

    /**
     * Um passo: troca a agua e poe o peso dela no corpo.
     *
     * @param vertical 1 sobe, -1 desce, 0 fica
     * @param on ligado
     * @return potencia das bombas (W)
     */
    double tick(RigidBody body, int vertical, boolean on, Water water, double seconds) {
        double altitude = body.position().y();
        if (!on || vertical > 0 && !water.submerged()) {
            diving = false;
        } else if (vertical < 0) {
            diving = true;
        }
        if (vertical != 0 || !diving || Double.isNaN(hold)) {
            hold = altitude;
        }
        double[] wanted = diving ? wanted(body, vertical, altitude, water) : new double[fill.length];
        double watts = 0.0;
        for (int i = 0; i < fill.length; i++) {
            double change = Math.clamp(wanted[i] - fill[i], -BLOW_RATE * seconds, FLOOD_RATE * seconds);
            fill[i] += change;
            watts += on && Math.abs(change) > DEAD_BAND * seconds ? PUMP_WATTS : 0.0;
            if (fill[i] > 0.0) {
                body.applyForce(new Vector3d(0.0, -Constants.STANDARD_GRAVITY * CAPACITY * fill[i], 0.0), body.toWorld(tanks.get(i), new Vector3d()));
            }
        }
        return watts;
    }

    private double[] wanted(RigidBody body, int vertical, double altitude, Water water) {
        double climb = vertical != 0 ? DIVE_SPEED * vertical : Math.clamp(DEPTH_GAIN * (hold - altitude), -DIVE_SPEED, DIVE_SPEED);
        double acceleration = SPEED_GAIN * (climb - body.velocity().y());
        double floats = water.lift() / Constants.STANDARD_GRAVITY; // kg que a agua segura
        double kilograms = floats - body.massKg() - floats * acceleration / Constants.STANDARD_GRAVITY; // a agua em volta anda junto: conta o que ele desloca
        // na superficie as ondas seguram a descida: enche tudo de uma vez ate ele sumir
        double each = vertical < 0 && !water.submerged() ? 1.0 : Math.clamp(kilograms / (CAPACITY * fill.length), 0.0, 1.0);
        double[] out = new double[fill.length];
        Arrays.fill(out, each);
        Vector3d arm = new Vector3d(water.middle()).sub(body.mass().center());
        for (Vector3d along : List.of(new Vector3d(axes.forward()), axes.right())) {
            level(out, body, along, floats * arm.dot(along), each);
        }
        for (int i = 0; i < out.length; i++) {
            out[i] = Math.clamp(out[i], 0.0, 1.0);
        }
        for (int k = 0; k < PASSES; k++) { // o total manda: e ele que decide a profundidade
            double missing = each * out.length - Arrays.stream(out).sum();
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < out.length; i++) {
                if (missing > 0.0 ? out[i] < 1.0 : out[i] > 0.0) {
                    free.add(i);
                }
            }
            for (int i : free) {
                out[i] = Math.clamp(out[i] + missing / free.size(), 0.0, 1.0);
            }
        }
        return out;
    }

    /** Reparte a agua de modo que o peso dela fique em equilibrio com o empuxo nesta direcao. @param moment kg.m a compensar */
    private void level(double[] out, RigidBody body, Vector3dc along, double moment, double each) {
        double mean = 0.0;
        for (Vector3dc t : tanks) {
            mean += t.dot(along) / tanks.size();
        }
        double spread = 0.0;
        for (Vector3dc t : tanks) {
            spread += Math.pow(t.dot(along) - mean, 2);
        }
        if (spread < 1.0) { // todos na mesma linha
            return;
        }
        double slope = (moment / CAPACITY - each * tanks.size() * (mean - body.mass().center().dot(along))) / spread;
        for (int i = 0; i < out.length; i++) {
            out[i] += slope * (tanks.get(i).dot(along) - mean);
        }
    }
}
