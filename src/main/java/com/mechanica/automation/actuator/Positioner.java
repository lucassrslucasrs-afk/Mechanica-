package com.mechanica.automation.actuator;

/** Mecanismo de posicionamento: vai ate a posicao pedida, de 0 a 1, com velocidade limitada. */
public final class Positioner {
    private final double perSecond;
    private double position;
    private double target;

    /**
     * @param position posicao inicial, ja parada nela
     * @param travelSeconds tempo de um extremo ao outro
     */
    public Positioner(double position, double travelSeconds) {
        if (!(travelSeconds > 0.0) || !Double.isFinite(travelSeconds)) {
            throw new IllegalArgumentException("Tempo de percurso invalido: " + travelSeconds);
        }
        this.perSecond = 1.0 / travelSeconds;
        this.target = clamp(position);
        this.position = target;
    }

    public double position() {
        return position;
    }

    public double target() {
        return target;
    }

    /** Retorna o alvo aceito, limitado a [0, 1]. */
    public double moveTo(double requested) {
        target = clamp(requested);
        return target;
    }

    /** Retorna verdadeiro se saiu do lugar. */
    public boolean advance(double seconds) {
        if (position == target) {
            return false;
        }
        double step = perSecond * seconds;
        position = Math.abs(target - position) <= step ? target : position + Math.copySign(step, target - position);
        return true;
    }

    static double clamp(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Posicao invalida: " + value);
        }
        return Math.clamp(value, 0.0, 1.0);
    }
}
