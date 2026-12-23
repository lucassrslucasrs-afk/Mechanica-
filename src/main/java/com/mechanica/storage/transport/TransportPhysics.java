package com.mechanica.storage.transport;

import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;

/** Quanto anda e quanto pesa no eixo. */
public final class TransportPhysics {
    /** Itens num pacote, no maximo. */
    public static final int PARCEL_ITEMS = 4;
    private static final double KILOGRAMS_PER_ITEM = 2.0;
    private static final double GRAVITY = 9.81;
    private static final double ROLLER_RADIUS = 0.1;
    private static final double BELT_FRICTION = 0.3;
    private static final double MAX_SPEED = 4.0;
    private static final double CHUTE_SPEED = 2.0;
    /** Torque do carregador enquanto trabalha (N·m). */
    private static final double LOADER_TORQUE = 20.0;
    private static final NodeSpec ROLLERS = NodeSpec.passive().withInertia(1.0).withFriction(new Friction(0.5, 0.01));

    private TransportPhysics() {}

    /** Velocidade (m/s). */
    public static double speed(TransportKind kind, double omega) {
        return kind.powered() ? shaftSpeed(omega) : CHUTE_SPEED;
    }

    /** Velocidade na borda dos roletes (m/s). */
    public static double shaftSpeed(double omega) {
        return Math.min(MAX_SPEED, Math.abs(omega) * ROLLER_RADIUS);
    }

    /** Peso no eixo; nulo sem carga. Elevar custa exatamente massa x gravidade x altura. */
    public static LoadProfile load(TransportKind kind, int items) {
        if (items == 0 || !kind.powered()) {
            return null;
        }
        double newtons = items * KILOGRAMS_PER_ITEM * GRAVITY * (kind == TransportKind.ELEVATOR ? 1.0 : BELT_FRICTION);
        return new LoadProfile(newtons * ROLLER_RADIUS, 0.0, 0.0);
    }

    public static LoadProfile loaderLoad(boolean working) {
        return working ? new LoadProfile(LOADER_TORQUE, 0.0, 0.0) : null;
    }

    public static NodeSpec node(LoadProfile load) {
        return ROLLERS.withLoad(load);
    }
}
