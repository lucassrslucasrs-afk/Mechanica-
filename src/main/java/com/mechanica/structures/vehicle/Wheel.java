package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CellBox;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.Terrain;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.WheelTraction;
import com.mechanica.structures.selection.GridPos;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Roda com suspensao: procura o chao embaixo de todo o pneu e o empurra, entao sobe degraus aos poucos e nao raspa o veiculo no chao.
 *
 * @param mount topo da suspensao, na grade local
 * @param travelMeters do topo da suspensao ate o eixo, com a mola solta
 * @param steer quanto acompanha o volante: 1 inteiro, 0 nada, -1 para o lado contrario, como uma roda de tras
 * @param folds trem de pouso, que se recolhe
 * @param tire o que encosta no chao
 */
public record Wheel(Vector3dc mount, WheelTraction traction, double travelMeters, double steer, Suspension suspension, boolean folds, Tire tire) {
    /** Do topo da suspensao ate o eixo, com o veiculo parado (m): igual em todas as rodas. */
    public static final double AXLE_DROP = 0.6;
    /** Perna do trem de pouso, alem da de uma roda comum (m). */
    public static final double LEG = 1.0;
    /** Pontos do pneu que procuram o chao, em raios a frente e atras do eixo. */
    private static final double[] TREAD = {0.0, 0.35, -0.35, 0.7, -0.7, 0.92, -0.92};
    /** Quanto a roda sobe alem do lugar dela parada antes do batente (m), e a dureza dele em relacao a mola. */
    private static final double BUMP_TRAVEL = 0.3;
    private static final double BUMP_STIFFNESS = 2.0;
    /** Velocidade em que a suspensao para de empurrar o veiculo para cima (m/s). */
    private static final double RISE_SPEED = 2.0;
    /** Os gomos do pneu ainda agarram uma quina este tanto acima do eixo (m). */
    private static final double CLAW = 0.25;
    /** Abaixo disso o freio cede aos poucos, para parar sem tremer (m/s). */
    private static final double GRIP_SPEED = 0.3;
    /** O mesmo de lado: menor, para uma forca pequena e constante nao arrastar o carro aos poucos. */
    private static final double SIDE_GRIP_SPEED = 0.1;
    private static final double RAY_STEP = 0.1;
    /** Com o alto mais deitado que isto, a roda esta contra uma parede, e nao no chao. */
    private static final double UPRIGHT = 0.5;
    /** Freando com tudo, a borracha escorrega esta parte da velocidade. */
    private static final double LOCKED = 0.15;
    public Wheel {
        mount = new Vector3d(mount);
        if (traction == null || suspension == null || tire == null || !(travelMeters > 0.0) || !Double.isFinite(travelMeters)) {
            throw new IllegalArgumentException("Roda invalida");
        }
    }

    /** @param distance do topo da suspensao ate o chao, como se ele fosse plano na altura em que o pneu encosta */
    private record Ground(double distance, Surface surface) {}

    /** Onde a roda encosta: so depende da pose do veiculo, e nao da velocidade, entao vale para o passo todo. */
    record Touch(Vector3dc top, Vector3dc up, Vector3dc heading, Ground ground) {
        Terrain terrain() {
            return ground.surface.terrain();
        }
    }

    /** @param mount topo do bloco da roda */
    static Wheel of(WheelSpec spec, Vector3dc mount, double steer) {
        return new Wheel(mount, new WheelTraction(spec.tire().radius(), spec.tire().rolling()), AXLE_DROP + (spec.folds() ? LEG : 0.0) + spec.suspension().sink() + spec.tire().squash(), steer, spec.suspension(), spec.folds(), spec.tire());
    }

    /** Quanto mola e pneu cedem sob o peso normal (m). */
    double sink() {
        return suspension.sink() + tire.squash();
    }

    /** @param steerRad volante; positivo = direita @return nulo no ar */
    Touch touch(RigidBody body, TerrainView terrain, FlightAxes axes, double steerRad) {
        Vector3d top = body.toWorld(mount, new Vector3d());
        Vector3d up = body.orientation().transform(axes.up(), new Vector3d());
        Vector3d heading = heading(axes, steerRad);
        body.orientation().transform(heading);
        Ground ground = tread(terrain, top, new Vector3d(up).negate(), heading, travelMeters + traction.radiusMeters());
        return ground == null ? null : new Touch(top, up, heading, ground);
    }

    /**
     * @param touch de {@link #touch}, nesta mesma pose
     * @param shareKg massa do veiculo dividida pelas rodas: da a dureza da mola
     * @param stable o maximo que a mola pode ceder (m) sem o veiculo tombar sozinho: um alto e estreito fica mais duro
     * @param restKg massa que esta roda sustenta com o veiculo parado: a mola ja vem apertada para ela, e ele fica nivelado
     * @param driveNewtons forca pedida ao motor, para a frente
     * @param brake de 0 a 1
     * @param wear desgaste do pneu, de 0 a 1
     * @param rub quantas vezes a mais ela arrasta, por o chassi estar vergado
     * @param felt recebe o peso sobre ela (N) e quanto a borracha escorrega (m/s)
     * @return do topo da suspensao ate o eixo (m), como a mola esta agora
     */
    double apply(RigidBody body, Touch touch, double shareKg, double restKg, double stable, double gravity, double driveNewtons, double brake, double wear, double rub, double[] felt) {
        Ground ground = touch.ground;
        Vector3dc up = touch.up;
        double length = travelMeters + traction.radiusMeters();
        Vector3d point = new Vector3d(touch.top).fma(-ground.distance, up);
        // o chao de blocos e plano: ele empurra para cima, e nao para onde a carroceria inclinou, senao ela puxaria para o lado
        Vector3dc normal = up.y() > UPRIGHT ? new Vector3d(0.0, 1.0, 0.0) : up;
        Vector3d v = body.velocityAt(point, new Vector3d());
        double weight = shareKg * gravity;
        double stiffness = weight / Math.min(stable, sink());
        double damping = 2.0 * suspension.damping() * Math.sqrt(stiffness * shareKg);
        double load = Math.clamp(restKg * gravity + stiffness * (length - sink() - ground.distance) - damping * v.dot(normal), 0.0,
                restKg * gravity + (suspension.maxLoad() - 1.0) * weight);
        // no fim do curso um batente aguenta o veiculo inteiro, se for preciso: a mola sozinha afundaria
        double squeezed = length - sink() - ground.distance - BUMP_TRAVEL;
        load += Math.clamp(BUMP_STIFFNESS * stiffness * squeezed, 0.0, body.massKg() * gravity);
        // o que passa do peso ergue o veiculo so ate certa velocidade: um degrau o levanta sem arremessar
        double extra = Math.max(0.0, load - restKg * gravity);
        load -= extra * Math.clamp(v.dot(normal) / RISE_SPEED, 0.0, 1.0);
        Vector3d forward = new Vector3d(touch.heading);
        forward.fma(-forward.dot(normal), normal).normalize();
        Vector3d side = forward.cross(normal, new Vector3d());
        double along = v.dot(forward);
        double across = v.dot(side);
        Terrain terrain = ground.surface.terrain();
        double grip = ground.surface.friction() * (folds ? tire.bestGrip() : tire.grip(terrain, wear, load)) * load; // trem de pouso: a pista vale para todos
        double resist = folds ? 1.0 : rub * tire.rolling(terrain, load, Math.abs(along)) / traction.rollingResistance();
        double drag = resist * traction.at(along / traction.radiusMeters(), along, load, 1.0).rollingNewtons();
        double pull = driveNewtons - brake * grip * along / Math.hypot(along, GRIP_SPEED);
        double slide = -grip * across / Math.hypot(across, SIDE_GRIP_SPEED);
        // o pneu tem uma aderencia so, dividida entre acelerar e virar
        double total = Math.hypot(pull, slide);
        double scale = total > grip ? grip / total : 1.0;
        felt[0] = load;
        felt[1] = Math.abs(across) + (brake * grip >= grip * 0.9 ? LOCKED * Math.abs(along) : 0.0);
        body.applyForce(new Vector3d(normal).mul(load).fma(scale * pull + drag, forward).fma(scale * slide, side), point);
        return ground.distance - traction.radiusMeters();
    }

    /** Para onde a roda aponta, na grade local. */
    private Vector3d heading(FlightAxes axes, double steerRad) {
        Vector3d forward = new Vector3d(axes.forward());
        // girar para a direita e girar em torno de "baixo"
        return steer == 0.0 ? forward : new Quaterniond().fromAxisAngleRad(axes.down().x, axes.down().y, axes.down().z, steer * steerRad).transform(forward);
    }

    /** O ponto do pneu que mais o levanta; nulo se nenhum alcanca o chao. */
    private Ground tread(TerrainView terrain, Vector3dc top, Vector3dc down, Vector3dc heading, double length) {
        double radius = traction.radiusMeters();
        double axle = travelMeters - sink() - CLAW;
        Ground best = null;
        for (double part : TREAD) {
            double rise = radius * (1.0 - Math.sqrt(1.0 - part * part)); // o pneu e redondo: nas pontas o chao precisa ser mais alto
            Ground g = ground(terrain, new Vector3d(top).fma(part * radius, heading), down, length - rise);
            if (g == null || part != 0.0 && g.distance < axle) { // bem mais alto que o eixo: ali e parede, e nao degrau
                continue;
            }
            if (best == null || g.distance + rise < best.distance) {
                best = new Ground(g.distance + rise, g.surface);
            }
        }
        return best;
    }

    /** Primeira superficie abaixo; nulo se nao ha nada no alcance. */
    private static Ground ground(TerrainView terrain, Vector3dc from, Vector3dc dir, double length) {
        Ground best = null;
        GridPos last = null;
        for (double d = 0.0; d <= length + RAY_STEP; d += RAY_STEP) {
            int x = (int) Math.floor(from.x() + d * dir.x());
            int y = (int) Math.floor(from.y() + d * dir.y());
            int z = (int) Math.floor(from.z() + d * dir.z());
            if (last != null && last.x() == x && last.y() == y && last.z() == z) {
                continue;
            }
            GridPos p = new GridPos(x, y, z);
            last = p;
            if (!terrain.isLoaded(p)) {
                continue;
            }
            CellShape shape = terrain.shape(p);
            for (CellBox b : shape.boxes()) {
                double hit = Ray.enter(from, dir, p.x() + b.minX(), p.y() + b.minY(), p.z() + b.minZ(),
                        p.x() + b.maxX(), p.y() + b.maxY(), p.z() + b.maxZ());
                if (hit <= length && (best == null || hit < best.distance)) {
                    best = new Ground(hit, shape.surface());
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }
}
