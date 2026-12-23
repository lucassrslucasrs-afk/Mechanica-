package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CellBox;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.WheelTraction;
import com.mechanica.structures.selection.GridPos;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Roda com suspensao: procura o chao abaixo dela e o empurra, entao sobe degraus e nao raspa o veiculo no chao.
 *
 * @param mount topo da suspensao, na grade local
 * @param travelMeters curso da suspensao, alem do raio
 * @param steer quanto acompanha o volante: 1 inteiro, 0 nada, -1 para o lado contrario, como uma roda de tras
 */
public record Wheel(Vector3dc mount, WheelTraction traction, double travelMeters, double steer) {
    /** Quanto a mola cede sob o peso normal (m). */
    private static final double STATIC_SINK = 0.15;
    private static final double DAMPING_RATIO = 0.7;
    /** Forca maxima da mola em relacao ao peso normal: limita o salto quando o chao aparece de repente. */
    private static final double MAX_LOAD = 3.0;
    /** Abaixo disso o freio cede aos poucos, para parar sem tremer (m/s). */
    private static final double GRIP_SPEED = 0.3;
    /** O mesmo de lado: menor, para uma forca pequena e constante nao arrastar o carro aos poucos. */
    private static final double SIDE_GRIP_SPEED = 0.1;
    private static final double RAY_STEP = 0.1;
    /** Com o alto mais deitado que isto, a roda esta contra uma parede, e nao no chao. */
    private static final double UPRIGHT = 0.5;
    /** Pneu agarra mais que bloco contra bloco. */
    private static final double TIRE_GRIP = 1.4;

    public Wheel {
        mount = new Vector3d(mount);
        if (traction == null || !(travelMeters > 0.0) || !Double.isFinite(travelMeters)) {
            throw new IllegalArgumentException("Roda invalida");
        }
    }

    private record Ground(double distance, double friction) {}

    /**
     * @param shareKg parte da massa do veiculo que esta roda sustenta
     * @param driveNewtons forca pedida ao motor, para a frente
     * @param brake de 0 a 1
     * @param steerRad volante; positivo = direita
     * @return verdadeiro se encosta no chao
     */
    boolean apply(RigidBody body, TerrainView terrain, FlightAxes axes, double shareKg, double gravity, double driveNewtons, double brake,
                  double steerRad) {
        Vector3d top = body.toWorld(mount, new Vector3d());
        Vector3d up = body.orientation().transform(axes.up(), new Vector3d());
        double length = travelMeters + traction.radiusMeters();
        Ground ground = ground(terrain, top, new Vector3d(up).negate(), length);
        if (ground == null) {
            return false;
        }
        Vector3d point = new Vector3d(top).fma(-ground.distance, up);
        // o chao de blocos e plano: ele empurra para cima, e nao para onde a carroceria inclinou, senao ela puxaria para o lado
        Vector3d normal = up.y > UPRIGHT ? new Vector3d(0.0, 1.0, 0.0) : up;
        Vector3d v = body.velocityAt(point, new Vector3d());
        double weight = shareKg * gravity;
        double stiffness = weight / STATIC_SINK;
        double damping = 2.0 * DAMPING_RATIO * Math.sqrt(stiffness * shareKg);
        double load = Math.clamp(stiffness * (length - ground.distance) - damping * v.dot(normal), 0.0, MAX_LOAD * weight);
        Vector3d forward = new Vector3d(axes.forward());
        if (steer != 0.0) {
            // girar para a direita e girar em torno de "baixo"
            new Quaterniond().fromAxisAngleRad(axes.down().x, axes.down().y, axes.down().z, steer * steerRad).transform(forward);
        }
        body.orientation().transform(forward);
        forward.fma(-forward.dot(normal), normal).normalize();
        Vector3d side = forward.cross(normal, new Vector3d());
        double along = v.dot(forward);
        double across = v.dot(side);
        double grip = ground.friction * load;
        double drag = traction.at(along / traction.radiusMeters(), along, load, ground.friction).rollingNewtons();
        double pull = driveNewtons - brake * grip * along / Math.hypot(along, GRIP_SPEED);
        double slide = -grip * across / Math.hypot(across, SIDE_GRIP_SPEED);
        // o pneu tem uma aderencia so, dividida entre acelerar e virar
        double total = Math.hypot(pull, slide);
        double scale = total > grip ? grip / total : 1.0;
        body.applyForce(new Vector3d(normal).mul(load).fma(scale * pull + drag, forward).fma(scale * slide, side), point);
        return true;
    }

    /** Primeira superficie abaixo; nulo se nao ha nada no alcance. */
    private static Ground ground(TerrainView terrain, Vector3dc from, Vector3dc dir, double length) {
        Ground best = null;
        GridPos last = null;
        for (double d = 0.0; d <= length + RAY_STEP; d += RAY_STEP) {
            GridPos p = new GridPos((int) Math.floor(from.x() + d * dir.x()), (int) Math.floor(from.y() + d * dir.y()),
                    (int) Math.floor(from.z() + d * dir.z()));
            if (p.equals(last) || !terrain.isLoaded(p)) {
                continue;
            }
            last = p;
            CellShape shape = terrain.shape(p);
            for (CellBox b : shape.boxes()) {
                double hit = Ray.enter(from, dir, p.x() + b.minX(), p.y() + b.minY(), p.z() + b.minZ(),
                        p.x() + b.maxX(), p.y() + b.maxY(), p.z() + b.maxZ());
                if (hit <= length && (best == null || hit < best.distance)) {
                    best = new Ground(hit, TIRE_GRIP * shape.surface().friction());
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }
}
