package com.mechanica.industrial.water;

import com.mechanica.physics.power.TorqueSource;
import java.util.ArrayList;
import java.util.List;

/**
 * Tamanhos de roda de agua. As duas chegam a mesma rotacao, a dos motores do mod, por uma caixa de engrenagens no cubo: uma roda de
 * verdade da umas dez voltas por minuto. A maior tem o triplo da forca.
 */
public enum WheelSize {
    /** Tres blocos de altura; ate 3 kW. */
    SMALL(1, 400.0, 3_000.0, 60.0),
    /** Cinco blocos; ate 9 kW, pouco mais da metade do motor a combustivel. */
    LARGE(2, 1_200.0, 9_000.0, 400.0);

    private static final double NO_LOAD_OMEGA = 30.0;
    /** Blocos de cachoeira que tocam a roda numa queda de um bloco de largura: com eles, forca total. */
    private static final double FULL_PUSH = 3.0;
    /** A corrente de um riacho empurra a metade do que empurra a agua que cai. */
    private static final double STREAM = 0.5;

    /** Bloco ao lado do cubo, no plano da roda. */
    public record Cell(int u, int v) {}

    private final int radius;
    private final TorqueSource torque;
    private final double inertia;
    private final List<Cell> cells;

    WheelSize(int radius, double stallTorque, double watts, double inertia) {
        this.radius = radius;
        this.torque = new TorqueSource(stallTorque, NO_LOAD_OMEGA, 0.5 * stallTorque, 1.0, watts);
        this.inertia = inertia;
        List<Cell> found = new ArrayList<>();
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                boolean corner = radius > 1 && Math.abs(u) == radius && Math.abs(v) == radius; // a roda e redonda
                if ((u != 0 || v != 0) && !corner) {
                    found.add(new Cell(u, v));
                }
            }
        }
        this.cells = List.copyOf(found);
    }

    /** Blocos do centro ate a borda. */
    public int radius() {
        return radius;
    }

    public TorqueSource torque() {
        return torque;
    }

    /** kg·m². */
    public double inertia() {
        return inertia;
    }

    /** Blocos por onde a roda passa: nenhum pode ser solido. */
    public List<Cell> cells() {
        return cells;
    }

    /**
     * Empurrao da agua de um bloco, pelo braco de alavanca: agua que cai perto do cubo quase nao empurra.
     *
     * @param du para onde a agua vai, no plano da roda, de -1 a 1
     * @param falling verdadeiro se ela cai
     */
    public double push(Cell c, double du, double dv, boolean falling) {
        return (c.u * dv - c.v * du) / radius * (falling ? 1.0 : STREAM);
    }

    /** Fracao da forca total, de -1 a 1, para a soma dos empurroes. O sinal e o sentido. */
    public static double strength(double push) {
        return Math.max(-1.0, Math.min(1.0, push / FULL_PUSH));
    }
}
