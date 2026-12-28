package com.mechanica.physics.body;

import com.mechanica.api.structure.IPhysicalBody;
import com.mechanica.physics.Constants;
import com.mechanica.physics.math.AngularMath;
import com.mechanica.physics.math.MathUtil;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Corpo rigido em movimento livre, sem colisao (Modulo 29). Convencoes do Modulo 11.
 *
 * <p>A rotacao guarda o MOMENTO ANGULAR no mundo, e nao a velocidade: sem torque ele nao muda, entao e conservado a
 * menos de arredondamento, e o efeito giroscopico aparece sozinho. A orientacao avanca pelo ponto medio (2a ordem), em
 * subpassos quando o corpo gira rapido.
 *
 * <p>Forcas e torques se acumulam e valem para o proximo {@link #step}. Nao e thread-safe: usar so na thread de simulacao
 * do servidor.
 */
public final class RigidBody implements IPhysicalBody {
    /** Limites de seguranca do jogo, nao fisicos. */
    public static final double MAX_SPEED = 200.0;
    public static final double MAX_ANGULAR_SPEED = 50.0;
    /** Maior giro por subpasso (rad). */
    private static final double MAX_ANGLE_PER_SUBSTEP = 0.05;
    private static final int MAX_SUBSTEPS = 256;
    private static final Vector3dc NO_TORQUE = new Vector3d();

    private MassProperties mass;
    private final Vector3d position;
    private final Quaterniond orientation;
    private final Vector3d velocity;
    private final Vector3d angularMomentum = new Vector3d();
    private final Vector3d angularVelocity = new Vector3d();
    private final Vector3d force = new Vector3d();
    private final Vector3d torque = new Vector3d();
    private boolean limited;
    private boolean driven;
    /** Corpo de que este e so uma parte, ou nulo; e o lugar, o giro e o movimento desta parte na grade dele. */
    private RigidBody carrier;
    private final Vector3d heldAt = new Vector3d();
    private final Quaterniond heldTurn = new Quaterniond();
    private final Vector3d heldVelocity = new Vector3d();
    private final Vector3d heldSpin = new Vector3d();

    // auxiliares, para nao alocar a cada passo
    private final Vector3d arm = new Vector3d();
    private final Vector3d temp = new Vector3d();
    private final Vector3d middleOmega = new Vector3d();
    private final Quaterniond middle = new Quaterniond();

    public RigidBody(MassProperties mass, BodyState state) {
        if (mass == null || state == null) {
            throw new IllegalArgumentException("mass e state obrigatorios");
        }
        this.mass = mass;
        this.position = new Vector3d(state.position());
        this.orientation = new Quaterniond(state.orientation());
        this.velocity = new Vector3d(state.velocity());
        setAngularVelocity(state.angularVelocity());
    }

    // ---------- leitura ----------

    @Override
    public double massKg() {
        return mass.massKg();
    }

    public MassProperties mass() {
        return mass;
    }

    /** Centro de massa no mundo. */
    public Vector3dc position() {
        return position;
    }

    public Quaterniondc orientation() {
        return orientation;
    }

    public Vector3dc velocity() {
        carried();
        return velocity;
    }

    /** Velocidade angular no mundo (rad/s). */
    public Vector3dc angularVelocity() {
        carried();
        return angularVelocity;
    }

    public Vector3dc angularMomentum() {
        return angularMomentum;
    }

    public BodyState state() {
        return new BodyState(position, orientation, velocity, angularVelocity);
    }

    /** Verdadeiro se o corpo so segue as velocidades que lhe dao: empurra os outros e nada o empurra. */
    public boolean driven() {
        return driven;
    }

    /** Preso a algo que manda no movimento dele, como um mancal. */
    public void setDriven(boolean held) {
        driven = held;
    }

    /** Passa a ser uma parte de outro corpo: vai com ele, e o que a empurra o empurra. A massa daqui ja conta na dele. */
    public void ride(RigidBody whole) {
        carrier = whole;
    }

    /** Onde esta parte fica. @param at centro de massa dela, na grade do outro corpo @param velocity e {@code spin}: em relacao a ele */
    public void hold(Vector3dc at, Quaterniondc turn, Vector3dc velocity, Vector3dc spin) {
        heldAt.set(at);
        heldTurn.set(turn);
        heldVelocity.set(velocity);
        heldSpin.set(spin);
        placeCarried();
    }

    private void placeCarried() {
        carrier.toWorld(heldAt, position);
        orientation.set(carrier.orientation).mul(heldTurn).normalize();
    }

    /** As velocidades de uma parte sao as do corpo inteiro, mais as dela. */
    private void carried() {
        if (carrier == null) {
            return;
        }
        AngularMath.pointVelocity(carrier.velocity, carrier.angularVelocity, middleOmega.set(position).sub(carrier.position), velocity);
        velocity.add(carrier.orientation.transform(heldVelocity, middleOmega));
        angularVelocity.set(carrier.angularVelocity).add(carrier.orientation.transform(heldSpin, middleOmega));
    }

    /** Verdadeiro se o ultimo passo precisou cortar a velocidade nos limites de seguranca. */
    public boolean limited() {
        return limited;
    }

    /** Ponto da grade local para o mundo. */
    public Vector3d toWorld(Vector3dc local, Vector3d dest) {
        dest.set(local).sub(mass.center());
        return orientation.transform(dest).add(position);
    }

    /** Ponto do mundo para a grade local. */
    public Vector3d toLocal(Vector3dc world, Vector3d dest) {
        dest.set(world).sub(position);
        return orientation.transformInverse(dest, dest).add(mass.center());
    }

    /** Velocidade do material do corpo num ponto do mundo. {@code dest} nao pode ser a propria velocidade do corpo. */
    public Vector3d velocityAt(Vector3dc worldPoint, Vector3d dest) {
        carried();
        Vector3d r = new Vector3d(worldPoint).sub(position);
        return AngularMath.pointVelocity(velocity, angularVelocity, r, dest);
    }

    /** Energia cinetica total (J). */
    public double kineticEnergy() {
        return 0.5 * mass.massKg() * velocity.lengthSquared() + 0.5 * angularVelocity.dot(angularMomentum);
    }

    // ---------- forcas ----------

    /** Forca (N, no mundo) aplicada num ponto do mundo. */
    public void applyForce(Vector3dc newtons, Vector3dc worldPoint) {
        MathUtil.requireFinite(newtons, "newtons");
        MathUtil.requireFinite(worldPoint, "worldPoint");
        force.add(newtons);
        torque.add(arm.set(worldPoint).sub(position).cross(newtons));
    }

    /** Forca no centro de massa: nao gira o corpo. */
    public void applyCentralForce(Vector3dc newtons) {
        force.add(MathUtil.requireFinite(newtons, "newtons"));
    }

    /** Torque (N·m, no mundo). */
    public void applyTorque(Vector3dc newtonMeters) {
        torque.add(MathUtil.requireFinite(newtonMeters, "newtonMeters"));
    }

    /** Peso, multiplicado por {@code factor} (1 = gravidade normal). */
    public void applyGravity(double factor) {
        applyCentralForce(temp.set(0.0, -Constants.STANDARD_GRAVITY * factor * mass.massKg(), 0.0));
    }

    /** Impulso (N·s, no mundo) num ponto do mundo: muda a velocidade na hora. */
    public void applyImpulse(Vector3dc newtonSeconds, Vector3dc worldPoint) {
        MathUtil.requireFinite(newtonSeconds, "newtonSeconds");
        MathUtil.requireFinite(worldPoint, "worldPoint");
        if (driven) {
            return;
        }
        velocity.fma(1.0 / mass.massKg(), newtonSeconds);
        angularMomentum.add(arm.set(worldPoint).sub(position).cross(newtonSeconds));
        angularVelocityOf(orientation, angularMomentum, angularVelocity);
    }

    /** Impulso que so gira (N m s, no mundo). */
    public void applySpin(Vector3dc newtonMeterSeconds) {
        angularMomentum.add(MathUtil.requireFinite(newtonMeterSeconds, "newtonMeterSeconds"));
        angularVelocityOf(orientation, angularMomentum, angularVelocity);
    }

    /** Como {@link #applyImpulse}, com o braco ja relativo ao centro de massa e sem validacao (uso do solucionador). */
    public void applyImpulseAt(Vector3dc newtonSeconds, Vector3dc fromCenter) {
        if (carrier != null) {
            carrier.applyImpulseAt(newtonSeconds, new Vector3d(fromCenter).add(position).sub(carrier.position));
            return;
        }
        if (driven) {
            return;
        }
        velocity.fma(1.0 / mass.massKg(), newtonSeconds);
        angularMomentum.add(fromCenter.cross(newtonSeconds, temp));
        angularVelocityOf(orientation, angularMomentum, angularVelocity);
    }

    public void setVelocity(Vector3dc metersPerSecond) {
        velocity.set(MathUtil.requireFinite(metersPerSecond, "metersPerSecond"));
    }

    public void setAngularVelocity(Vector3dc radPerSecond) {
        MathUtil.requireFinite(radPerSecond, "radPerSecond");
        angularVelocity.set(radPerSecond);
        orientation.transformInverse(radPerSecond, temp);
        mass.inertia().transform(temp, temp);
        orientation.transform(temp, angularMomentum);
    }

    /**
     * Troca a distribuicao de massa (carga, combustivel gasto, bloco quebrado). Os blocos continuam exatamente onde
     * estavam e com a mesma velocidade: a materia que entra ou sai ja se movia junto com o corpo.
     */
    public void setMass(MassProperties newMass) {
        if (newMass == null) {
            throw new IllegalArgumentException("newMass obrigatorio");
        }
        Vector3d center = toWorld(newMass.center(), new Vector3d());
        Vector3d moving = velocityAt(center, new Vector3d());
        velocity.set(moving);
        position.set(center);
        mass = newMass;
        setAngularVelocity(new Vector3d(angularVelocity));
    }

    /** omega = R I^-1 R^T L. */
    private void angularVelocityOf(Quaterniondc q, Vector3dc momentum, Vector3d dest) {
        q.transformInverse(momentum, dest);
        mass.inverseInertia().transform(dest, dest);
        q.transform(dest);
    }

    // ---------- integracao ----------

    /** Avanca {@code dt} segundos com as forcas acumuladas, tratadas como constantes no passo, e as zera. */
    public void step(double dt) {
        if (!(dt > 0.0) || !Double.isFinite(dt)) {
            throw new IllegalArgumentException("dt deve ser > 0: " + dt);
        }
        limited = false;
        // exato para forca constante: usa a media das velocidades
        position.fma(0.5 * dt, velocity);
        velocity.fma(dt / mass.massKg(), force);
        limited |= clamp(velocity, MAX_SPEED);
        position.fma(0.5 * dt, velocity);
        rotate(dt, torque);
        clearForces();
    }

    // Partes de um passo, para o solucionador de contatos intercalar impulsos (Modulo 29).

    /** Aplica as forcas acumuladas as velocidades, sem mover o corpo nem zera-las. */
    public void integrateVelocities(double dt) {
        limited = false;
        if (driven || carrier != null) {
            return;
        }
        velocity.fma(dt / mass.massKg(), force);
        limited |= clamp(velocity, MAX_SPEED);
        angularMomentum.fma(dt, torque);
        angularVelocityOf(orientation, angularMomentum, angularVelocity);
    }

    /** Move o corpo com as velocidades atuais. */
    public void integratePose(double dt) {
        if (carrier != null) { // o corpo inteiro ja andou
            placeCarried();
            return;
        }
        position.fma(dt, velocity);
        if (driven) { // velocidade constante, mesmo fora dos eixos principais
            AngularMath.integrateOrientationWorld(orientation, angularVelocity, dt);
            return;
        }
        rotate(dt, NO_TORQUE);
    }

    public void clearForces() {
        force.zero();
        torque.zero();
    }

    /** Forca acumulada para o proximo passo (N). */
    public Vector3dc force() {
        return force;
    }

    /** Torque acumulado para o proximo passo (N·m). */
    public Vector3dc torque() {
        return torque;
    }

    /**
     * Quanto a velocidade do ponto de contato muda, na direcao unitaria {@code direction}, por unidade de impulso nela
     * (1/kg). {@code arm} vai do centro de massa ao ponto.
     */
    public double inverseEffectiveMass(Vector3dc direction, Vector3dc arm) {
        if (driven) {
            return 0.0;
        }
        if (carrier != null) {
            return carrier.inverseEffectiveMass(direction, new Vector3d(arm).add(position).sub(carrier.position));
        }
        Vector3d lever = arm.cross(direction, new Vector3d());
        Vector3d spin = new Vector3d();
        angularVelocityOf(orientation, lever, spin);
        return 1.0 / mass.massKg() + lever.dot(spin);
    }

    /** Poe o corpo numa pose, com as velocidades dela. */
    public void moveTo(BodyState state) {
        position.set(state.position());
        orientation.set(state.orientation());
        velocity.set(state.velocity());
        setAngularVelocity(state.angularVelocity());
    }

    private void rotate(double dt, Vector3dc torque) {
        double left = dt;
        for (int i = 0; i < MAX_SUBSTEPS && left > 0.0; i++) {
            double h = i == MAX_SUBSTEPS - 1 ? left : Math.min(left, MAX_ANGLE_PER_SUBSTEP / Math.max(angularVelocity.length(), 1.0e-9));
            // meio passo para estimar a velocidade no ponto medio
            middle.set(orientation);
            AngularMath.integrateOrientationWorld(middle, angularVelocity, 0.5 * h);
            angularMomentum.fma(0.5 * h, torque);
            angularVelocityOf(middle, angularMomentum, middleOmega);
            AngularMath.integrateOrientationWorld(orientation, middleOmega, h);
            angularMomentum.fma(0.5 * h, torque);
            angularVelocityOf(orientation, angularMomentum, angularVelocity);
            double speed = angularVelocity.length();
            if (speed > MAX_ANGULAR_SPEED) {
                angularMomentum.mul(MAX_ANGULAR_SPEED / speed);
                angularVelocity.mul(MAX_ANGULAR_SPEED / speed);
                limited = true;
            }
            left -= h;
        }
    }

    private static boolean clamp(Vector3d v, double max) {
        double length = v.length();
        if (length <= max) {
            return false;
        }
        v.mul(max / length);
        return true;
    }
}
