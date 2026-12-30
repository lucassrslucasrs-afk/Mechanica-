package com.mechanica.physics.aero;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Transforma blocos de asa em superficies. O formato manda: a envergadura define o rendimento, a largura de cada trecho
 * define a area e o ponto de aplicacao. A asa e dividida em faixas, entao a ponta pode estolar antes da raiz, e rolar o
 * aviao muda o angulo de cada lado (amortecimento de rolagem).
 *
 * <p>O desenho tambem conta: asa inclinada (diedro, cauda em V) sustenta na direcao em que esta virada; asa enflechada
 * sustenta menos por grau e estola mais tarde; duas asas empilhadas perto uma da outra se atrapalham.
 */
public final class WingBuilder {
    /** Faixas por asa, no maximo. */
    private static final int MAX_STRIPS = 6;
    /** Enflechamento maior que este conta como este. */
    private static final double MAX_SWEEP = Math.toRadians(60);
    /** Asas empilhadas: o pior rendimento, encostadas, e a folga, em cordas, a partir da qual nao se atrapalham. */
    private static final double STACKED = 0.75;
    private static final double CLEAR_GAP = 2.5;

    private WingBuilder() {}

    /** Blocos ligados no mesmo plano, em coordenadas da asa. */
    private static final class Group {
        final WingBlock kind;
        /** Altura do plano ao longo de {@code up}. */
        final int height;
        /** Por posicao na envergadura: posicoes ao longo de forward. */
        final TreeMap<Integer, List<Integer>> columns = new TreeMap<>();
        int area;
        double effectiveSpan;
        double sweep;
        double stacking = 1.0;

        Group(WingBlock kind, int height) {
            this.kind = kind;
            this.height = height;
        }

        int front() {
            return columns.values().stream().flatMap(List::stream).mapToInt(Integer::intValue).max().orElseThrow();
        }

        int back() {
            return columns.values().stream().flatMap(List::stream).mapToInt(Integer::intValue).min().orElseThrow();
        }
    }

    /**
     * @param wings blocos de asa, na grade local
     * @param solid todos os blocos da estrutura: duas asas separadas so pela fuselagem trabalham como uma
     */
    public static List<WingStrip> build(Map<GridPos, WingBlock> wings, Set<GridPos> solid) {
        return build(wings, solid, Set.of());
    }

    /** @param torn blocos rasgados ou tortos: a faixa deles sustenta menos e arrasta mais, na parte que tem deles */
    public static List<WingStrip> build(Map<GridPos, WingBlock> wings, Set<GridPos> solid, Set<GridPos> torn) {
        List<Group> groups = group(wings);
        join(groups, solid);
        sweep(groups);
        stack(groups);
        List<WingStrip> out = new ArrayList<>();
        for (Group g : groups) {
            strips(g, out, torn);
        }
        return out;
    }

    private static List<Group> group(Map<GridPos, WingBlock> wings) {
        List<Group> groups = new ArrayList<>();
        Set<GridPos> done = new HashSet<>();
        for (GridPos start : new TreeSet<>(wings.keySet())) {
            if (!done.add(start)) {
                continue;
            }
            WingBlock kind = wings.get(start);
            Group g = new Group(kind, along(start, kind.up()));
            ArrayDeque<GridPos> open = new ArrayDeque<>(List.of(start));
            while (!open.isEmpty()) {
                GridPos p = open.poll();
                g.columns.computeIfAbsent(along(p, spanFace(kind)), k -> new ArrayList<>()).add(along(p, kind.forward()));
                g.area++;
                for (Face f : Face.values()) {
                    GridPos next = p.relative(f);
                    if (f.axis() != kind.up().axis() && kind.equals(wings.get(next)) && done.add(next)) {
                        open.add(next);
                    }
                }
            }
            g.effectiveSpan = g.columns.size();
            groups.add(g);
        }
        return groups;
    }

    /** Une o vao de duas meias asas quando so ha fuselagem entre elas. */
    private static void join(List<Group> groups, Set<GridPos> solid) {
        for (int i = 0; i < groups.size(); i++) {
            for (int j = 0; j < groups.size(); j++) {
                Group a = groups.get(i);
                Group b = groups.get(j);
                if (i == j || !a.kind.mirrors(b.kind) || a.height != b.height || a.columns.lastKey() >= b.columns.firstKey()
                        || a.back() > b.front() || b.back() > a.front()) {
                    continue;
                }
                int chordwise = Math.max(a.back(), b.back());
                boolean filled = true;
                for (int s = a.columns.lastKey() + 1; s < b.columns.firstKey(); s++) {
                    filled &= solid.contains(position(a.kind, a.height, s, chordwise));
                }
                if (filled) {
                    double span = b.columns.lastKey() - a.columns.firstKey() + 1;
                    // cada metade guarda a parte dela, para que AR = (vao total)² / area total
                    double ratio = span * span / (a.area + b.area + (b.columns.firstKey() - a.columns.lastKey() - 1)
                            * 0.5 * ((double) a.area / a.columns.size() + (double) b.area / b.columns.size()));
                    a.effectiveSpan = Math.sqrt(ratio * a.area);
                    b.effectiveSpan = Math.sqrt(ratio * b.area);
                }
            }
        }
    }

    /**
     * Enflechamento de cada grupo: quanto o bordo de ataque recua por bloco de envergadura, medido a partir do meio de
     * todas as asas iguais (o eixo do aviao, numa asa simetrica). Uma deriva nao tem.
     */
    private static void sweep(List<Group> groups) {
        for (Group g : groups) {
            if (g.kind.up().axis() != Face.UP.axis() || g.columns.size() < 2) {
                continue;
            }
            double total = 0.0;
            int count = 0;
            for (Group o : groups) {
                if (o.kind.forward() == g.kind.forward() && o.kind.up() == g.kind.up()) {
                    for (var e : o.columns.entrySet()) {
                        total += (e.getKey() + 0.5) * e.getValue().size();
                        count += e.getValue().size();
                    }
                }
            }
            double middle = total / count;
            // reta dos minimos quadrados: bordo de ataque contra a distancia ao meio
            double sx = 0.0;
            double sy = 0.0;
            double sxx = 0.0;
            double sxy = 0.0;
            for (var e : g.columns.entrySet()) {
                double x = Math.abs(e.getKey() + 0.5 - middle);
                double y = e.getValue().stream().mapToInt(Integer::intValue).max().orElseThrow() + 1.0;
                sx += x;
                sy += y;
                sxx += x * x;
                sxy += x * y;
            }
            int n = g.columns.size();
            double spread = n * sxx - sx * sx;
            if (spread > 1.0e-9) {
                g.sweep = Math.clamp(Math.atan(-(n * sxy - sx * sy) / spread), -MAX_SWEEP, MAX_SWEEP);
            }
        }
    }

    /** Biplano: uma asa logo acima da outra, sobre a mesma corda, desvia o ar da vizinha. */
    private static void stack(List<Group> groups) {
        for (Group a : groups) {
            for (Group b : groups) {
                if (a == b || a.kind.up() != b.kind.up() || a.kind.forward() != b.kind.forward() || a.height == b.height
                        || a.columns.lastKey() < b.columns.firstKey() || b.columns.lastKey() < a.columns.firstKey() || a.back() > b.front() || b.back() > a.front()) {
                    continue;
                }
                double chord = (double) a.area / a.columns.size();
                double gap = (Math.abs(a.height - b.height) - 1.0) / chord;
                a.stacking = Math.min(a.stacking, Math.clamp(STACKED + (1.0 - STACKED) * gap / CLEAR_GAP, STACKED, 1.0));
            }
        }
    }

    private static void strips(Group g, List<WingStrip> out, Set<GridPos> torn) {
        double aspect = g.stacking * g.effectiveSpan * g.effectiveSpan / g.area;
        Airfoil airfoil = (g.kind.cambered() ? Airfoil.cambered(aspect) : Airfoil.flat(aspect)).swept(g.sweep);
        Vector3d f = axis(g.kind.forward());
        Vector3d up = new Quaterniond().fromAxisAngleRad(f.x, f.y, f.z, g.kind.rollRad()).transform(axis(g.kind.up()));
        List<Integer> columns = List.copyOf(g.columns.keySet());
        int count = Math.min(MAX_STRIPS, columns.size());
        for (int i = 0; i < count; i++) {
            List<Integer> part = columns.subList(i * columns.size() / count, (i + 1) * columns.size() / count);
            double area = 0.0;
            double leading = 0.0;
            double span = 0.0;
            List<GridPos> blocks = new ArrayList<>();
            for (int s : part) {
                List<Integer> cells = g.columns.get(s);
                cells.forEach(c -> blocks.add(position(g.kind, g.height, s, c)));
                area += cells.size();
                leading += cells.size() * (cells.stream().mapToInt(Integer::intValue).max().orElseThrow() + 1.0);
                span += cells.size() * (s + 0.5);
            }
            double chord = area / part.size();
            // medias ponderadas pela area; a forca age a 1/4 da corda atras do bordo de ataque
            Vector3d position = axis(g.kind.up()).mul(g.height + 0.5).fma(span / area, axis(spanFace(g.kind)))
                    .fma(leading / area - 0.25 * chord, axis(g.kind.forward()));
            // "along" mede no sentido da face, mas o bloco ocupa [p, p+1] no eixo: corrige faces negativas
            position.add(offset(g.kind.up())).add(offset(spanFace(g.kind))).add(offset(g.kind.forward()));
            double broken = blocks.stream().filter(torn::contains).count() / (double) blocks.size();
            out.add(new WingStrip(new LiftingSurface(position, axis(g.kind.forward()), up, area, broken > 0.0 ? airfoil.torn(broken) : airfoil), chord, part.size(), g.sweep, blocks));
        }
    }

    /** Sentido positivo da envergadura: o eixo que sobra. */
    private static Face spanFace(WingBlock k) {
        for (Face f : new Face[] {Face.EAST, Face.UP, Face.SOUTH}) {
            if (f.axis() != k.up().axis() && f.axis() != k.forward().axis()) {
                return f;
            }
        }
        throw new IllegalStateException();
    }

    private static int along(GridPos p, Face f) {
        GridPos d = new GridPos(0, 0, 0).relative(f);
        return p.x() * d.x() + p.y() * d.y() + p.z() * d.z();
    }

    private static Vector3d axis(Face f) {
        GridPos d = new GridPos(0, 0, 0).relative(f);
        return new Vector3d(d.x(), d.y(), d.z());
    }

    /** No sentido negativo a coordenada -p cobre [-p-1, -p]: tudo anda um bloco. */
    private static Vector3d offset(Face f) {
        Vector3d a = axis(f);
        return a.x + a.y + a.z < 0.0 ? a.negate() : new Vector3d();
    }

    private static GridPos position(WingBlock k, int height, int span, int chordwise) {
        GridPos u = new GridPos(0, 0, 0).relative(k.up());
        GridPos s = new GridPos(0, 0, 0).relative(spanFace(k));
        GridPos f = new GridPos(0, 0, 0).relative(k.forward());
        return new GridPos(u.x() * height + s.x() * span + f.x() * chordwise, u.y() * height + s.y() * span + f.y() * chordwise,
                u.z() * height + s.z() * span + f.z() * chordwise);
    }
}
