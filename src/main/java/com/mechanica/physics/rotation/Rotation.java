package com.mechanica.physics.rotation;

/**
 * Conversoes centralizadas de velocidade de rotacao. Internamente a velocidade angular e sempre em
 * rad/s ({@code omega}); RPM existe na configuracao e na interface.
 *
 * <p>Convencao de sinal: omega > 0 e rotacao positiva em torno do eixo pela regra da mao direita (anti-horaria
 * vista da extremidade positiva do eixo); omega < 0 e o sentido oposto.
 */
public final class Rotation {
    public static final double TWO_PI = 2.0 * Math.PI;

    private Rotation() {}

    /** omega = RPM x 2 pi / 60 (rad/s). */
    public static double rpmToRadPerSecond(double rpm) {
        return rpm * TWO_PI / 60.0;
    }

    /** RPM = omega x 60 / (2 pi). */
    public static double radPerSecondToRpm(double omega) {
        return omega * 60.0 / TWO_PI;
    }

    /** Normaliza um angulo para [0, 2 pi). */
    public static double wrapAngle(double angleRad) {
        double w = angleRad - TWO_PI * Math.floor(angleRad / TWO_PI);
        // floor pode deixar w == 2 pi por arredondamento em angulos negativos minusculos
        return w >= TWO_PI ? 0.0 : w;
    }
}
