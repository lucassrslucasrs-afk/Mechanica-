package com.mechanica.backpack.propulsion;

/**
 * Os cinco modos de voo. Cada um e um controlador que decide a aceleracao pedida (blocos/tick²) a partir do comando e da
 * velocidade atual; a fisica ({@link ThrustMotion}) e os recursos do servidor decidem o resto.
 *
 * <ul>
 *   <li>Impulso curto: dois toques dao 0,6 s de empuxo total para cima e para onde se anda, e desarma.</li>
 *   <li>Ascensao controlada: segurando o pulo sobe a 5 m/s no maximo; soltar corta.</li>
 *   <li>Deslocamento horizontal: segura a altura sozinho; pulo sobe devagar, agachar desce devagar; anda ate 12 m/s.</li>
 *   <li>Frenagem: sem tocar em nada, freia a queda ate 3 m/s e a velocidade horizontal (pouso seguro).</li>
 *   <li>Economia: como a ascensao, mas a no maximo 60% do empuxo e mais devagar.</li>
 * </ul>
 */
public enum ThrustMode {
    BURST, ASCENT, HORIZONTAL, BRAKE, ECO;

    public static final int BURST_TICKS = 12;
    public static final double ASCENT_SPEED = 0.25;
    public static final double HOLD_CLIMB = 0.15;
    public static final double SAFE_FALL = -0.15;
    public static final double ECO_SHARE = 0.6;

    public ThrustMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Maior fracao do empuxo que o modo usa. */
    public double cap() {
        return this == ECO ? ECO_SHARE : 1.0;
    }

    /** Limite da velocidade horizontal do modo (blocos/tick). */
    public double maxHorizontal() {
        return switch (this) {
            case HORIZONTAL, BURST -> ThrustMotion.MAX_HORIZONTAL;
            case ECO -> 0.35;
            default -> 0.4;
        };
    }

    /**
     * A aceleracao que o modo pede.
     *
     * @param up pulo apertado
     * @param down agachado
     * @param dx direcao horizontal pedida no mundo (norma ate 1)
     * @param aMax aceleracao que o empuxo disponivel da (blocos/tick²)
     * @param burstLeft ticks que ainda restam do impulso curto
     * @return {ax, ay, az}, com ay >= 0 (os propulsores so empurram para cima e para os lados) e norma ate {@code aMax}
     */
    public double[] accel(boolean up, boolean down, double dx, double dz, double vx, double vy, double vz, double aMax, int burstLeft) {
        double cap = aMax * cap();
        double ay = 0.0;
        double ax = 0.0;
        double az = 0.0;
        double g = ThrustMotion.GAME_GRAVITY;
        switch (this) {
            case BURST -> {
                if (burstLeft > 0) {
                    ay = cap;
                    ax = dx * cap;
                    az = dz * cap;
                }
            }
            case ASCENT, ECO -> {
                double target = this == ECO ? 0.6 * ASCENT_SPEED : ASCENT_SPEED;
                if (up) {
                    ay = Math.max(0.0, g + (target - vy));
                }
                ax = dx * cap * ThrustMotion.HORIZONTAL_SHARE;
                az = dz * cap * ThrustMotion.HORIZONTAL_SHARE;
            }
            case HORIZONTAL -> {
                double target = up ? HOLD_CLIMB : down ? -HOLD_CLIMB : 0.0;
                ay = Math.max(0.0, g + (target - vy) * 0.5);
                ax = dx * cap * ThrustMotion.HORIZONTAL_SHARE;
                az = dz * cap * ThrustMotion.HORIZONTAL_SHARE;
            }
            case BRAKE -> {
                if (vy < SAFE_FALL) {
                    ay = g + (SAFE_FALL - vy);
                }
                ax = -vx * 0.3;
                az = -vz * 0.3;
            }
        }
        double n = Math.sqrt(ax * ax + ay * ay + az * az);
        if (n > cap && n > 0.0) {
            ax *= cap / n;
            ay *= cap / n;
            az *= cap / n;
        }
        return new double[] {ax, ay, az};
    }

    /** Aplica uma aceleracao a velocidade com os limites do modo. */
    public double[] apply(double vx, double vy, double vz, double[] a) {
        double nx = vx + a[0];
        double ny = Math.min(ThrustMotion.MAX_UP, vy + a[1]);
        double nz = vz + a[2];
        double speed = Math.hypot(nx, nz);
        double max = maxHorizontal();
        if (speed > max && speed > Math.hypot(vx, vz)) { // nao acelera alem do limite; o que ja tinha, o ar tira
            double keep = Math.max(max, Math.hypot(vx, vz));
            nx *= keep / speed;
            nz *= keep / speed;
        }
        return new double[] {nx, ny, nz};
    }
}
