package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.IntStream;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * As partes de um veiculo que se dobra. A parte 0 e a que manda: a das rodas ou, com rodas dos dois lados, a do piloto. As outras se
 * penduram nela por {@link Joint}. Aqui moram os angulos; cada parte e posta na grade da parte 0, onde vivem as contas do veiculo.
 */
public final class Limbs {
    private final List<Set<GridPos>> cells;
    private final Map<GridPos, Integer> limbOf = new HashMap<>();
    private final List<Joint> joints;
    private final Set<GridPos> stuck;
    private final double[] angles;
    private final double[] rates;
    private final Quaterniond[] turns;
    private final Vector3d[] shifts;
    private final Vector3d[] spins;
    private final Vector3d[] drifts;

    private Limbs(List<Set<GridPos>> cells, List<Joint> joints, Set<GridPos> stuck) {
        this.cells = cells;
        this.joints = joints;
        this.stuck = stuck;
        for (int i = 0; i < cells.size(); i++) {
            for (GridPos p : cells.get(i)) {
                limbOf.put(p, i);
            }
        }
        this.angles = new double[joints.size()];
        this.rates = new double[joints.size()];
        this.turns = IntStream.range(0, cells.size()).mapToObj(i -> new Quaterniond()).toArray(Quaterniond[]::new);
        this.shifts = vectors(cells.size());
        this.spins = vectors(cells.size());
        this.drifts = vectors(cells.size());
    }

    private static Vector3d[] vectors(int n) {
        return IntStream.range(0, n).mapToObj(i -> new Vector3d()).toArray(Vector3d[]::new);
    }

    // ---------- achar as partes ----------

    /** Uma articulacao entre dois grupos de blocos que se tocam. */
    private record Link(GridPos pos, VehicleBlock block, GridPos front) {
        JointSpec spec() {
            return (JointSpec) block.spec();
        }
    }

    /**
     * Separa o veiculo nas articulacoes: tudo que se toca anda junto, menos pela frente de uma delas.
     *
     * @param pilot onde o piloto senta, ou nulo
     * @param axes nulo sem piloto
     * @return nulo se nao ha articulacao nenhuma
     */
    public static Limbs find(Collection<GridPos> solid, SortedMap<GridPos, VehicleBlock> blocks, GridPos pilot, FlightAxes axes) {
        List<Link> links = new ArrayList<>();
        Set<GridPos> all = new TreeSet<>(solid);
        blocks.forEach((pos, b) -> {
            if (b.kind() == VehicleBlock.Kind.JOINT) {
                links.add(new Link(pos, b, pos.relative(b.facing())));
            }
        });
        if (links.isEmpty()) {
            return null;
        }
        Map<GridPos, Integer> group = groups(all, blocks);
        Set<GridPos> stuck = new TreeSet<>();
        links.removeIf(l -> !all.contains(l.front)); // nada na frente: so um bloco a mais
        while (true) {
            links.stream().filter(l -> group.get(l.pos).equals(group.get(l.front))).forEach(l -> stuck.add(l.pos));
            links.removeIf(l -> stuck.contains(l.pos));
            int root = root(group, blocks, pilot);
            List<List<Link>> found = walk(links, group, root);
            Link bad = found == null ? null : found.stream().filter(some -> !aligned(some)).map(some -> some.get(0)).findFirst().orElse(null);
            if (found == null) { // as partes fecham um anel, e um anel nao dobra
                bad = ring(links, group, root);
            }
            if (bad == null) {
                return build(found, group, blocks, stuck, root, axes);
            }
            int from = group.get(bad.pos);
            int to = group.get(bad.front);
            group.replaceAll((p, g) -> g == from ? to : g);
        }
    }

    /** Numero do grupo de cada bloco. */
    private static Map<GridPos, Integer> groups(Set<GridPos> all, Map<GridPos, VehicleBlock> blocks) {
        Map<GridPos, Integer> out = new TreeMap<>();
        int next = 0;
        for (GridPos start : all) {
            if (out.containsKey(start)) {
                continue;
            }
            ArrayDeque<GridPos> open = new ArrayDeque<>(List.of(start));
            out.put(start, next);
            while (!open.isEmpty()) {
                GridPos p = open.poll();
                for (Face f : Face.values()) {
                    GridPos to = p.relative(f);
                    if (all.contains(to) && !cut(blocks.get(p), f) && !cut(blocks.get(to), f.opposite()) && out.putIfAbsent(to, next) == null) {
                        open.add(to);
                    }
                }
            }
            next++;
        }
        return out;
    }

    private static boolean cut(VehicleBlock b, Face side) {
        return b != null && b.kind() == VehicleBlock.Kind.JOINT && b.facing() == side;
    }

    /** O grupo com mais rodas; empatados, o do piloto, e depois o maior. */
    private static int root(Map<GridPos, Integer> group, Map<GridPos, VehicleBlock> blocks, GridPos pilot) {
        Map<Integer, Long> score = new TreeMap<>();
        group.forEach((p, g) -> score.merge(g, 1L + (blocks.containsKey(p) && blocks.get(p).kind() == VehicleBlock.Kind.WHEEL ? 1L << 40 : 0L) + (p.equals(pilot) ? 1L << 30 : 0L), Long::sum));
        int best = -1;
        for (Map.Entry<Integer, Long> e : score.entrySet()) {
            best = best < 0 || e.getValue() > score.get(best) ? e.getKey() : best;
        }
        return best;
    }

    /** Articulacoes entre cada parte e a que a segura, da raiz para as pontas; nulo se ha um anel. */
    private static List<List<Link>> walk(List<Link> links, Map<GridPos, Integer> group, int root) {
        List<List<Link>> out = new ArrayList<>();
        Set<Integer> seen = new HashSet<>(Set.of(root));
        ArrayDeque<Integer> open = new ArrayDeque<>(List.of(root));
        Set<Link> used = new HashSet<>();
        while (!open.isEmpty()) {
            int at = open.poll();
            Map<Integer, List<Link>> next = new TreeMap<>();
            for (Link l : links) {
                int a = group.get(l.pos);
                int b = group.get(l.front);
                if (!used.contains(l) && (a == at || b == at)) {
                    next.computeIfAbsent(a == at ? b : a, k -> new ArrayList<>()).add(l);
                }
            }
            for (Map.Entry<Integer, List<Link>> e : next.entrySet()) {
                if (!seen.add(e.getKey())) {
                    return null;
                }
                used.addAll(e.getValue());
                out.add(e.getValue());
                open.add(e.getKey());
            }
        }
        return out;
    }

    /** Uma articulacao que fecha um anel. */
    private static Link ring(List<Link> links, Map<GridPos, Integer> group, int root) {
        for (int n = 1; n <= links.size(); n++) {
            if (walk(links.subList(0, n), group, root) == null) {
                return links.get(n - 1);
            }
        }
        throw new IllegalStateException();
    }

    /** Todas no mesmo eixo, viradas para o mesmo lado. */
    private static boolean aligned(List<Link> some) {
        Link first = some.get(0);
        Vector3d axis = own(first.block);
        return some.stream().allMatch(l -> l.spec().kind() == first.spec().kind() && l.spec().rolled() == first.spec().rolled() && l.block.facing() == first.block.facing()
                && center(l.pos).sub(center(first.pos)).cross(axis).lengthSquared() < 1.0e-9);
    }

    private static Limbs build(List<List<Link>> found, Map<GridPos, Integer> group, Map<GridPos, VehicleBlock> blocks, Set<GridPos> stuck, int root, FlightAxes axes) {
        Map<Integer, Integer> number = new HashMap<>(Map.of(root, 0));
        List<Set<GridPos>> cells = new ArrayList<>(List.of(new TreeSet<>()));
        List<Joint> joints = new ArrayList<>();
        int pitching = 0;
        for (List<Link> some : found) {
            Link l = some.get(0);
            boolean out = number.containsKey(group.get(l.pos)); // o lado que se mexe esta na frente do bloco
            int parent = number.get(group.get(out ? l.pos : l.front));
            int child = cells.size();
            number.put(group.get(out ? l.front : l.pos), child);
            cells.add(new TreeSet<>());
            Vector3d away = vector(l.block.facing()).mul(out ? 1.0 : -1.0);
            Vector3d own = own(l.block);
            Vector3d axis = positive(l.spec(), away, own, axes);
            int channel;
            if (l.spec().keys() > 0) {
                channel = (l.spec().keys() - 1) / 2;
            } else if (l.spec().kind() == JointKind.TURNTABLE || !l.spec().kind().slides() && Math.abs(axis.y) > 0.5) {
                channel = 1;
            } else {
                channel = pitching == 0 ? 0 : Math.min(3, pitching + 1);
                pitching++;
            }
            joints.add(new Joint(l.spec().kind(), some.stream().map(Link::pos).toList(), parent, child, center(l.pos), axis, axis.dot(own) * (out ? 1.0 : -1.0), channel, l.spec().keys() > 0 && l.spec().keys() % 2 == 0 ? -1 : 1));
        }
        group.forEach((p, g) -> cells.get(number.getOrDefault(g, 0)).add(p));
        return new Limbs(cells, joints, stuck);
    }

    /** Eixo do bloco, sem olhar o veiculo: em volta dele o desenho gira a frente. */
    static Vector3d own(VehicleBlock b) {
        JointSpec spec = (JointSpec) b.spec();
        return own(spec, b.facing());
    }

    public static Vector3d own(JointSpec spec, Face facing) {
        boolean flat = facing != Face.UP && facing != Face.DOWN;
        return switch (spec.kind()) {
            case CHASSIS -> new Vector3d(0.0, 1.0, 0.0);
            case TURNTABLE, CYLINDER -> vector(facing);
            case ARM -> !flat ? spec.rolled() ? new Vector3d(0.0, 0.0, 1.0) : new Vector3d(1.0, 0.0, 0.0)
                    : spec.rolled() ? new Vector3d(0.0, 1.0, 0.0) : vector(facing).cross(new Vector3d(0.0, 1.0, 0.0));
        };
    }

    /** O mesmo eixo, apontado para que o angulo positivo erga o braco, ou leve para a direita. @param away do eixo para o lado que se mexe */
    private static Vector3d positive(JointSpec spec, Vector3d away, Vector3d own, FlightAxes axes) {
        Vector3d forward = axes == null ? new Vector3d(0.0, 0.0, -1.0) : new Vector3d(axes.forward());
        Vector3d wanted;
        if (spec.kind().slides()) {
            return new Vector3d(away); // para fora
        }
        if (spec.kind() == JointKind.CHASSIS) {
            wanted = new Vector3d(0.0, away.dot(forward) > 0.5 ? -1.0 : 1.0, 0.0); // a parte de tras aponta para a esquerda numa curva para a direita
        } else if (Math.abs(own.y) > 0.5) {
            wanted = new Vector3d(0.0, -1.0, 0.0);
        } else if (spec.kind() == JointKind.TURNTABLE) {
            wanted = own;
        } else {
            // para cima ou, num braco em pe, para tras
            Vector3d to = Math.abs(away.y) > 0.5 ? forward.negate().mul(away.y) : new Vector3d(0.0, 1.0, 0.0);
            wanted = away.cross(to, new Vector3d());
            if (Math.abs(wanted.dot(own)) < 0.5) { // de um lado para o outro
                wanted = own;
            }
        }
        return new Vector3d(own).mul(wanted.dot(own) < 0.0 ? -1.0 : 1.0);
    }

    private static Vector3d center(GridPos p) {
        return new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5);
    }

    private static Vector3d vector(Face f) {
        GridPos d = new GridPos(0, 0, 0).relative(f);
        return new Vector3d(d.x(), d.y(), d.z());
    }

    // ---------- leitura ----------

    /** Quantas partes ha. */
    public int size() {
        return cells.size();
    }

    public Set<GridPos> cells(int limb) {
        return cells.get(limb);
    }

    /** Parte de um bloco; zero se ele nao e do veiculo. */
    public int limbOf(GridPos pos) {
        return limbOf.getOrDefault(pos, 0);
    }

    /** Da raiz para as pontas. */
    public List<Joint> joints() {
        return joints;
    }

    /** Articulacoes que nao dobram, porque os dois lados se tocam por outro caminho. */
    public Set<GridPos> stuck() {
        return stuck;
    }

    public double angle(int joint) {
        return angles[joint];
    }

    /** rad/s. */
    public double rate(int joint) {
        return rates[joint];
    }

    /** Nada se mexe. */
    public boolean still() {
        return Arrays.stream(rates).allMatch(r -> r == 0.0);
    }

    /** Verdadeiro se a primeira parte depende da segunda, direta ou indiretamente, ou e ela. */
    boolean hangs(int limb, int from) {
        for (int at = limb; ; at = joints.get(at - 1).parent()) {
            if (at == from) {
                return true;
            }
            if (at == 0) {
                return false;
            }
        }
    }

    // ---------- angulos ----------

    /** Muda um angulo; vale depois de {@link #pose}. */
    public void set(int joint, double angle, double rate) {
        angles[joint] = angle;
        rates[joint] = rate;
    }

    /** Refaz o lugar de cada parte. */
    public void pose() {
        for (int j = 0; j < joints.size(); j++) { // a parte j + 1 se pendura na articulacao j
            Joint k = joints.get(j);
            int c = k.child();
            Vector3d pivot = place(k.parent(), k.pivot(), new Vector3d());
            Vector3d axis = turns[k.parent()].transform(new Vector3d(k.axis()));
            if (k.kind().slides()) {
                turns[c].set(turns[k.parent()]);
                shifts[c].set(shifts[k.parent()]).fma(angles[j], axis);
                spins[c].set(spins[k.parent()]);
                drifts[c].set(drifts[k.parent()]).fma(rates[j], axis);
                continue;
            }
            turns[c].set(turns[k.parent()]).mul(new Quaterniond().fromAxisAngleRad(k.axis().x(), k.axis().y(), k.axis().z(), angles[j])).normalize();
            shifts[c].set(pivot).sub(turns[c].transform(new Vector3d(k.pivot())));
            spins[c].set(spins[k.parent()]).fma(rates[j], axis);
            drifts[c].set(drifts[k.parent()]).sub(axis.mul(rates[j]).cross(pivot));
        }
    }

    public Quaterniondc turn(int limb) {
        return turns[limb];
    }

    public Vector3dc shift(int limb) {
        return shifts[limb];
    }

    /** Leva um ponto da grade de blocos ate onde ele esta agora, na grade da parte 0. */
    public Vector3d place(int limb, Vector3dc point, Vector3d dest) {
        dest.set(point);
        return turns[limb].transform(dest).add(shifts[limb]);
    }

    /** Eixo de uma articulacao agora, na grade da parte 0. */
    Vector3d axis(int joint) {
        return turns[joints.get(joint).parent()].transform(new Vector3d(joints.get(joint).axis()));
    }

    Vector3d pivot(int joint) {
        return place(joints.get(joint).parent(), joints.get(joint).pivot(), new Vector3d());
    }

    /** Giro de uma parte em relacao a parte 0 (rad/s). */
    public Vector3dc spin(int limb) {
        return spins[limb];
    }

    /** Velocidade de um ponto dela em relacao a parte 0. @param at na grade da parte 0 */
    public Vector3d velocity(int limb, Vector3dc at, Vector3d dest) {
        return spins[limb].cross(at, dest).add(drifts[limb]);
    }

    /** Massa do veiculo com cada parte onde esta. @param parts de cada parte, na grade de blocos */
    public MassProperties mass(List<MassProperties> parts) {
        MassProperties.Accumulator sum = new MassProperties.Accumulator();
        for (int i = 0; i < parts.size(); i++) {
            sum.add(i == 0 ? parts.get(i) : parts.get(i).moved(turns[i], shifts[i]));
        }
        return sum.build();
    }
}
