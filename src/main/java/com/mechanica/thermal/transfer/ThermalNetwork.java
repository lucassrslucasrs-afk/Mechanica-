package com.mechanica.thermal.transfer;

import com.mechanica.api.network.INetwork;
import com.mechanica.api.network.NetworkDomain;
import com.mechanica.thermal.ThermalEvent;
import com.mechanica.thermal.ThermalSnapshot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Corpos que trocam calor entre si, com o ambiente e com reservatorios de temperatura fixa (lava, agua corrente).
 *
 * <p>Mudancas marcam so os agrupamentos afetados, remontados no proximo {@link #advance}. Agrupamentos em regime
 * adormecem e nao custam nada ate algo mudar. Reservatorios nao unem agrupamentos. Corpos sozinhos com troca
 * linear podem ficar no {@code ThermalSystem} do Modulo 21; aqui dao o mesmo resultado.
 *
 * <p>Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class ThermalNetwork implements INetwork {
    static final class Body {
        final int id;
        double capacity;
        SurfaceExchange exchange;
        double ambient;
        double power;
        double kelvin;
        ThermalCluster cluster;
        final Set<Integer> links = new LinkedHashSet<>();
        final TreeSet<Double> thresholds = new TreeSet<>();

        Body(int id) {
            this.id = id;
        }
    }

    private static final class Reservoir {
        double kelvin;
        final Set<Integer> links = new LinkedHashSet<>();
    }

    /** {@code b} e um corpo ou um reservatorio; {@code a} e sempre um corpo. */
    private static final class Link {
        final int a;
        final int b;
        double conductance;

        Link(int a, int b, double conductance) {
            this.a = a;
            this.b = b;
            this.conductance = conductance;
        }
    }

    private final Map<Integer, Body> bodies = new HashMap<>();
    private final Map<Integer, Reservoir> reservoirs = new HashMap<>();
    private final Map<Integer, Link> links = new HashMap<>();
    private final Set<ThermalCluster> active = new LinkedHashSet<>();
    private final Set<ThermalCluster> settled = new LinkedHashSet<>();
    private final Set<Integer> dirty = new LinkedHashSet<>();
    private final List<ThermalEvent> instant = new ArrayList<>();
    private int nextId = 1;
    private long version;
    private long rebuilds;
    private double now;
    private double suppliedJoules;
    private double lostJoules;
    private final int maxBodies;

    /** @param maxBodies limite de corpos (ver {@code ServerSettings.maxNetworkNodes}) */
    public ThermalNetwork(int maxBodies) {
        if (maxBodies < 1) {
            throw new IllegalArgumentException("maxBodies deve ser >= 1: " + maxBodies);
        }
        this.maxBodies = maxBodies;
    }

    @Override
    public NetworkDomain domain() {
        return NetworkDomain.THERMAL;
    }

    @Override
    public int nodeCount() {
        return bodies.size();
    }

    @Override
    public long topologyVersion() {
        return version;
    }

    /** Agrupamentos remontados ate agora (diagnostico: nao cresce enquanto nada muda). */
    public long rebuildCount() {
        return rebuilds;
    }

    /** Agrupamentos que ainda consomem processamento. */
    public int activeClusterCount() {
        rebuild();
        return active.size();
    }

    public double now() {
        return now;
    }

    /** Calor total fornecido: fontes e {@link #addHeat} (J). */
    public double suppliedJoules() {
        return suppliedJoules;
    }

    /** Calor total que saiu para ambientes e reservatorios (J; negativo = entrou). */
    public double lostJoules() {
        return lostJoules;
    }

    // ---------- topologia ----------

    public int addBody(double heatCapacityJPerK, SurfaceExchange exchange, double initialKelvin, double ambientKelvin,
                       double heatWatts) {
        HeatTransferMath.requirePositive(heatCapacityJPerK, "heatCapacityJPerK");
        HeatTransferMath.requirePositive(initialKelvin, "initialKelvin");
        HeatTransferMath.requirePositive(ambientKelvin, "ambientKelvin");
        HeatTransferMath.requireNonNegative(heatWatts, "heatWatts");
        requireExchange(exchange);
        if (bodies.size() >= maxBodies) {
            throw new IllegalStateException("Limite de corpos da rede termica atingido: " + maxBodies);
        }
        Body b = new Body(nextId++);
        b.capacity = heatCapacityJPerK;
        b.exchange = exchange;
        b.kelvin = initialKelvin;
        b.ambient = ambientKelvin;
        b.power = heatWatts;
        bodies.put(b.id, b);
        dirty.add(b.id);
        version++;
        return b.id;
    }

    /** Recria um corpo salvo. O tempo descarregado conta como resfriamento sozinho, sem fonte nem vizinhos. */
    public int restoreBody(double heatCapacityJPerK, SurfaceExchange exchange, ThermalSnapshot snapshot, double ambientKelvin) {
        ThermalNetwork alone = new ThermalNetwork(1);
        int id = alone.addBody(heatCapacityJPerK, exchange, snapshot.temperatureKelvin(), ambientKelvin, 0.0);
        alone.advance(Math.max(0.0, now - snapshot.savedAtSeconds()));
        return addBody(heatCapacityJPerK, exchange, alone.temperature(id), ambientKelvin, 0.0);
    }

    public ThermalSnapshot snapshot(int bodyId) {
        return new ThermalSnapshot(temperature(bodyId), now);
    }

    public void removeBody(int bodyId) {
        Body b = body(bodyId);
        for (int link : List.copyOf(b.links)) {
            removeLink(link);
        }
        invalidate(b);
        dirty.remove(bodyId);
        bodies.remove(bodyId);
        version++;
    }

    public int addReservoir(double kelvin) {
        HeatTransferMath.requirePositive(kelvin, "kelvin");
        Reservoir r = new Reservoir();
        r.kelvin = kelvin;
        reservoirs.put(nextId, r);
        version++;
        return nextId++;
    }

    public void setReservoirTemperature(int reservoirId, double kelvin) {
        HeatTransferMath.requirePositive(kelvin, "kelvin");
        Reservoir r = reservoir(reservoirId);
        if (r.kelvin != kelvin) {
            r.kelvin = kelvin;
            r.links.forEach(l -> invalidate(bodies.get(links.get(l).a)));
        }
    }

    public void removeReservoir(int reservoirId) {
        for (int link : List.copyOf(reservoir(reservoirId).links)) {
            removeLink(link);
        }
        reservoirs.remove(reservoirId);
        version++;
    }

    /** Liga dois corpos, ou um corpo e um reservatorio (em qualquer ordem). Ligacoes repetidas somam. */
    public int link(int first, int second, double conductanceWPerK) {
        HeatTransferMath.requirePositive(conductanceWPerK, "conductanceWPerK");
        if (first == second) {
            throw new IllegalArgumentException("Um corpo nao se liga a si mesmo");
        }
        boolean swap = reservoirs.containsKey(first);
        int a = swap ? second : first;
        int b = swap ? first : second;
        Body body = body(a);
        Set<Integer> other = reservoirs.containsKey(b) ? reservoirs.get(b).links : body(b).links;
        int id = nextId++;
        links.put(id, new Link(a, b, conductanceWPerK));
        body.links.add(id);
        other.add(id);
        invalidateLink(links.get(id));
        version++;
        return id;
    }

    public void setLinkConductance(int linkId, double conductanceWPerK) {
        HeatTransferMath.requirePositive(conductanceWPerK, "conductanceWPerK");
        Link l = requireLink(linkId);
        if (l.conductance != conductanceWPerK) {
            l.conductance = conductanceWPerK;
            invalidateLink(l);
        }
    }

    public void removeLink(int linkId) {
        Link l = requireLink(linkId);
        invalidateLink(l);
        links.remove(linkId);
        bodies.get(l.a).links.remove(linkId);
        if (reservoirs.containsKey(l.b)) {
            reservoirs.get(l.b).links.remove(linkId);
        } else {
            bodies.get(l.b).links.remove(linkId);
        }
        version++;
    }

    // ---------- entradas ----------

    public void setHeatPower(int bodyId, double watts) {
        HeatTransferMath.requireNonNegative(watts, "watts");
        Body b = body(bodyId);
        if (b.power != watts) {
            b.power = watts;
            invalidate(b);
        }
    }

    public void setAmbient(int bodyId, double kelvin) {
        HeatTransferMath.requirePositive(kelvin, "kelvin");
        Body b = body(bodyId);
        if (b.ambient != kelvin) {
            b.ambient = kelvin;
            invalidate(b);
        }
    }

    /** Troca a superficie: ligar um ventilador, mergulhar em agua, instalar isolamento. */
    public void setExchange(int bodyId, SurfaceExchange exchange) {
        Body b = body(bodyId);
        if (!b.exchange.equals(requireExchange(exchange))) {
            b.exchange = exchange;
            invalidate(b);
        }
    }

    /** Calor instantaneo (J); negativo retira. A temperatura deve continuar positiva. */
    public void addHeat(int bodyId, double joules) {
        if (!Double.isFinite(joules)) {
            throw new IllegalArgumentException("joules nao finito");
        }
        Body b = body(bodyId);
        double before = b.kelvin;
        double after = before + joules / b.capacity;
        if (!(after > 0.0)) {
            throw new IllegalArgumentException("Retirada de calor levaria a temperatura <= 0 K");
        }
        b.kelvin = after;
        suppliedJoules += joules;
        invalidate(b);
        for (double threshold : b.thresholds) {
            boolean rising = before < threshold && after >= threshold;
            if (rising || (before > threshold && after <= threshold)) {
                instant.add(new ThermalEvent(bodyId, threshold, rising, now));
            }
        }
    }

    public void addThreshold(int bodyId, double kelvin) {
        HeatTransferMath.requirePositive(kelvin, "kelvin");
        body(bodyId).thresholds.add(kelvin);
    }

    // ---------- leitura ----------

    public double temperature(int bodyId) {
        return body(bodyId).kelvin;
    }

    /** Capacidade termica do corpo (J/K). */
    public double heatCapacity(int bodyId) {
        return body(bodyId).capacity;
    }

    /** Potencia (W) do corpo para o ambiente dele. */
    public double ambientLossWatts(int bodyId) {
        Body b = body(bodyId);
        return b.exchange.heatLoss(b.kelvin, b.ambient);
    }

    /** Fluxo (W) pela ligacao: positivo sai de {@code fromId}, que deve ser uma das pontas. */
    public double linkFlowWatts(int linkId, int fromId) {
        Link l = requireLink(linkId);
        if (fromId != l.a && fromId != l.b) {
            throw new IllegalArgumentException("O no " + fromId + " nao pertence a ligacao " + linkId);
        }
        double other = reservoirs.containsKey(l.b) ? reservoirs.get(l.b).kelvin : bodies.get(l.b).kelvin;
        double flow = l.conductance * (bodies.get(l.a).kelvin - other);
        return fromId == l.a ? flow : -flow;
    }

    public ThermalClusterReport report(int bodyId) {
        rebuild();
        ThermalCluster c = body(bodyId).cluster;
        double min = Double.POSITIVE_INFINITY;
        double max = 0.0;
        for (double t : c.kelvin) {
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        return new ThermalClusterReport(c.bodies.length, c.inputWatts(), c.lossWatts(), min, max, c.settled());
    }

    // ---------- simulacao ----------

    /** Avanca {@code seconds} e retorna, em ordem cronologica, os limiares cruzados. */
    public List<ThermalEvent> advance(double seconds) {
        HeatTransferMath.requireNonNegative(seconds, "seconds");
        rebuild();
        List<ThermalEvent> events = new ArrayList<>(instant);
        instant.clear();
        if (seconds == 0.0) {
            return events;
        }
        // em regime, o que entra sai
        for (ThermalCluster c : settled) {
            double joules = c.inputWatts() * seconds;
            suppliedJoules += joules;
            lostJoules += joules;
        }
        for (var it = active.iterator(); it.hasNext();) {
            ThermalCluster c = it.next();
            suppliedJoules += c.inputWatts() * seconds;
            lostJoules += c.advance(now, seconds, events);
            if (c.settled()) {
                it.remove();
                settled.add(c);
            }
        }
        now += seconds;
        events.sort(Comparator.comparingDouble(ThermalEvent::timeSeconds));
        return events;
    }

    private void invalidateLink(Link l) {
        invalidate(bodies.get(l.a));
        if (bodies.containsKey(l.b)) {
            invalidate(bodies.get(l.b));
        }
    }

    private void invalidate(Body b) {
        ThermalCluster c = b.cluster;
        if (c != null) {
            active.remove(c);
            settled.remove(c);
            for (Body member : c.bodies) {
                member.cluster = null;
                dirty.add(member.id);
            }
        }
        dirty.add(b.id);
    }

    private void rebuild() {
        for (int id : dirty) {
            Body start = bodies.get(id);
            if (start.cluster == null) {
                build(start);
            }
        }
        dirty.clear();
    }

    private void build(Body start) {
        Map<Integer, Integer> index = new HashMap<>();
        List<Body> members = new ArrayList<>();
        Set<Integer> inner = new LinkedHashSet<>();
        Set<Integer> fixed = new LinkedHashSet<>();
        ArrayDeque<Body> open = new ArrayDeque<>(List.of(start));
        index.put(start.id, 0);
        members.add(start);
        while (!open.isEmpty()) {
            Body b = open.poll();
            for (int linkId : b.links) {
                Link l = links.get(linkId);
                if (reservoirs.containsKey(l.b)) {
                    fixed.add(linkId);
                    continue;
                }
                inner.add(linkId);
                int other = l.a == b.id ? l.b : l.a;
                if (!index.containsKey(other)) {
                    index.put(other, members.size());
                    members.add(bodies.get(other));
                    open.add(bodies.get(other));
                }
            }
        }
        double[] fixedG = new double[members.size()];
        double[] fixedGT = new double[members.size()];
        for (int linkId : fixed) {
            Link l = links.get(linkId);
            fixedG[index.get(l.a)] += l.conductance;
            fixedGT[index.get(l.a)] += l.conductance * reservoirs.get(l.b).kelvin;
        }
        int[] ea = new int[inner.size()];
        int[] eb = new int[inner.size()];
        double[] eg = new double[inner.size()];
        int k = 0;
        for (int linkId : inner) {
            Link l = links.get(linkId);
            ea[k] = index.get(l.a);
            eb[k] = index.get(l.b);
            eg[k++] = l.conductance;
        }
        ThermalCluster c = new ThermalCluster(members.toArray(new Body[0]), fixedG, fixedGT, ea, eb, eg);
        members.forEach(m -> m.cluster = c);
        (c.settled() ? settled : active).add(c);
        rebuilds++;
    }

    private static SurfaceExchange requireExchange(SurfaceExchange exchange) {
        if (exchange == null) {
            throw new IllegalArgumentException("exchange obrigatorio (use SurfaceExchange.ADIABATIC)");
        }
        return exchange;
    }

    private Body body(int id) {
        Body b = bodies.get(id);
        if (b == null) {
            throw new IllegalArgumentException("Corpo termico inexistente: " + id);
        }
        return b;
    }

    private Reservoir reservoir(int id) {
        Reservoir r = reservoirs.get(id);
        if (r == null) {
            throw new IllegalArgumentException("Reservatorio termico inexistente: " + id);
        }
        return r;
    }

    private Link requireLink(int id) {
        Link l = links.get(id);
        if (l == null) {
            throw new IllegalArgumentException("Ligacao termica inexistente: " + id);
        }
        return l;
    }
}
