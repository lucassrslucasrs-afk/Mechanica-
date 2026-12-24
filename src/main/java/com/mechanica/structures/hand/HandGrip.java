package com.mechanica.structures.hand;

import com.mechanica.physics.Constants;
import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * A mao de uma pessoa segurando um ponto de um corpo. Ela tenta manter o ponto na mesma distancia do olho, com a forca que uma pessoa
 * tem: o que e leve sobe, o que e pesado so arrasta ou rola, e o que e pesado demais nem se mexe.
 */
public final class HandGrip {
    /** Forca maxima (N): uma pessoa muito forte. */
    public static final double STRENGTH = 2000.0;
    /** O que uma pessoa consegue erguer (kg). */
    public static final double LIFT_KG = STRENGTH / Constants.STANDARD_GRAVITY;
    /** Empurrao de uma vez (N·s) e a velocidade (m/s) que ele da, no maximo, ao ponto empurrado. */
    private static final double SHOVE = 250.0;
    private static final double SHOVE_SPEED = 5.0;
    /** Rapidez da mao (1/s). */
    private static final double QUICKNESS = 8.0;
    /** A mao nao anda mais que isto por segundo (m/s), para nao arremessar. */
    private static final double HAND_SPEED = 6.0;
    /** Quanto a mao freia o giro do corpo (1/s) e o torque maximo do pulso (N·m). */
    private static final double WRIST_RATE = 6.0;
    private static final double WRIST_TORQUE = 600.0;
    /** Mais longe que isto (m) do lugar da mao, escapa. */
    private static final double SLIP = 2.5;
    /** Quanto a mao alcanca alem do ponto quando a pessoa anda para cima dele (m). */
    private static final double ELBOW = 0.8;

    private final Vector3dc point;
    private double reach;

    /**
     * @param world ponto agarrado
     * @param reach distancia do olho ate ele (m)
     */
    public HandGrip(RigidBody body, Vector3dc world, double reach) {
        if (!(reach >= 0.0) || !Double.isFinite(reach)) {
            throw new IllegalArgumentException("Alcance invalido: " + reach);
        }
        this.point = body.toLocal(world, new Vector3d());
        this.reach = reach;
    }

    /**
     * Aplica a forca da mao para o proximo passo.
     *
     * @param look para onde a pessoa olha; direcao unitaria
     * @param hands quantas pessoas seguram este corpo, contando esta: o trabalho e dividido
     * @return falso se escapou
     */
    public boolean pull(RigidBody body, Vector3dc eye, Vector3dc look, int hands) {
        Vector3d at = body.toWorld(point, new Vector3d());
        reach = Math.min(reach, eye.distance(at) + ELBOW); // quem chega perto dobra o braco, em vez de largar
        Vector3d away = new Vector3d(look).mul(reach).add(eye).sub(at);
        if (!(away.length() <= SLIP)) {
            return false;
        }
        Vector3d wanted = away.mul(QUICKNESS);
        if (wanted.length() > HAND_SPEED) {
            wanted.normalize(HAND_SPEED);
        }
        Vector3d push = wanted.sub(body.velocityAt(at, new Vector3d())).mul(QUICKNESS); // aceleracao que o ponto precisa
        Vector3d arm = new Vector3d(at).sub(body.position());
        double size = push.length();
        if (size > 0.0) {
            push.div(size);
            push.mul(size / body.inverseEffectiveMass(push, arm) / hands);
        }
        if (body.massKg() <= hands * LIFT_KG) { // o que nao da para erguer fica por conta do chao, e a forca toda vai para arrastar
            push.y += body.massKg() * Constants.STANDARD_GRAVITY / hands;
        }
        if (push.length() > STRENGTH) {
            push.normalize(STRENGTH);
        }
        body.applyForce(push, at);
        Vector3d twist = new Vector3d(body.angularMomentum()).mul(-WRIST_RATE / hands);
        if (twist.length() > WRIST_TORQUE) {
            twist.normalize(WRIST_TORQUE);
        }
        body.applyTorque(twist);
        return true;
    }

    /** Um empurrao seco no ponto tocado. */
    public static void shove(RigidBody body, Vector3dc world, Vector3dc look) {
        double lightness = body.inverseEffectiveMass(look, new Vector3d(world).sub(body.position()));
        body.applyImpulse(new Vector3d(look).mul(Math.min(SHOVE, SHOVE_SPEED / lightness)), world);
    }
}
