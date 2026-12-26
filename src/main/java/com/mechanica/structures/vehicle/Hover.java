package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Computador de voo de uma nave. Decide a velocidade e a inclinacao que ela deve ter, e {@link ThrusterMix} descobre que propulsores fazem
 * isso. Sem comando, ela para no ar. O que os propulsores da frente e dos lados nao alcancam, ela faz se inclinando.
 */
final class Hover {
    /** Torque de um giroscopio em cada eixo (N m). */
    static final double GYRO_TORQUE = 400_000.0;
    private static final double G = Constants.STANDARD_GRAVITY;
    // velocidade
    private static final double CLIMB = 8.0;
    private static final double CLIMB_GAIN = 1.5;
    private static final double MAX_CLIMB_ACCELERATION = 4.0;
    private static final double HOLD_GAIN = 0.6;
    private static final double SETTLE = 0.3;
    private static final double MAX_LOST = 3.0;
    private static final double MAX_TRIM = 0.3;
    private static final double AHEAD = 150.0;
    private static final double ASTERN = 15.0;
    private static final double SPEED_GAIN = 0.6;
    private static final double MAX_ACCELERATION = 8.0;
    private static final double BRAKING = 4.0;
    /** Descida permitida por metro de altura, e no toque (m/s). */
    private static final double SINK_PER_METER = 0.35;
    private static final double TOUCHDOWN = 1.0;
    private static final double UNMANNED_SINK = 3.0;
    /** Descendo sem sair do lugar por este tempo (s), ja pousou. */
    private static final double LANDED_SECONDS = 0.6;
    private static final double STILL = 0.15;
    // inclinacao
    private static final double MAX_LEAN = Math.toRadians(25);
    private static final double TURN = 0.7;
    /** Depressa, vira mais devagar: velocidade vezes giro (m/s2). */
    private static final double TURN_FORCE = 12.0;
    /** Com menos aceleracao que isto nos propulsores da frente (m/s2), ela tambem se inclina para andar. */
    private static final double WEAK_PUSH = 1.5;
    private static final double RATE_GAIN = 3.0;
    private static final double ANGLE_GAIN = 2.0;
    private static final double MAX_SPIN = 3.0;
    /** Parte do torque dos propulsores que se pode gastar para girar. */
    private static final double THRUST_SHARE = 0.25;
    /** Parte do torque disponivel com que ele conta para parar o giro. */
    private static final double RESERVE = 0.5;
    /** Quanto a mais do peso os propulsores de cima precisam segurar. */
    private static final double LIFT_MARGIN = 1.1;
    // piloto automatico
    private static final double CRUISE = 80.0;
    private static final double CLEARANCE = 25.0;
    private static final double LOW = 8.0;
    private static final double SLOWING = 2.2;
    private static final double NEAR_GAIN = 0.4;
    private static final double AIMED = 0.3;
    private static final double CLOSE = 15.0;
    private static final double ARRIVED = 1.5;

    private final List<Thruster> thrusters;
    private final double gyro;
    private final FlightAxes axes;
    private final ThrusterMix mix;
    private double hold = Double.NaN;
    private boolean landed = true;
    /** Correcoes que se acumulam: da subida (m/s) e da inclinacao (rad). */
    private double lost;
    private double leanPitch;
    private double leanRoll;
    /** Rumo que ela segura (rad); NaN enquanto o piloto vira. */
    private double heading = Double.NaN;
    /** Ja esta em cima do destino. */
    private boolean arrived;
    private double stillFor;
    private Vector3d course;
    private double floor = Double.NaN;
    private double watts;

    Hover(List<Thruster> thrusters, int gyros, FlightAxes axes) {
        this.thrusters = thrusters;
        this.gyro = gyros * GYRO_TORQUE;
        this.axes = axes;
        this.mix = new ThrusterMix(thrusters, gyros);
    }

    /** Pousada, com os propulsores parados. */
    boolean landed() {
        return landed;
    }

    /** Destino do piloto automatico, ou nulo. */
    Vector3dc course() {
        return course;
    }

    void setCourse(Vector3dc target) {
        course = target == null ? null : new Vector3d(target);
        arrived = false;
        hold = Double.NaN;
    }

    /** Ponto mais alto do terreno no caminho (m no mundo); NaN se desconhecido. */
    void setFloor(double height) {
        floor = height;
    }

    double watts() {
        return watts;
    }

    /** O que a nave quer fazer neste passo: velocidade no mundo e giro. */
    private record Wish(double climb, double x, double z, double turn, boolean landing) {}

    /**
     * @param height do centro de massa ate o chao (m)
     * @param supply W
     * @return falso se a energia nao basta
     */
    boolean step(RigidBody body, PilotKeys keys, boolean manned, boolean on, AttitudeReading now, double height, double supply, double seconds) {
        if (!on) {
            landed = true;
            course = null;
            hold = Double.NaN;
            thrusters.forEach(t -> t.step(body, 0.0, seconds));
            watts = 0.0;
            return true;
        }
        if (course != null && !keys.equals(PilotKeys.NONE)) {
            setCourse(null); // o piloto assumiu
        }
        landed &= keys.vertical() <= 0 && course == null;
        Wish wish = course != null ? navigate(body, height) : steer(body, keys, manned, height, seconds);
        stillFor = wish.landing && Math.abs(body.velocity().y()) < STILL ? stillFor + seconds : 0.0;
        if (stillFor > LANDED_SECONDS) {
            landed = true;
            course = null;
        }
        if (landed) {
            hold = Double.NaN;
            lost = 0.0;
            leanPitch = 0.0;
            leanRoll = 0.0;
            heading = Double.NaN;
            thrusters.forEach(t -> t.step(body, 0.0, seconds));
            watts = thrusters.stream().mapToDouble(Thruster::watts).sum();
            return true;
        }
        return push(body, now, wish, supply, seconds);
    }

    private Wish steer(RigidBody body, PilotKeys keys, boolean manned, double height, double seconds) {
        double climb = !manned ? -Math.min(UNMANNED_SINK, sink(height)) : keys.vertical() > 0 ? CLIMB : keys.vertical() < 0 ? -sink(height) : holding(body, seconds);
        if (keys.vertical() != 0 || !manned) {
            hold = Double.NaN;
            lost = 0.0;
        }
        Vector3d nose = nose(body);
        double speed = keys.forward() > 0 ? AHEAD : ASTERN * keys.forward();
        return new Wish(climb, nose.x * speed, nose.z * speed, Math.min(TURN, TURN_FORCE / Math.max(1.0, body.velocity().length())) * keys.side() + straight(nose, keys.side() != 0), climb < 0.0 && (!manned || keys.vertical() < 0));
    }

    /** Giro que volta para o rumo em que o piloto soltou o volante (rad/s). */
    private double straight(Vector3d nose, boolean turning) {
        double now = Math.atan2(nose.x, -nose.z);
        if (turning || Double.isNaN(heading)) {
            heading = turning ? Double.NaN : now;
            return 0.0;
        }
        return Math.clamp(Math.IEEEremainder(heading - now, 2.0 * Math.PI), -TURN, TURN);
    }

    /** Volta para a altura em que o piloto soltou o comando. */
    private double holding(RigidBody body, double seconds) {
        double y = body.position().y();
        hold = Double.isNaN(hold) ? y + stopping(body.velocity().y()) : hold;
        boolean near = Math.abs(hold - y) < 1.0 && Math.abs(body.velocity().y()) < 1.0; // antes disso, acumularia a propria chegada
        lost = !near ? lost : Math.clamp(lost + SETTLE * (hold - y) * seconds, -MAX_LOST, MAX_LOST); // o vento em baixo do casco levanta ou afunda
        return Math.clamp(HOLD_GAIN * (hold - y) + lost, -CLIMB, CLIMB);
    }

    /** Quanto ela ainda sobe ou desce ate parar (m): primeiro com o freio todo, depois cada vez mais suave. */
    private static double stopping(double speed) {
        double soft = MAX_CLIMB_ACCELERATION / CLIMB_GAIN;
        double v = Math.abs(speed);
        return Math.signum(speed) * (v <= soft ? v / CLIMB_GAIN : soft / CLIMB_GAIN + (v * v - soft * soft) / (2.0 * MAX_CLIMB_ACCELERATION));
    }

    private static double sink(double height) {
        return Math.clamp(SINK_PER_METER * (height - 2.0), TOUCHDOWN, CLIMB);
    }

    /** Frente do veiculo, deitada. */
    private Vector3d nose(RigidBody body) {
        Vector3d nose = body.orientation().transform(axes.forward(), new Vector3d());
        nose.y = 0.0;
        return nose.lengthSquared() < 1.0e-6 ? nose : nose.normalize();
    }

    /** Sobe acima do terreno, aponta para o destino, vai, freia e pousa. */
    private Wish navigate(RigidBody body, double height) {
        Vector3d way = new Vector3d(course).sub(body.position());
        way.y = 0.0;
        double left = way.length();
        double y = body.position().y();
        arrived = left < (arrived ? CLOSE : ARRIVED);
        heading = Double.NaN;
        if (arrived) {
            return new Wish(-sink(height), SPEED_GAIN * way.x, SPEED_GAIN * way.z, 0.0, true);
        }
        way.div(left);
        double ground = Double.isNaN(floor) ? y - height : Math.max(floor, y - height);
        double climb = Math.clamp(HOLD_GAIN * (ground + CLEARANCE - y), left > CLOSE ? -CLIMB : -TOUCHDOWN, CLIMB);
        double clear = Math.clamp((y - ground - LOW) / LOW, 0.0, 1.0); // baixo demais, sobe antes de correr
        Vector3d nose = nose(body);
        double error = Math.atan2(nose.x * way.z - nose.z * way.x, nose.dot(way)); // positivo: o destino esta a direita
        double speed = clear * Math.min(Math.min(CRUISE, NEAR_GAIN * left), Math.sqrt(2.0 * SLOWING * left));
        if (left > CLOSE && Math.abs(error) > AIMED) {
            speed = 0.0;
        }
        return new Wish(climb, way.x * speed, way.z * speed, left > CLOSE ? Math.clamp(1.5 * error, -TURN, TURN) : 0.0, false);
    }

    private boolean push(RigidBody body, AttitudeReading now, Wish wish, double supply, double seconds) {
        MassProperties mass = body.mass();
        double m = mass.massKg();
        double[] forces = thrusters.stream().mapToDouble(t -> t.force(body)).toArray();
        Vector3d right = axes.right();
        // acelerar para onde se quer ir, na direcao do nariz e de lado
        Vector3d change = new Vector3d(wish.x, 0.0, wish.z).sub(body.velocity().x(), 0.0, body.velocity().z()).mul(SPEED_GAIN);
        Vector3d nose = nose(body);
        Vector3d side = new Vector3d(-nose.z, 0.0, nose.x);
        double ahead = Math.clamp(change.dot(nose), -BRAKING, MAX_ACCELERATION);
        double aside = Math.clamp(change.dot(side), -BRAKING, BRAKING);
        double pushAhead = Math.clamp(ahead, -reach(axes.forward(), -1.0, forces) / m, reach(axes.forward(), 1.0, forces) / m);
        double pushAside = Math.clamp(aside, -reach(right, -1.0, forces) / m, reach(right, 1.0, forces) / m);
        boolean strong = reach(axes.forward(), 1.0, forces) > WEAK_PUSH * m;
        double pitch = strong && ahead > 0.0 ? 0.0 : -Math.clamp(Math.atan((ahead - pushAhead) / G), -MAX_LEAN, MAX_LEAN);
        double roll = Math.clamp(Math.atan((aside - pushAside) / G), -MAX_LEAN, MAX_LEAN);
        double climb = Math.clamp(CLIMB_GAIN * (wish.climb - body.velocity().y()), -MAX_CLIMB_ACCELERATION, MAX_CLIMB_ACCELERATION);
        double rise = m * (pushAhead * body.orientation().transform(axes.forward(), new Vector3d()).y + pushAside * body.orientation().transform(right, new Vector3d()).y);
        double lift = (m * (G + climb) - rise) / Math.max(0.5, now.upright());
        leanPitch = Math.clamp(leanPitch + (pitch - now.pitch()) * seconds, -MAX_TRIM, MAX_TRIM);
        leanRoll = Math.clamp(leanRoll + (roll - now.roll()) * seconds, -MAX_TRIM, MAX_TRIM);
        Vector3d force = new Vector3d(axes.up()).mul(lift).fma(m * pushAhead, axes.forward()).fma(m * pushAside, right);

        Vector3d down = axes.down();
        Vector3d spin = new Vector3d(right).mul(spin(right, pitch - now.pitch() + leanPitch, now.rates().x, forces, mass))
                .fma(spin(axes.forward(), roll - now.roll() + leanRoll, now.rates().y, forces, mass), axes.forward())
                .fma(Math.clamp(RATE_GAIN * (wish.turn - now.rates().z), -limit(down, forces, mass), limit(down, forces, mass)), down);
        Vector3d torque = mass.inertia().transform(spin, new Vector3d());
        double[] use = mix.solve(thrusters, forces, mass.center(), force, torque, gyro, m * G, arm(mass));

        double wanted = 0.0;
        for (int i = 0; i < forces.length; i++) {
            wanted += use[i] * thrusters.get(i).maxWatts();
        }
        double share = wanted > supply ? supply / wanted : 1.0;
        for (int i = 0; i < forces.length; i++) {
            thrusters.get(i).step(body, use[i] * share, seconds);
        }
        Vector3d turning = mix.gyro(forces.length, gyro).mul(supply > 0.0 ? 1.0 : 0.0);
        body.applyTorque(body.orientation().transform(turning, new Vector3d()));
        watts = thrusters.stream().mapToDouble(Thruster::watts).sum();
        return share == 1.0;
    }

    /** Aceleracao angular para chegar ao angulo sem passar dele (rad/s2). */
    private double spin(Vector3dc axis, double error, double rate, double[] forces, MassProperties mass) {
        double most = limit(axis, forces, mass);
        double wanted = Math.signum(error) * Math.min(ANGLE_GAIN * Math.abs(error), Math.sqrt(2.0 * RESERVE * most * Math.abs(error)));
        return Math.clamp(RATE_GAIN * (wanted - rate), -most, most);
    }

    private double limit(Vector3dc axis, double[] forces, MassProperties mass) {
        double torque = gyro;
        for (int i = 0; i < forces.length && Math.abs(axis.dot(axes.up())) < 0.5; i++) { // de lado, eles so empurrariam a nave
            Vector3d arm = new Vector3d(thrusters.get(i).position()).sub(mass.center());
            torque += THRUST_SHARE * forces[i] * Math.abs(arm.cross(thrusters.get(i).axis()).dot(axis));
        }
        return Math.min(MAX_SPIN, torque / mass.inertia().transform(axis, new Vector3d()).dot(axis));
    }

    /** Forca de todos os que empurram para este lado (N). */
    private double reach(Vector3dc axis, double way, double[] forces) {
        double sum = 0.0;
        for (int i = 0; i < forces.length; i++) {
            sum += Math.max(0.0, forces[i] * way * thrusters.get(i).axis().dot(axis));
        }
        return sum;
    }

    /** Distancia tipica da massa ao centro (m). */
    private double arm(MassProperties mass) {
        double all = 0.0;
        for (Vector3dc a : List.of(axes.right(), axes.forward(), axes.up())) {
            all += mass.inertia().transform(a, new Vector3d()).dot(a);
        }
        return Math.max(1.0, Math.sqrt(all / (2.0 * mass.massKg())));
    }

    /** Os de cima seguram o peso com folga. */
    boolean lifts(MassProperties mass) {
        return reach(axes.up(), 1.0, thrusters.stream().mapToDouble(Thruster::maxForce).toArray()) >= LIFT_MARGIN * mass.massKg() * G;
    }

    /** Parada no ar, os de cima a seguram nivelada sem ajuda de giroscopio. */
    boolean balanced(MassProperties mass) {
        double[] forces = thrusters.stream().mapToDouble(Thruster::maxForce).toArray();
        ThrusterMix still = new ThrusterMix(thrusters, 0);
        still.solve(thrusters, forces, mass.center(), new Vector3d(axes.up()).mul(mass.massKg() * G), new Vector3d(), 0.0, mass.massKg() * G, arm(mass));
        return still.leftTorque() * mass.massKg() * G * arm(mass) < RESERVE * gyro + 0.02 * mass.massKg() * G * arm(mass);
    }
}
