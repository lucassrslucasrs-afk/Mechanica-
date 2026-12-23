package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.physics.propulsion.Propeller;
import com.mechanica.physics.propulsion.PropellerState;
import com.mechanica.physics.propulsion.RotorMount;
import com.mechanica.physics.rotation.Rotation;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Motor com helice, comandado por fracao do empuxo parado. Um regulador ajusta o torque para chegar a rotacao pedida,
 * dentro da potencia disponivel.
 */
public final class Engine {
    /** Para que serve, pela direcao em que empurra. */
    public enum Duty {
        THRUST,
        LIFT,
        /** Empurra de lado, como o rotor de cauda. */
        YAW
    }

    /** Alinhamento minimo com um eixo para ter a funcao dele. */
    private static final double ALIGNED = 0.7;
    /** Tempo de resposta do regulador (s). */
    private static final double RESPONSE = 0.2;
    /** Torque maximo em relacao ao de potencia plena. */
    private static final double TORQUE_MARGIN = 1.5;

    private final RotorMount mount;
    private final double maxWatts;
    private final Duty duty;
    private double omega;
    private double shaftWatts;
    // valores a potencia plena, parado, na densidade em cache
    private double density = Double.NaN;
    private double fullOmega;
    private double fullThrust;
    /** Quanto a helice empurra menos girando ao contrario. */
    private double reverseLoss;

    public Engine(RotorMount mount, double maxWatts, FlightAxes axes) {
        if (mount == null || !(maxWatts > 0.0) || !Double.isFinite(maxWatts)) {
            throw new IllegalArgumentException("Motor invalido");
        }
        this.mount = mount;
        this.maxWatts = maxWatts;
        this.duty = Math.abs(mount.axis().dot(axes.up())) > ALIGNED ? Duty.LIFT
                : Math.abs(mount.axis().dot(axes.forward())) > ALIGNED ? Duty.THRUST : Duty.YAW;
    }

    public RotorMount mount() {
        return mount;
    }

    public Duty duty() {
        return duty;
    }

    public double maxWatts() {
        return maxWatts;
    }

    public double omega() {
        return omega;
    }

    /** Rotacao em relacao a de potencia plena, sem sinal; zero antes do primeiro passo. */
    double effort() {
        return fullOmega > 0.0 ? Math.min(1.0, Math.abs(omega) / fullOmega) : 0.0;
    }

    /** Potencia usada no ultimo passo (W). */
    public double shaftWatts() {
        return shaftWatts;
    }

    private void prepare(double airDensity) {
        if (airDensity == density) {
            return;
        }
        density = airDensity;
        Propeller p = mount.propeller();
        double limit = Rotation.rpmToRadPerSecond(p.spec().maxRpm());
        double one = p.at(Rotation.TWO_PI, 0.0, airDensity).shaftWatts(); // potencia cresce com o cubo da rotacao
        fullOmega = one > 0.0 ? Math.min(limit, Rotation.TWO_PI * Math.cbrt(maxWatts / one)) : limit;
        fullThrust = p.at(fullOmega, 0.0, airDensity).thrustNewtons();
        reverseLoss = -fullThrust / p.at(-fullOmega, 0.0, airDensity).thrustNewtons();
    }

    /** Empuxo parado com tudo aberto (N). */
    double fullThrust(double airDensity) {
        prepare(airDensity);
        return fullThrust;
    }

    /** Torque que o corpo recebe em torno do centro de massa com tudo aberto, na grade local: empuxo e reacao do motor. */
    Vector3d fullTorque(Vector3dc center, double airDensity) {
        prepare(airDensity);
        double reaction = mount.propeller().at(fullOmega, 0.0, airDensity).shaftTorqueNm();
        return new Vector3d(mount.position()).sub(center).cross(mount.axis()).mul(fullThrust)
                .fma(mount.leftHanded() ? reaction : -reaction, mount.axis());
    }

    /**
     * Um passo do motor; aplica as forcas ao corpo.
     *
     * @param demand fracao do empuxo pleno, de -1 a 1
     * @param powerShare fracao da potencia plena que a fonte consegue dar agora
     * @param axis direcao do empuxo neste passo, na grade local (o rotor de um helicoptero inclina)
     */
    void step(RigidBody body, double demand, double powerShare, Vector3dc axis, AirState air, double seconds) {
        prepare(air.density());
        RotorMount now = new RotorMount(mount.propeller(), mount.position(), axis, mount.leftHanded());
        double needed = demand < 0.0 ? -demand * reverseLoss : demand;
        double target = Math.signum(demand) * fullOmega * Math.sqrt(Math.min(1.0, needed));
        double inertia = mount.propeller().spec().inertiaKgM2();
        PropellerState s = mount.propeller().at(omega, now.airspeed(body, air), air.density());
        double load = s.shaftTorqueNm() * Math.signum(omega);
        double torqueLimit = Math.min(TORQUE_MARGIN * maxWatts / fullOmega, maxWatts / Math.max(Math.abs(omega), 1.0e-3)) * powerShare;
        double motor = Math.clamp(load + inertia * (target - omega) / RESPONSE, -torqueLimit, torqueLimit);
        // o torque do ar cresce com o quadrado da rotacao: passo implicito, estavel com qualquer inercia
        double slope = Math.abs(omega) > 1.0e-3 ? 2.0 * Math.abs(load / omega) : 0.0;
        omega += (motor - load) * seconds / (inertia + seconds * slope);
        shaftWatts = Math.max(0.0, motor * omega);
        now.apply(body, omega, motor, air);
    }
}
