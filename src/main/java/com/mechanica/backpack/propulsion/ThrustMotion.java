package com.mechanica.backpack.propulsion;

/**
 * Como o empuxo vira movimento no jogo. A gravidade do jogo e 0,08 bloco/tick²; o empuxo entra como a fracao do peso que ele
 * segura (empuxo / peso × 0,08), entao com empuxo igual ao peso o jogador fica parado no ar, e mais pesado precisa de mais.
 * Limites: sobe ate 0,5 bloco/tick (10 m/s), anda ate 0,6 bloco/tick (12 m/s) na horizontal, que recebe metade da forca.
 * O mesmo calculo roda no cliente (que move o jogador) e no servidor (que confere).
 */
public final class ThrustMotion {
    private ThrustMotion() {}

    public static final double GAME_GRAVITY = 0.08;
    public static final double G = 9.81;
    public static final double MAX_UP = 0.5;
    public static final double MAX_HORIZONTAL = 0.6;
    public static final double HORIZONTAL_SHARE = 0.5;

    /** Relacao empuxo/peso. */
    public static double twr(double thrust, double kg) {
        return kg <= 0.0 ? 0.0 : thrust / (kg * G);
    }

    /** Quanto do empuxo maximo um comando pede: subir vale 1; andar sozinho vale a parte horizontal. */
    public static double want(boolean up, double forward, double strafe, double intensity) {
        double h = Math.min(1.0, Math.hypot(forward, strafe));
        double v = up ? 1.0 : 0.0;
        return Math.clamp(Math.max(v, h * HORIZONTAL_SHARE) * Math.clamp(intensity, 0.0, 1.0), 0.0, 1.0);
    }

    /**
     * A velocidade depois de um tick de empuxo (blocos/tick): {@code vy} ganha a aceleracao de subida, e a horizontal ganha na
     * direcao pedida (ja girada pelo olhar), sem passar dos limites.
     *
     * @param dirX direcao horizontal pedida, no mundo (norma ate 1)
     */
    public static double[] apply(double vx, double vy, double vz, double thrust, double kg, boolean up, double dirX, double dirZ) {
        double a = twr(thrust, kg) * GAME_GRAVITY;
        double h = Math.hypot(dirX, dirZ);
        double upShare = up ? (h > 0.0 ? 0.8 : 1.0) : 0.0;
        double hShare = h > 0.0 ? (up ? 0.6 : 1.0) : 0.0; // vetor de empuxo: inclinado quando sobe e anda
        double ny = up ? Math.min(MAX_UP, vy + a * upShare) : vy;
        double nx = vx;
        double nz = vz;
        if (h > 0.0) {
            double push = a * hShare * HORIZONTAL_SHARE / h;
            nx += dirX * push;
            nz += dirZ * push;
            double speed = Math.hypot(nx, nz);
            if (speed > MAX_HORIZONTAL) {
                nx *= MAX_HORIZONTAL / speed;
                nz *= MAX_HORIZONTAL / speed;
            }
        }
        return new double[] {nx, ny, nz};
    }
}
