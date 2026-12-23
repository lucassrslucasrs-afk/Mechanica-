package com.mechanica.structures.sync;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.math.AngularMath;
import java.util.Map;
import java.util.TreeMap;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Reconstroi no cliente um movimento continuo a partir das poses que chegam do servidor. Mostra o passado recente
 * ({@link #DELAY_TICKS}), para quase sempre ter uma pose antes e outra depois; se a rede atrasa, extrapola pouco e para.
 */
public final class PoseInterpolator {
    /** Atraso em relacao a pose mais nova (ticks). */
    public static final double DELAY_TICKS = 2.0;
    /** Limite de extrapolacao (ticks). */
    static final double MAX_EXTRAPOLATION = 3.0;
    private static final double SECONDS_PER_TICK = 0.05;
    /** Diferenca de relogio corrigida de uma vez (ticks). */
    private static final double RESYNC = 20.0;
    private static final double MAX_DRIFT_CORRECTION = 0.1;
    /** Deslocamento entre duas poses tratado como teleporte (m). */
    private static final double TELEPORT = 32.0;
    private static final int MAX_POSES = 64;

    private final TreeMap<Long, BodyState> poses = new TreeMap<>();
    private double clock = Double.NaN;

    /** Recebe uma pose; fora de ordem ou repetida nao atrapalha. */
    public void add(long serverTick, BodyState pose) {
        if (!poses.isEmpty() && serverTick < poses.firstKey()) {
            return; // velha demais
        }
        poses.put(serverTick, pose);
        while (poses.size() > MAX_POSES) {
            poses.pollFirstEntry();
        }
    }

    public boolean ready() {
        return !poses.isEmpty();
    }

    /** Avanca um tick do cliente e retorna a pose a mostrar; exige {@link #ready}. */
    public BodyState tick() {
        double target = poses.lastKey() - DELAY_TICKS;
        if (Double.isNaN(clock) || Math.abs(target - clock - 1.0) > RESYNC) {
            clock = target;
        } else {
            // anda no proprio ritmo e se aproxima aos poucos: o jitter da rede nao vira tranco
            clock += 1.0 + Math.clamp(0.1 * (target - clock - 1.0), -MAX_DRIFT_CORRECTION, MAX_DRIFT_CORRECTION);
        }
        BodyState shown = at(clock);
        Map.Entry<Long, BodyState> used = poses.floorEntry((long) Math.floor(clock));
        if (used != null) {
            poses.headMap(used.getKey(), false).clear();
        }
        return shown;
    }

    BodyState at(double tick) {
        Map.Entry<Long, BodyState> before = poses.floorEntry((long) Math.floor(tick));
        if (before == null) {
            return poses.firstEntry().getValue();
        }
        Map.Entry<Long, BodyState> after = poses.higherEntry(before.getKey());
        if (after == null) {
            return extrapolate(before.getValue(), Math.min(MAX_EXTRAPOLATION, tick - before.getKey()) * SECONDS_PER_TICK);
        }
        BodyState a = before.getValue();
        BodyState b = after.getValue();
        if (a.position().distance(b.position()) > TELEPORT) {
            return a;
        }
        return mix(a, b, (tick - before.getKey()) / (after.getKey() - before.getKey()));
    }

    /** Entre duas poses: posicao em linha reta e rotacao pelo caminho mais curto. */
    public static BodyState mix(BodyState a, BodyState b, double t) {
        return new BodyState(lerp(a.position(), b.position(), t), new Quaterniond(a.orientation()).slerp(b.orientation(), t).normalize(),
                lerp(a.velocity(), b.velocity(), t), lerp(a.angularVelocity(), b.angularVelocity(), t));
    }

    private static Vector3d lerp(Vector3d a, Vector3d b, double t) {
        return new Vector3d(a).mul(1.0 - t).fma(t, b);
    }

    private static BodyState extrapolate(BodyState s, double seconds) {
        Quaterniond q = AngularMath.integrateOrientationWorld(new Quaterniond(s.orientation()),
                s.angularVelocity(), seconds);
        return new BodyState(new Vector3d(s.position()).fma(seconds, s.velocity()), q, s.velocity(), s.angularVelocity());
    }
}
