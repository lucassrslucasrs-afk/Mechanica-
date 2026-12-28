package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Move as articulacoes de um veiculo. As partes sao um corpo so nas contas de movimento, com a massa refeita a cada angulo; cada uma
 * colide no lugar em que esta, e o que a empurra empurra o veiculo.
 */
public final class Articulation {
    /** Tempo ate a velocidade toda (s). */
    private static final double RAMP = 0.3;
    /** Quanto a articulacao de chassi dobra para cada rad de volante, e com que pressa chega la (1/s). */
    private static final double BEND_PER_STEER = 1.4;
    private static final double BEND_GAIN = 6.0;
    /** Quanto uma parte pode entrar no chao ou em outra antes de parar (m), e a que distancia do eixo os cantos se cruzam a vontade. */
    private static final double MAX_DEPTH = 0.2;
    private static final double NEAR_PIVOT = 1.3;
    private static final double EFFICIENCY = 0.8;
    /** O que uma junta gasta so para se mexer (W). */
    private static final double IDLE_WATTS = 400.0;

    private final Limbs limbs;
    private final RigidBody root;
    private final CollisionWorld world;
    private final int rootId;
    private final List<MassProperties> parts;
    private final List<MassProperties> empty;
    private final List<RigidBody> bodies = new ArrayList<>();
    private final int[] ids;
    private final boolean[] wired;
    private final boolean[] powered;
    /** Circuitos de oleo e as pecas por onde ele chega a cada junta; nulo onde nao chega. */
    private final Hydraulics oil;
    private final List<Set<GridPos>> hoses = new ArrayList<>();
    /** Velocidade que o piloto pede a cada junta (rad/s ou m/s), consiga ela ou nao. */
    private final double[] asked;
    private final double[] depth;
    private Vector3d push = new Vector3d();
    private Vector3d twist = new Vector3d();
    private boolean overloaded;
    private boolean blocked;

    /**
     * @param root corpo do veiculo, ja no mundo com a forma da parte 0
     * @param parts massa de cada parte, na grade de blocos
     * @param shapes forma de cada parte
     * @param wired articulacoes a que o painel chega
     * @param powered as que recebem forca de um eixo
     * @param oil circuitos de oleo, ou nulo
     * @param oiled por onde o oleo chega as juntas que ele alcanca
     */
    public Articulation(Limbs limbs, RigidBody root, CollisionWorld world, int rootId, List<MassProperties> parts, List<BodyShape> shapes, Set<Joint> wired, Set<Joint> powered, Hydraulics oil, Map<Joint, Set<GridPos>> oiled) {
        this.limbs = limbs;
        this.root = root;
        this.world = world;
        this.rootId = rootId;
        this.parts = new ArrayList<>(parts);
        this.empty = List.copyOf(parts);
        this.oil = oil;
        this.ids = new int[limbs.size()];
        ids[0] = rootId;
        limbs.pose();
        bodies.add(root);
        for (int i = 1; i < limbs.size(); i++) {
            RigidBody b = new RigidBody(parts.get(i), BodyState.atRest(new Vector3d()));
            b.ride(root);
            bodies.add(b);
            follow(i);
            ids[i] = world.add(b, shapes.get(i), rootId);
        }
        int n = limbs.joints().size();
        this.wired = new boolean[n];
        this.powered = new boolean[n];
        this.depth = new double[n];
        this.asked = new double[n];
        for (int j = 0; j < n; j++) {
            this.wired[j] = wired.contains(limbs.joints().get(j));
            this.powered[j] = powered.contains(limbs.joints().get(j));
            hoses.add(oiled.get(limbs.joints().get(j)));
        }
        root.setMass(limbs.mass(this.parts));
    }

    public Limbs limbs() {
        return limbs;
    }

    /** O que uma parte carrega agora, como a terra numa cacamba. */
    public void setCargo(int limb, double kg, Vector3dc center) {
        MassProperties before = parts.get(limb);
        MassProperties now = kg <= 0.0 ? empty.get(limb) : with(empty.get(limb), kg, center);
        if (Math.abs(before.massKg() - now.massKg()) > 0.5) {
            parts.set(limb, now);
            settle();
            push = null;
            world.wake(rootId);
        }
    }

    private static MassProperties with(MassProperties part, double kg, Vector3dc at) {
        MassProperties.Accumulator sum = new MassProperties.Accumulator().add(part);
        return sum.addBlock(kg, at.x(), at.y(), at.z()).build();
    }

    /** Para onde o piloto quer levar um ponto de uma parte, na grade da parte 0 (m/s); zero se nao pede nada. */
    public Vector3d intent(int limb, Vector3dc at) {
        Vector3d out = new Vector3d();
        for (int j = 0; j < asked.length; j++) {
            Joint k = limbs.joints().get(j);
            if (asked[j] != 0.0 && limbs.hangs(limb, k.child())) {
                Vector3d axis = limbs.axis(j);
                out.add(k.kind().slides() ? axis.mul(asked[j]) : axis.mul(asked[j]).cross(new Vector3d(at).sub(limbs.pivot(j))));
            }
        }
        return out;
    }

    /** Pressao do oleo que chega ao que segura uma parte, de 0 a 1. */
    public double pressure(int limb) {
        double out = 0.0;
        for (int j = 0; j < asked.length; j++) {
            if (hoses.get(j) != null && limbs.hangs(limb, limbs.joints().get(j).child())) {
                out = Math.max(out, oil.at(hoses.get(j)).pressure());
            }
        }
        return out;
    }

    /** Tira as partes do mundo. */
    public void remove() {
        for (int i = 1; i < ids.length; i++) {
            world.remove(ids[i]);
        }
    }

    /** Alguma junta nao ergue o peso que tem. */
    public boolean overloaded() {
        return overloaded;
    }

    /** Alguma parou por bater em algo. */
    public boolean blocked() {
        return blocked;
    }

    /** Corpo da parte de um bloco, para saber onde ele esta. */
    public RigidBody body(int limb) {
        return bodies.get(limb);
    }

    /** Tudo como foi montado, sem se mexer; serve para virar blocos de novo. */
    public double[] straighten() {
        double[] before = new double[limbs.joints().size()];
        for (int j = 0; j < before.length; j++) {
            before[j] = limbs.angle(j);
        }
        restore(new double[before.length]);
        return before;
    }

    public void restore(double[] angles) {
        for (int j = 0; j < angles.length; j++) {
            limbs.set(j, angles[j], 0.0);
        }
        settle();
        push = null;
    }

    private void follow(int limb) {
        Vector3dc center = parts.get(limb).center();
        Vector3d at = limbs.place(limb, center, new Vector3d());
        bodies.get(limb).hold(at, limbs.turn(limb), limbs.velocity(limb, at, new Vector3d()), limbs.spin(limb));
    }

    private void settle() {
        limbs.pose();
        root.setMass(limbs.mass(parts));
        for (int i = 1; i < limbs.size(); i++) {
            follow(i);
        }
    }

    /** Peso do que se pendura numa junta, em volta do eixo dela (N m) ou ao longo dele (N); positivo ajuda o lado positivo. */
    double weight(int joint) {
        Vector3d down = root.orientation().transformInverse(new Vector3d(0.0, -Constants.STANDARD_GRAVITY, 0.0), new Vector3d());
        Vector3d pivot = limbs.pivot(joint);
        Vector3d sum = new Vector3d();
        for (int i = 1; i < limbs.size(); i++) {
            if (limbs.hangs(i, limbs.joints().get(joint).child())) {
                Vector3d pull = new Vector3d(down).mul(parts.get(i).massKg());
                Vector3d arm = limbs.place(i, parts.get(i).center(), new Vector3d()).sub(pivot);
                sum.add(limbs.joints().get(joint).kind().slides() ? pull : arm.cross(pull));
            }
        }
        return sum.dot(limbs.axis(joint));
    }

    /** Peso na junta mais apertada, na pior posicao dela, em relacao ao que ela ergue. */
    double load() {
        double worst = 0.0;
        for (int j = 0; j < limbs.joints().size(); j++) {
            Joint k = limbs.joints().get(j);
            if (k.kind().slides() ? Math.abs(k.axis().y()) > 0.5 : k.kind() == JointKind.ARM && Math.abs(k.axis().y()) < 0.5) {
                double reach = 0.0;
                for (int i = 1; i < limbs.size(); i++) {
                    if (limbs.hangs(i, k.child())) {
                        Vector3d arm = new Vector3d(parts.get(i).center()).sub(k.pivot());
                        reach += parts.get(i).massKg() * Constants.STANDARD_GRAVITY * (k.kind().slides() ? 1.0 : arm.fma(-arm.dot(k.axis()), k.axis()).length());
                    }
                }
                worst = Math.max(worst, reach / (hoses.get(j) == null ? k.strength() : k.oilStrength()));
            }
        }
        return worst;
    }

    /**
     * Um passo, antes do veiculo e da colisao.
     *
     * @param steer volante (rad); positivo = direita
     * @param running motor ligado
     * @param supplyWatts o que ele pode dar
     * @return potencia gasta (W)
     */
    public double tick(PilotKeys keys, double steer, boolean running, double supplyWatts, double seconds) {
        overloaded = false;
        blocked = false;
        boolean moved = !limbs.still();
        double watts = 0.0;
        for (int j = 0; j < limbs.joints().size(); j++) {
            Joint k = limbs.joints().get(j);
            double want = 0.0;
            double most = k.kind().rate();
            if (k.kind().steered()) {
                double target = Math.clamp(steer * BEND_PER_STEER, -k.kind().limit(), k.kind().limit());
                double assist = oil == null ? Double.NaN : oil.steering();
                most *= assist > 0.0 ? 1.0 + (Vehicle.OIL_STEER - 1.0) * assist : 1.0;
                want = wired[j] ? Math.clamp(BEND_GAIN * (target - limbs.angle(j)), -most, most) : 0.0;
                want = Math.abs(want) < 1.0e-3 ? 0.0 : want;
            } else if (wired[j]) {
                want = most * k.way() * keys.arm(k.channel());
                asked[j] = want;
                Hydraulics.Circuit c = hoses.get(j) == null ? null : oil.at(hoses.get(j));
                double strength = running && powered[j] ? k.strength() : 0.0;
                if (c != null && c.pressure() * k.oilStrength() > strength) {
                    double open = oil.open(hoses.get(j));
                    strength = c.pressure() * k.oilStrength();
                    if (want != 0.0) {
                        c.draw(k.kind().flow() * k.blocks().size() * open);
                    }
                    want *= c.speed(open);
                } else if (strength == 0.0) {
                    want = 0.0;
                }
                double weight = weight(j);
                if (want * weight < 0.0 && Math.abs(weight) > strength) {
                    want = 0.0;
                    overloaded = true;
                }
                double cost = want == 0.0 ? 0.0 : IDLE_WATTS + Math.max(0.0, -weight * want) / EFFICIENCY;
                double share = cost <= 0.0 ? 1.0 : Math.clamp((supplyWatts - watts) / cost, 0.0, 1.0);
                want *= share;
                watts += cost * share;
            }
            double step = most * seconds / RAMP;
            double rate = k.kind().steered() ? want : limbs.rate(j) + Math.clamp(want - limbs.rate(j), -step, step);
            if (rate == 0.0 && limbs.rate(j) == 0.0) {
                continue;
            }
            moved = true;
            turn(j, rate, seconds);
        }
        if (moved) {
            settle();
            react();
            world.wake(rootId);
        }
        return watts;
    }

    private void turn(int j, double rate, double seconds) {
        Joint k = limbs.joints().get(j);
        double from = limbs.angle(j);
        double to = Math.clamp(from + rate * seconds, k.kind().least(), k.kind().limit());
        limbs.set(j, to, (to - from) / seconds);
        limbs.pose();
        for (int i = 1; i < limbs.size(); i++) {
            follow(i);
        }
        double now = depth(j);
        if (now > MAX_DEPTH && now > depth[j]) {
            limbs.set(j, from, 0.0);
            blocked = true;
        } else {
            depth[j] = now;
        }
    }

    /** Quanto o que se pendura numa junta entra no chao ou no resto do veiculo (m). */
    private double depth(int joint) {
        double worst = 0.0;
        int child = limbs.joints().get(joint).child();
        Vector3d pivot = root.toWorld(limbs.pivot(joint), new Vector3d());
        Vector3d axis = root.orientation().transform(limbs.axis(joint));
        for (int i = 1; i < limbs.size(); i++) {
            if (!limbs.hangs(i, child)) {
                continue;
            }
            if (!limbs.joints().get(joint).kind().steered()) { // o chassi roda no chao: la quem o segura sao as rodas
                worst = Math.max(worst, world.terrainDepth(ids[i]));
            }
            for (int other = 0; other < limbs.size(); other++) {
                if (!limbs.hangs(other, child)) {
                    worst = Math.max(worst, world.depth(ids[i], ids[other], p -> new Vector3d(p).sub(pivot).cross(axis).length() < NEAR_PIVOT));
                }
            }
        }
        return worst;
    }

    /** Uma parte que comeca a se mexer empurra o resto para o outro lado: o movimento total nao muda sozinho. */
    private void react() {
        Vector3d linear = new Vector3d();
        Vector3d angular = new Vector3d();
        Vector3dc center = root.mass().center();
        for (int i = 1; i < limbs.size(); i++) {
            MassProperties m = parts.get(i).moved(limbs.turn(i), limbs.shift(i));
            Vector3d p = limbs.velocity(i, m.center(), new Vector3d()).mul(m.massKg());
            linear.add(p);
            angular.add(new Vector3d(m.center()).sub(center).cross(p)).add(m.inertia().transform(limbs.spin(i), new Vector3d()));
        }
        root.orientation().transform(linear);
        root.orientation().transform(angular);
        if (push == null) { // a massa mudou de lugar: nada a empurrar
            push = linear;
            twist = angular;
            return;
        }
        root.applyImpulse(new Vector3d(push).sub(linear), root.position());
        root.applySpin(new Vector3d(twist).sub(angular));
        push = linear;
        twist = angular;
    }
}
