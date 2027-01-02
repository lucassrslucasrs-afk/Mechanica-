package com.mechanica.electrical.grid;

import com.mechanica.api.network.Face;
import com.mechanica.electrical.CableSpec;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.ElectricalNetwork;
import com.mechanica.electrical.ElectricalNodeSpec;
import com.mechanica.electrical.NodeElectricalState;
import com.mechanica.electrical.protection.Fuse;
import com.mechanica.electrical.transformer.ElectricalCoupling;
import com.mechanica.electrical.transformer.TransformerLink;
import com.mechanica.electrical.transformer.TransformerStatus;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.ObjIntConsumer;

/**
 * Toda a fiacao de um mundo. Pecas vizinhas com contatos encostados se ligam sozinhas. Cabos em fila viram um cabo so, com o
 * comprimento somado: a conta cresce com os aparelhos e as bifurcacoes, nao com os metros de fio.
 */
public final class WireGrid {
    /** Um bloco de cabo de cobre, ida e volta (ohm). APROXIMACAO: um pouco pior que o real, para a distancia pesar. */
    static final double OHMS_PER_BLOCK = 0.003;
    private static final double CONTACT_OHMS = 0.001;
    /** Corrente que um cabo aguenta para sempre (A). */
    public static final double CABLE_AMPERES = 150.0;
    /** Aquecimento que derrete um cabo (A²·s): com 200 A, dez segundos. */
    private static final double CABLE_MELT = 175_000.0;
    private static final double CABLE_COOLING_SECONDS = 10.0;
    private static final double UNLIMITED = 1.0e9;
    private static final double TOLERANCE_WATTS = 1.0;
    private static final int MAX_SWEEPS = 20;

    private static final class Entry {
        final GridPos pos;
        final WirePart part;
        SourceModel source;
        ElectricalLoad load;
        boolean closed = true;
        /** No de cada lado; o mesmo nos dois em aparelhos e bifurcacoes; 0 em cabos de passagem. */
        int in;
        int out;
        /** Entrada do transformador, depois do rele. */
        int core;
        Stretch stretch;
        TransformerLink link;
        /** So em cabos: por onde a corrente de cada lado passa, ou nulo. */
        Exit[] exits;
        /** O que os jogadores ja sabem: ver {@link CableFlow}. */
        int flow = CableFlow.NONE;

        Entry(GridPos pos, WirePart part) {
            this.pos = pos;
            this.part = part;
        }

        boolean split() {
            return part.outlet() != null;
        }

        int node(Face side) {
            return side == part.outlet() ? out : in;
        }
    }

    /** Trecho da rede em que a corrente vai de {@code from} para {@code to} quando sai pelo lado. */
    private record Exit(int from, int to) {}

    /** Fila de cabos entre dois nos. */
    private static final class Stretch {
        final List<Entry> cables = new ArrayList<>();
        /** Pelo cabo mais fraco da fila. */
        Fuse heat = new Fuse(CABLE_AMPERES, CABLE_MELT, CABLE_COOLING_SECONDS);
        int a;
        int b;
    }

    /** Cabo aereo entre dois postes: uma ligacao longa fora da grade de blocos. As duas pontas em qualquer ordem. */
    public record Span(GridPos a, GridPos b) {
        public Span {
            if (a.compareTo(b) > 0) {
                GridPos t = a;
                a = b;
                b = t;
            }
        }
    }

    private static final class SpanRun {
        final double meters;
        final CableGrade grade;
        final Fuse heat;
        int from;
        int to;

        SpanRun(double meters, CableGrade grade) {
            this.meters = meters;
            this.grade = grade;
            this.heat = new Fuse(grade.amperes(), grade.melt(), CABLE_COOLING_SECONDS);
        }
    }

    private final Map<Span, SpanRun> spans = new LinkedHashMap<>();
    private final List<Span> snapped = new ArrayList<>();
    private final int maxParts;
    private final Map<GridPos, Entry> entries = new LinkedHashMap<>();
    private List<Stretch> stretches = List.of();
    private List<TransformerLink> links = List.of();
    private ElectricalNetwork network = new ElectricalNetwork(1);
    private boolean dirty;
    private boolean changed;

    public WireGrid(int maxParts) {
        this.maxParts = maxParts;
    }

    // ---------- pecas ----------

    /** Poe uma peca; se ja havia outra ali, troca. Falso se a rede esta cheia. */
    public boolean add(GridPos pos, WirePart part) {
        Entry old = entries.get(pos);
        if (old == null && entries.size() >= maxParts) {
            return false;
        }
        Entry e = new Entry(pos, part);
        if (old != null && old.part.kind() == part.kind()) {
            e.source = old.source;
            e.load = old.load;
            e.closed = old.closed;
            e.flow = old.flow;
        }
        entries.put(pos, e);
        dirty = true;
        return true;
    }

    public void remove(GridPos pos) {
        dirty |= entries.remove(pos) != null;
    }

    /** Liga dois postes por cima. @param meters comprimento do cabo, com a curva */
    public void addSpan(Span span, double meters, CableGrade grade) {
        SpanRun old = spans.get(span);
        if (old == null || old.meters != meters || old.grade != grade) {
            spans.put(span, new SpanRun(meters, grade));
            dirty = true;
        }
    }

    public void removeSpan(Span span) {
        dirty |= spans.remove(span) != null;
    }

    /** Corrente no cabo aereo (A); zero se uma ponta nao esta na rede. */
    public double spanAmperes(Span span) {
        SpanRun r = spans.get(span);
        return r == null || r.from == 0 || r.to == 0 ? 0.0 : network.lastCurrent(r.from, r.to);
    }

    /** Cabos aereos que derreteram no ultimo passo: quem chama os tira do mundo. */
    public List<Span> snappedSpans() {
        return List.copyOf(snapped);
    }

    /** Tipo do cabo do bloco, ou nulo se nao e cabo. */
    public CableGrade grade(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null || e.part.kind() != WirePart.Kind.CABLE ? null : e.part.grade();
    }

    public boolean contains(GridPos pos) {
        return entries.containsKey(pos);
    }

    public int size() {
        return entries.size();
    }

    // ---------- comandos ----------

    /** Fonte de um aparelho; nula = desligada. */
    public void setSource(GridPos pos, SourceModel source) {
        Entry e = entries.get(pos);
        if (e != null && !Objects.equals(e.source, source)) {
            e.source = source;
            if (!dirty) {
                network.setSource(e.in, source);
                changed = true;
            }
        }
    }

    /** Carga de um aparelho; nula = desligada. */
    public void setLoad(GridPos pos, ElectricalLoad load) {
        Entry e = entries.get(pos);
        if (e != null && !Objects.equals(e.load, load)) {
            e.load = load;
            if (!dirty) {
                network.setLoad(e.in, load);
                changed = true;
            }
        }
    }

    /** Abre ou fecha um contato. Fechar rearma a protecao; se for um fusivel, conta como novo. */
    public void setClosed(GridPos pos, boolean closed) {
        Entry e = entries.get(pos);
        if (e != null && e.closed != closed) {
            e.closed = closed;
            if (closed && e.part.device() instanceof Fuse fuse) {
                fuse.replace();
            } else if (closed && e.part.device() != null) {
                e.part.device().reset();
            }
            if (!dirty) {
                network.setClosed(e.in, e.out, closed);
                changed = true;
            }
        }
    }

    /** Religa um transformador que se desligou por sobrecarga. */
    public void resetTransformer(GridPos pos) {
        Entry e = entries.get(pos);
        if (e != null && e.link != null) {
            e.link.reset();
            changed = true;
        }
    }

    // ---------- leitura ----------
    // Entre por ou tirar uma peca e o proximo passo vale a ultima conta: sem isso, tudo piscaria no mundo inteiro.

    /** Tensao do bloco; em pecas com dois lados, a da entrada. */
    public double volts(GridPos pos) {
        Entry e = entries.get(pos);
        if (e == null) {
            return 0.0;
        }
        return e.in != 0 ? network.lastState(e.in).voltageVolts() : e.stretch == null || e.stretch.a == 0 ? 0.0 : network.lastState(e.stretch.a).voltageVolts();
    }

    public double outputVolts(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null || e.out == 0 ? 0.0 : network.lastState(e.out).voltageVolts();
    }

    /** Corrente (A): a que passa por cabos e contatos, ou a que a fonte ou a carga troca com a rede. Fontes que absorvem dao negativo. */
    public double amperes(GridPos pos) {
        Entry e = entries.get(pos);
        if (e == null) {
            return 0.0;
        }
        if (e.stretch != null) {
            return current(e.stretch);
        }
        if (e.part.kind() == WirePart.Kind.GATE) {
            return e.in == 0 ? 0.0 : network.lastCurrent(e.in, e.out);
        }
        if (e.in == 0) {
            return 0.0;
        }
        NodeElectricalState s = network.lastState(e.in);
        return e.source != null ? s.sourceCurrentAmperes() : s.loadCurrentAmperes();
    }

    /** Potencia que chegou a carga do aparelho (W). */
    public double loadWatts(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null || e.in == 0 ? 0.0 : network.lastState(e.in).loadPowerWatts();
    }

    /** Potencia que sai do transformador (W). */
    public double transformedWatts(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null || e.link == null ? 0.0 : e.link.secondaryPowerWatts();
    }

    /** Verdadeiro se a protecao desta peca desligou. */
    public boolean tripped(GridPos pos) {
        Entry e = entries.get(pos);
        return e != null && (e.link != null ? e.link.status() == TransformerStatus.TRIPPED
                : e.part.device() != null && e.part.device().isTripped());
    }

    /** Avisa os cabos em que a corrente mudou de sentido ou de faixa desde a ultima vez. @param changed recebe um {@link CableFlow} */
    public void changedFlows(ObjIntConsumer<GridPos> changed) {
        double[] leaving = new double[Face.values().length];
        for (Entry e : entries.values()) {
            if (e.part.kind() == WirePart.Kind.CABLE) {
                leaving(e, leaving);
                int now = CableFlow.encode(leaving, e.flow);
                if (now != e.flow) {
                    e.flow = now;
                    changed.accept(e.pos, now);
                }
            }
        }
    }

    /** Corrente que sai por cada lado de um cabo, na ordem de {@link Face}; negativa se entra. */
    double[] leaving(GridPos pos) {
        double[] out = new double[Face.values().length];
        leaving(entries.get(pos), out);
        return out;
    }

    private void leaving(Entry e, double[] out) {
        for (int side = 0; side < out.length; side++) {
            out[side] = e.exits == null || e.exits[side] == null ? 0.0 : signed(e.exits[side]);
        }
    }

    /** A corrente vai da tensao maior para a menor. */
    private double signed(Exit x) {
        double amperes = network.lastCurrent(x.from, x.to);
        return network.lastState(x.from).voltageVolts() >= network.lastState(x.to).voltageVolts() ? amperes : -amperes;
    }

    private static void exit(Entry e, Face side, int from, int to) {
        if (e.part.kind() == WirePart.Kind.CABLE) {
            if (e.exits == null) {
                e.exits = new Exit[Face.values().length];
            }
            e.exits[side.ordinal()] = new Exit(from, to);
        }
    }

    private double current(Stretch s) {
        return s.a == 0 || s.b == 0 ? 0.0 : network.lastCurrent(s.a, s.b);
    }

    // ---------- passo ----------

    /** Resolve a rede e aquece cabos e protecoes. Retorna os cabos que derreteram: quem chama os tira do mundo. */
    public List<GridPos> advance(double seconds) {
        if (dirty) {
            rebuild();
        }
        if (changed) {
            changed = !settle();
        }
        List<GridPos> melted = new ArrayList<>();
        for (Entry e : entries.values()) {
            if (e.link != null && e.closed != strongEnough(e)) {
                e.closed = !e.closed;
                network.setClosed(e.in, e.core, e.closed);
                changed = true;
            }
            if (e.part.device() != null && e.closed && e.part.device().update(amperes(e.pos), seconds)) {
                e.closed = false;
                network.setClosed(e.in, e.out, false);
                changed = true;
                settle(); // as leituras seguintes ja sao da rede aberta
            }
        }
        for (Stretch s : stretches) {
            if (s.heat.update(current(s), seconds)) {
                melted.add(weakest(s).pos);
                s.heat.replace();
            }
        }
        snapped.clear();
        for (Map.Entry<Span, SpanRun> e : spans.entrySet()) {
            SpanRun r = e.getValue();
            if (r.from != 0 && r.to != 0 && r.heat.update(network.lastCurrent(r.from, r.to), seconds)) {
                snapped.add(e.getKey());
            }
        }
        snapped.forEach(this::removeSpan);
        return melted;
    }

    /** O cabo que derrete primeiro: o de menos corrente; entre iguais, o do meio. */
    private static Entry weakest(Stretch s) {
        Entry out = s.cables.get(s.cables.size() / 2);
        for (Entry c : s.cables) {
            if (c.part.grade().amperes() < out.part.grade().amperes()) {
                out = c;
            }
        }
        return out;
    }

    /**
     * Rele de tensao baixa do transformador. Sem ele, uma rede alta que desaba passaria por rede comum, e os aparelhos
     * continuariam a pedir tudo ate parar o gerador. Desliga abaixo do minimo e so religa com a tensao recuperada.
     */
    private boolean strongEnough(Entry e) {
        double low = e.part.transformer().turnsRatio() < 1.0 ? 1.0 / e.part.transformer().turnsRatio() : 1.0;
        return network.lastState(e.in).voltageVolts() >= low * (e.closed ? MainsVoltage.MIN : MainsVoltage.COMFORT);
    }

    /** Falso se os transformadores ainda nao se acertaram; continua no proximo passo. */
    private boolean settle() {
        if (links.isEmpty()) {
            network.solve();
            return true;
        }
        return ElectricalCoupling.solve(network, links, TOLERANCE_WATTS, MAX_SWEEPS).converged();
    }

    // ---------- montagem ----------

    private Entry linked(Entry e, Face side) {
        Entry other = e.part.ends().contains(side) ? entries.get(e.pos.relative(side)) : null;
        return other != null && other.part.ends().contains(side.opposite()) && accepts(e, other) && accepts(other, e) ? other : null;
    }

    private static boolean accepts(Entry e, Entry other) {
        return e.part.kind() != WirePart.Kind.CLAMP || other.part.kind() == WirePart.Kind.CABLE;
    }

    private boolean passage(Entry e) {
        if (e.part.kind() != WirePart.Kind.CABLE) {
            return false;
        }
        int links = 0;
        for (Face f : Face.values()) {
            links += linked(e, f) != null ? 1 : 0;
        }
        return links == 2;
    }

    private void rebuild() {
        dirty = false;
        changed = true;
        network = new ElectricalNetwork(Math.max(1, 3 * entries.size()));
        stretches = new ArrayList<>();
        links = new ArrayList<>();
        Set<Entry> passages = new HashSet<>();
        for (Entry e : entries.values()) {
            e.stretch = null;
            e.link = null;
            e.exits = null;
            e.in = 0;
            e.out = 0;
            if (passage(e)) {
                passages.add(e);
                continue;
            }
            e.in = network.addNode(new ElectricalNodeSpec(e.source, e.load));
            e.out = e.split() ? network.addNode(ElectricalNodeSpec.junction()) : e.in;
            if (e.part.kind() == WirePart.Kind.GATE) {
                network.connect(e.in, e.out, new CableSpec(CONTACT_OHMS, UNLIMITED));
                network.setClosed(e.in, e.out, e.closed);
            } else if (e.part.kind() == WirePart.Kind.TRANSFORMER) {
                e.core = network.addNode(ElectricalNodeSpec.junction());
                network.connect(e.in, e.core, new CableSpec(CONTACT_OHMS, UNLIMITED));
                network.setClosed(e.in, e.core, e.closed);
                e.link = new TransformerLink(network, e.core, e.out, e.part.transformer());
                links.add(e.link);
            }
        }
        for (Entry e : entries.values()) {
            if (!passages.contains(e)) {
                for (Face f : e.part.ends()) {
                    if (linked(e, f) != null) {
                        walk(e, f, passages);
                    }
                }
            }
        }
        for (Map.Entry<Span, SpanRun> e : spans.entrySet()) {
            SpanRun r = e.getValue();
            Entry a = entries.get(e.getKey().a());
            Entry b = entries.get(e.getKey().b());
            r.from = 0;
            r.to = 0;
            if (a != null && b != null && a.in != 0 && b.in != 0 && a.in != b.in) {
                r.from = a.in;
                r.to = join(a.in, b.in, r.meters * r.grade.ohmsPerBlock() + 2.0 * CONTACT_OHMS);
            }
        }
    }

    /** Segue os cabos de passagem ate o proximo no. Cada fila e achada pelas duas pontas; vale uma. */
    private void walk(Entry from, Face side, Set<Entry> passages) {
        Stretch s = new Stretch();
        List<Face> entrances = new ArrayList<>();
        List<Face> outlets = new ArrayList<>();
        Entry at = linked(from, side);
        Face entered = side.opposite();
        while (passages.contains(at)) {
            s.cables.add(at);
            Face out = entered;
            for (Face f : at.part.ends()) {
                out = f != entered && linked(at, f) != null ? f : out;
            }
            entrances.add(entered);
            outlets.add(out);
            at = linked(at, out);
            entered = out.opposite();
        }
        int order = from.pos.compareTo(at.pos);
        int a = from.node(side);
        int b = at.node(entered);
        if (order > 0 || order == 0 && side.ordinal() > entered.ordinal() || a == b) {
            return;
        }
        double ohms = CONTACT_OHMS;
        double amperes = Double.POSITIVE_INFINITY;
        double melt = Double.POSITIVE_INFINITY;
        for (Entry c : s.cables) {
            ohms += c.part.grade().ohmsPerBlock();
            amperes = Math.min(amperes, c.part.grade().amperes());
            melt = Math.min(melt, c.part.grade().melt());
        }
        if (!s.cables.isEmpty() && (amperes != CABLE_AMPERES || melt != CABLE_MELT)) {
            s.heat = new Fuse(amperes, melt, CABLE_COOLING_SECONDS);
        }
        int next = join(a, b, ohms); // a mesma corrente passa pelo caminho todo: basta o primeiro trecho
        exit(from, side, a, next);
        exit(at, entered, next, a);
        if (s.cables.isEmpty()) {
            return;
        }
        for (int i = 0; i < s.cables.size(); i++) {
            exit(s.cables.get(i), entrances.get(i), next, a);
            exit(s.cables.get(i), outlets.get(i), a, next);
        }
        s.a = a;
        s.b = next;
        s.cables.forEach(c -> c.stretch = s);
        stretches.add(s);
    }

    /** Liga dois nos; se ja estao ligados por outro caminho, poe um no no meio. Retorna o no em que o primeiro foi ligado. */
    private int join(int a, int b, double ohms) {
        boolean free = !network.linked(a, b);
        if (free) {
            network.connect(a, b, new CableSpec(ohms, UNLIMITED));
            return b;
        }
        int middle = network.addNode(ElectricalNodeSpec.junction());
        network.connect(a, middle, new CableSpec(0.5 * ohms, UNLIMITED));
        network.connect(middle, b, new CableSpec(0.5 * ohms, UNLIMITED));
        return middle;
    }
}
