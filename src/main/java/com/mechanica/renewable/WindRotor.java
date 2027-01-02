package com.mechanica.renewable;

/**
 * Rotor de vento: potencia {@code P = ½ ρ A v³ Cp}, limitada ao que o gerador ou o eixo aguenta. Abaixo do vento de partida
 * nao gira; acima do vento de corte as pas se poem de lado e o freio segura.
 *
 * @param radius raio do disco (m)
 * @param cp coeficiente de potencia (o limite de Betz e 0,593)
 * @param ratedWatts potencia maxima (W)
 * @param cutIn vento de partida (m/s)
 * @param cutOut vento de corte (m/s); infinito se nao tem
 * @param tipSpeedRatio velocidade da ponta da pa sobre a do vento
 */
public record WindRotor(double radius, double cp, double ratedWatts, double cutIn, double cutOut, double tipSpeedRatio) {
    public static final double AIR_DENSITY = 1.225;
    public static final double BETZ = 16.0 / 27.0;

    public WindRotor {
        if (!(radius > 0.0) || !(cp > 0.0) || cp > BETZ || !(ratedWatts > 0.0) || !(cutOut > cutIn) || !(tipSpeedRatio > 0.0)) {
            throw new IllegalArgumentException("Rotor invalido: r=" + radius + " cp=" + cp + " P=" + ratedWatts);
        }
    }

    public double area() {
        return Math.PI * radius * radius;
    }

    /** Potencia no vento dado (W). */
    public double watts(double wind) {
        if (wind < cutIn || wind >= cutOut) {
            return 0.0;
        }
        return Math.min(ratedWatts, 0.5 * AIR_DENSITY * area() * wind * wind * wind * cp);
    }

    /** Vento em que chega ao maximo (m/s). */
    public double ratedWind() {
        return Math.cbrt(ratedWatts / (0.5 * AIR_DENSITY * area() * cp));
    }

    /** Rotacao do rotor (rad/s); com o maximo, o controle das pas segura o giro do vento nominal. */
    public double omega(double wind) {
        if (wind < cutIn || wind >= cutOut) {
            return 0.0;
        }
        return tipSpeedRatio * Math.min(wind, ratedWind()) / radius;
    }

    /** Verdadeiro se o vento passou do corte: pas de lado, rotor freado. */
    public boolean feathered(double wind) {
        return wind >= cutOut;
    }
}
