package com.mechanica.structures.bearing;

/**
 * Quanto uma estrutura presa ja girou. Com curso limitado ela so se move entre a posicao de montagem e o fim do curso, para o
 * lado em que foi primeiro: assim uma porta que fecha para no batente em vez de passar para o outro lado.
 */
public final class Swing {
    /** Velocidade para voltar a encaixar (rad/s). */
    static final double HOMING_SPEED = 1.5;
    private static final double TURN = 2.0 * Math.PI;

    private final Hinge hinge;
    private double angle;
    private int side;
    private boolean homing;

    /** @param side lado do curso limitado: +1, -1, ou 0 se ainda nao saiu do lugar */
    public Swing(Hinge hinge, double angle, int side) {
        if (hinge == null || !Double.isFinite(angle) || side < -1 || side > 1) {
            throw new IllegalArgumentException("Giro invalido: " + angle + ", " + side);
        }
        this.hinge = hinge;
        this.angle = angle;
        this.side = side;
    }

    public Hinge hinge() {
        return hinge;
    }

    public double angle() {
        return angle;
    }

    public int side() {
        return side;
    }

    /** Voltando para onde pode ser desmontada. */
    public boolean homing() {
        return homing;
    }

    public void setHoming(boolean now) {
        homing = now;
    }

    /** Verdadeiro se ja esta onde pode ser desmontada. */
    public boolean atRest() {
        return angle == hinge.rest(angle);
    }

    /** Angulo daqui a {@code dt} segundos se nada atrapalhar. @param omega rad/s que o mancal pede */
    public double next(double omega, Travel travel, double dt) {
        if (homing) {
            double left = hinge.rest(angle) - angle;
            double step = HOMING_SPEED * dt;
            return Math.abs(left) <= step ? hinge.rest(angle) : angle + Math.copySign(step, left);
        }
        double wanted = angle + omega * dt;
        if (travel == Travel.FREE) {
            return wanted;
        }
        boolean positive = side == 0 ? wanted > 0.0 : side > 0;
        double low = positive ? 0.0 : -travel.limit();
        double high = positive ? travel.limit() : 0.0;
        // fora do curso (ele mudou com a estrutura presa): so pode voltar, sem saltar
        return Math.clamp(wanted, Math.min(low, angle), Math.max(high, angle));
    }

    public void moveTo(double next) {
        if (side == 0 && next != 0.0) {
            side = next > 0.0 ? 1 : -1;
        }
        // uma volta inteira nao muda nada, e o angulo nao perde precisao com o tempo
        angle = Math.abs(next) > TURN ? Math.IEEEremainder(next, TURN) : next;
    }
}
