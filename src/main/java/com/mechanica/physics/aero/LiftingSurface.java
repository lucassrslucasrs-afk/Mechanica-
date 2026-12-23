package com.mechanica.physics.aero;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.math.MathUtil;
import com.mechanica.physics.propulsion.AirState;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Superficie que gera sustentacao, presa a um corpo. A forca usa a velocidade do ar NAQUELE ponto, entao girar o corpo
 * muda o angulo de ataque da cauda: o amortecimento e a estabilidade aparecem sozinhos.
 *
 * @param position centro aerodinamico (1/4 da corda) na grade local
 * @param forward sentido do bordo de ataque, unitario, na grade local
 * @param up normal da superficie, unitaria e perpendicular a {@code forward}
 * @param areaM2 area de referencia
 */
public record LiftingSurface(Vector3dc position, Vector3dc forward, Vector3dc up, double areaM2, Airfoil airfoil) {
    public LiftingSurface {
        position = new Vector3d(MathUtil.requireFinite(position, "position"));
        forward = unit(forward, "forward");
        up = unit(up, "up");
        if (Math.abs(forward.dot(up)) > 1.0e-6) {
            throw new IllegalArgumentException("forward e up devem ser perpendiculares");
        }
        if (!(areaM2 > 0.0) || !Double.isFinite(areaM2) || airfoil == null) {
            throw new IllegalArgumentException("Superficie invalida");
        }
    }

    private static Vector3d unit(Vector3dc v, String name) {
        double length = MathUtil.requireFinite(v, name).length();
        if (!(length > 0.0)) {
            throw new IllegalArgumentException(name + " nulo");
        }
        return new Vector3d(v).mul(1.0 / length);
    }

    /**
     * @param force forca no mundo (N)
     * @param point ponto de aplicacao no mundo
     * @param alphaRad angulo de ataque
     */
    public record Load(Vector3d force, Vector3d point, double alphaRad, double liftNewtons, double dragNewtons, boolean stalled) {}

    /** Mesma superficie com outro perfil. */
    public LiftingSurface withAirfoil(Airfoil other) {
        return new LiftingSurface(position, forward, up, areaM2, other);
    }

    /** Forca no estado atual do corpo, sem aplicar. */
    public Load load(RigidBody body, AirState air) {
        Vector3d point = body.toWorld(position, new Vector3d());
        Vector3d v = body.velocityAt(point, new Vector3d()).sub(air.wind());
        Vector3d f = body.orientation().transform(forward, new Vector3d());
        Vector3d n = body.orientation().transform(up, new Vector3d());
        double along = v.dot(f);
        double across = v.dot(n);
        double speed = Math.hypot(along, across); // o ar que corre ao longo da envergadura nao sustenta
        if (speed == 0.0) {
            return new Load(new Vector3d(), point, 0, 0, 0, false);
        }
        double alpha = Math.atan2(-across, along);
        Airfoil.Coefficients c = airfoil.at(alpha);
        double q = 0.5 * air.density() * speed * speed * areaM2;
        double lift = q * c.lift();
        double drag = q * c.drag();
        // sustentacao perpendicular ao vento relativo, arrasto contra ele
        Vector3d force = new Vector3d(n).mul((lift * along - drag * across) / speed)
                .fma((-lift * across - drag * along) / speed, f);
        return new Load(force, point, alpha, lift, drag, c.stalled());
    }

    /** Aplica a forca para o proximo passo do corpo. */
    public Load apply(RigidBody body, AirState air) {
        Load l = load(body, air);
        body.applyForce(l.force(), l.point());
        return l;
    }
}
