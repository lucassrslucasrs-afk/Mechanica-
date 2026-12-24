package com.mechanica.mechanical;

/**
 * Freio automatico de eixos sem nenhuma fonte ligada. So com o atrito dos rolamentos, um motor desligado levaria de 50 s a um minuto e
 * meio para parar, levando junto tudo o que estivesse ligado nele. Freia por rotacao, e nao por forca: uma linha grande para no mesmo
 * tempo que uma pequena.
 *
 * @param graceSeconds espera antes de frear: uma fonte pode falhar por alguns ticks
 * @param decaySeconds tempo em que a rotacao cai para cerca de um terco
 * @param floor quanto a rotacao cai por segundo, alem disso (rad/s²)
 */
public record IdleBrake(double graceSeconds, double decaySeconds, double floor) {
    /** Um motor na rotacao de trabalho (30 rad/s) para em cerca de 2 s. */
    public static final IdleBrake STANDARD = new IdleBrake(0.25, 0.7, 4.0);

    public IdleBrake {
        if (!(graceSeconds >= 0.0 && decaySeconds > 0.0 && floor > 0.0)) {
            throw new IllegalArgumentException("Freio invalido");
        }
    }

    double slow(double omega, double dt) {
        double left = Math.abs(omega) * Math.exp(-dt / decaySeconds) - floor * dt;
        return left <= 0.0 ? 0.0 : Math.copySign(left, omega);
    }
}
