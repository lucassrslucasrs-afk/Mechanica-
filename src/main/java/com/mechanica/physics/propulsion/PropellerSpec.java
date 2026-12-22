package com.mechanica.physics.propulsion;

/**
 * Helice ou rotor.
 *
 * @param diameterMeters diametro do disco
 * @param pitchMeters passo: avanco por volta, se nao houvesse escorregamento
 * @param blades numero de pas
 * @param chordMeters largura media da pa
 * @param inertiaKgM2 momento de inercia em torno do eixo
 * @param maxRpm rotacao maxima segura
 */
public record PropellerSpec(double diameterMeters, double pitchMeters, int blades, double chordMeters, double inertiaKgM2,
                            double maxRpm) {
    /** Fracao do disco que as pas podem cobrir; acima disso atrapalham umas as outras. */
    public static final double MAX_SOLIDITY = 0.5;

    public PropellerSpec {
        for (double v : new double[] {diameterMeters, pitchMeters, chordMeters, inertiaKgM2, maxRpm}) {
            if (!(v > 0.0) || !Double.isFinite(v)) {
                throw new IllegalArgumentException("Medidas da helice devem ser > 0 e finitas: " + v);
            }
        }
        if (blades < 2) {
            throw new IllegalArgumentException("Uma helice tem pelo menos 2 pas: " + blades);
        }
        double solidity = 2.0 * blades * chordMeters / (Math.PI * diameterMeters);
        if (solidity > MAX_SOLIDITY) {
            throw new IllegalArgumentException("Pas demais ou largas demais para o disco: " + solidity);
        }
    }

    public double diskAreaM2() {
        return Math.PI * diameterMeters * diameterMeters / 4.0;
    }

    /** Area das pas / area do disco. */
    public double solidity() {
        return 2.0 * blades * chordMeters / (Math.PI * diameterMeters);
    }
}
