package com.mechanica.structures.sync;

import com.mechanica.physics.body.BodyState;

/** Decide no servidor quando vale mandar a pose: a cada tick em movimento, raramente em repouso. */
public final class PoseSender {
    static final double MIN_DISTANCE = 1.0e-3;
    static final double MIN_ANGLE = 1.0e-3;
    /** Reenvio em repouso, para corrigir um pacote que nao tenha sido aplicado (ticks). */
    static final int KEYFRAME_TICKS = 60;

    private BodyState last;
    private long lastTick;

    /** Verdadeiro se a pose deve ser enviada agora (e considera que foi). */
    public boolean shouldSend(long tick, BodyState pose) {
        boolean send = last == null || tick - lastTick >= KEYFRAME_TICKS || last.position().distance(pose.position()) > MIN_DISTANCE
                || 2.0 * Math.acos(Math.min(1.0, Math.abs(last.orientation().dot(pose.orientation())))) > MIN_ANGLE
                // parou: manda a velocidade zero, senao o cliente continuaria extrapolando
                || (pose.velocity().length() == 0.0 && last.velocity().length() > 0.0);
        if (send) {
            last = pose;
            lastTick = tick;
        }
        return send;
    }
}
