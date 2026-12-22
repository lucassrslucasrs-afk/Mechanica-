package com.mechanica.physics.propulsion;

import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;

/**
 * Empuxo e torque de uma helice.
 *
 * <p>Empuxo: {@code T = CT(J) rho n² D^4}, com CT caindo em linha reta ate zero quando o avanco alcanca o passo. Potencia:
 * teoria do disco atuador, {@code P = T (V + vi) + P_perfil}, com {@code T = 2 rho A (V + vi) vi}. Como a potencia sai do
 * empuxo, o rendimento nunca passa do ideal de Froude, qualquer que seja a geometria.
 *
 * <p>Os coeficientes da geometria sao aproximacoes de GAMEPLAY ajustadas a ordem de grandeza de helices comuns.
 */
public final class Propeller {
    /** CT parado por unidade de solidez e de passo/diametro. */
    private static final double THRUST_FACTOR = 1.2;
    /** Passo/diametro acima do qual as pas estolam paradas: mais passo nao da mais empuxo. */
    private static final double STALL_PITCH = 1.0;
    /** Avanco de empuxo zero em relacao ao passo geometrico: as pas sao curvas. */
    private static final double ZERO_THRUST_ADVANCE = 1.1;
    /** Potencia de atrito das pas, CP por unidade de solidez: pi^4 / 32 · cd0, com cd0 = 0,013. */
    private static final double PROFILE_FACTOR = 0.04;
    /** Aproveitamento girando ao contrario, com as pas de costas. */
    private static final double REVERSE_THRUST = 0.7;
    private static final double MIN_OMEGA = 1.0e-3;

    private final PropellerSpec spec;
    private final double staticThrust;
    private final double zeroThrustAdvance;
    private final double profilePower;

    public Propeller(PropellerSpec spec) {
        this.spec = spec;
        double ratio = spec.pitchMeters() / spec.diameterMeters();
        this.staticThrust = THRUST_FACTOR * spec.solidity() * Math.min(ratio, STALL_PITCH);
        this.zeroThrustAdvance = ZERO_THRUST_ADVANCE * ratio;
        this.profilePower = PROFILE_FACTOR * spec.solidity();
    }

    public PropellerSpec spec() {
        return spec;
    }

    /**
     * @param omega rotacao do eixo (rad/s); negativa inverte o empuxo
     * @param airspeed velocidade do veiculo em relacao ao ar, ao longo do eixo de empuxo (m/s)
     */
    public PropellerState at(double omega, double airspeed, double airDensity) {
        if (!Double.isFinite(omega) || !Double.isFinite(airspeed) || !(airDensity >= 0.0) || !Double.isFinite(airDensity)) {
            throw new IllegalArgumentException("Condicao invalida: " + omega + ", " + airspeed + ", " + airDensity);
        }
        double spin = Math.abs(omega);
        if (spin < MIN_OMEGA || airDensity == 0.0) {
            return PropellerState.STOPPED;
        }
        double direction = Math.signum(omega);
        double v = direction * airspeed; // avanco no sentido em que ela empurra
        double d = spec.diameterMeters();
        double n = spin / Rotation.TWO_PI;
        double j = v / (n * d);
        double ct = Math.clamp(staticThrust * (1.0 - j / zeroThrustAdvance), -staticThrust, staticThrust);
        double scale = airDensity * n * n * d * d * d * d;
        double thrust = scale * ct * (direction > 0.0 ? 1.0 : REVERSE_THRUST);
        double power = airPower(thrust, v, airDensity) + profilePower * scale * n * d;
        PropellerState.Regime regime = spin > Rotation.rpmToRadPerSecond(spec.maxRpm()) ? PropellerState.Regime.OVERSPEED
                : thrust < 0.0 ? PropellerState.Regime.WINDMILL : PropellerState.Regime.PROPELLING;
        return new PropellerState(regime, direction * thrust, power / spin, power, thrust * v, j);
    }

    /** Potencia entregue ao ar (W). */
    private double airPower(double thrust, double v, double density) {
        double k = thrust / (2.0 * density * spec.diskAreaM2());
        if (v < 0.0) {
            // descendo sobre a propria esteira: a teoria nao vale; usa a potencia de pairar, sem devolver energia
            return Math.abs(thrust) * Math.sqrt(Math.abs(k));
        }
        double induced = -0.5 * v + Math.sqrt(Math.max(0.0, 0.25 * v * v + k));
        return thrust * (v + induced);
    }

    /** Empuxo parado (N) que uma potencia no eixo consegue sustentar (com a rotacao que a absorve). */
    public double staticThrust(double shaftWatts, double airDensity) {
        double d = spec.diameterMeters();
        PropellerState one = at(Rotation.TWO_PI, 0.0, airDensity); // 1 volta/s: P cresce com n³ e T com n²
        double n = Math.cbrt(Math.max(0.0, shaftWatts) / one.shaftWatts());
        return staticThrust * airDensity * n * n * d * d * d * d;
    }

    /**
     * Carga equivalente para a rede mecanica na condicao atual; recalcular a cada tick. No catavento a carga e nula e a
     * parcela que o ar devolve deve ser tratada como fonte.
     */
    public LoadProfile load(double omega, double airspeed, double airDensity) {
        double w = Math.max(Math.abs(omega), 1.0);
        PropellerState s = at(omega < 0.0 ? -w : w, airspeed, airDensity);
        return new LoadProfile(0.0, 0.0, Math.max(0.0, s.shaftTorqueNm()) / (w * w));
    }
}
