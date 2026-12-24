package com.mechanica.structures.bearing;

import com.mechanica.api.network.Face;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.selection.GridPos;
import org.joml.Vector3dc;

/**
 * Movimento de uma estrutura presa a um bloco do mundo, contado por um so numero: angulo (rad) no mancal, avanco (m) no pistao.
 * Com curso limitado ela so se move entre o zero e o fim, para o lado em que foi primeiro: assim uma porta que fecha para no
 * batente em vez de passar para o outro lado.
 */
public abstract sealed class Mount permits Swing, Slide {
    private double value;
    private int side;
    private boolean homing;

    /** @param side lado do curso limitado: +1, -1, ou 0 se ainda nao saiu do lugar */
    protected Mount(double value, int side) {
        if (!Double.isFinite(value) || side < -1 || side > 1) {
            throw new IllegalArgumentException("Movimento invalido: " + value + ", " + side);
        }
        this.value = value;
        this.side = side;
    }

    /** Bloco do mundo que segura a estrutura. */
    public abstract GridPos anchor();

    /** Lado dele em que a estrutura esta. */
    public abstract Face facing();

    /**
     * Pose da estrutura, cujo bloco local (0, 0, 0) e o que encosta no bloco que a segura.
     *
     * @param center centro de massa na grade local
     * @param speed por segundo, na unidade do movimento
     */
    public abstract BodyState pose(Vector3dc center, double value, double speed);

    /** Valor mais proximo em que a estrutura pode voltar a ser blocos. */
    public abstract double rest(double value);

    /** Quanto anda por segundo com o eixo nesta rotacao (rad/s). */
    public abstract double speed(double shaftOmega);

    /**
     * Torque que o eixo sente (N·m), sempre contra o movimento.
     *
     * @param speed parado, vale o lado pior, porque ainda nao se sabe para onde vai
     * @param slipping no fim do curso ou travada: o eixo gira solto e nao ergue nada
     */
    public abstract double shaftTorque(MassProperties mass, double speed, boolean slipping);

    /** Quanto a estrutura pode entrar no terreno antes de parar (m). */
    public abstract double maxDepth();

    protected abstract double homingSpeed();

    public final double value() {
        return value;
    }

    public final int side() {
        return side;
    }

    /** Voltando para onde pode ser desmontada. */
    public final boolean homing() {
        return homing;
    }

    public final void setHoming(boolean now) {
        homing = now;
    }

    /** Verdadeiro se ja esta onde pode ser desmontada. */
    public final boolean atRest() {
        return value == rest(value);
    }

    /** Valor daqui a {@code dt} segundos se nada atrapalhar. @param limit fim do curso; infinito = livre */
    public final double next(double speed, double limit, double dt) {
        if (homing) {
            double left = rest(value) - value;
            double step = homingSpeed() * dt;
            return Math.abs(left) <= step ? rest(value) : value + Math.copySign(step, left);
        }
        double wanted = value + speed * dt;
        if (limit == Double.POSITIVE_INFINITY) {
            return wanted;
        }
        boolean positive = side == 0 ? wanted > 0.0 : side > 0;
        double low = positive ? 0.0 : -limit;
        double high = positive ? limit : 0.0;
        // fora do curso (ele mudou com a estrutura presa): so pode voltar, sem saltar
        return Math.clamp(wanted, Math.min(low, value), Math.max(high, value));
    }

    public void moveTo(double next) {
        if (side == 0 && next != 0.0) {
            side = next > 0.0 ? 1 : -1;
        }
        value = next;
    }
}
