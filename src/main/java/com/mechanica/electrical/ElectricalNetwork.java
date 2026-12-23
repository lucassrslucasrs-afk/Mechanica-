package com.mechanica.electrical;

import com.mechanica.api.network.INetwork;
import com.mechanica.api.network.NetworkDomain;
import com.mechanica.physics.electrical.SourceModel;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Rede eletrica em corrente continua: nos (juncoes com fonte e/ou carga) ligados por cabos com resistencia
 * e corrente maxima. Cabos podem ser abertos (interruptores). Cada agrupamento conectado por cabos fechados
 * e resolvido por analise nodal ({@link ElectricalCluster}).
 *
 * <p>Como na rede mecanica, mudancas marcam so os nos afetados como "sujos" e {@link #solve()} recalcula apenas
 * os agrupamentos que os contem; os demais mantem o resultado em cache. Alterar fonte/carga nao muda a
 * topologia ({@link #topologyVersion()}). Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class ElectricalNetwork implements INetwork {
    private static final class Edge {
        final int a;
        final int b;
        final CableSpec spec;
        boolean closed = true;

        Edge(int a, int b, CableSpec spec) {
            this.a = a;
            this.b = b;
            this.spec = spec;
        }

        int other(int from) {
            return from == a ? b : a;
        }
    }

    private static final class Node {
        ElectricalNodeSpec spec;
        final Map<Integer, Edge> edges = new TreeMap<>();

        Node(ElectricalNodeSpec spec) {
            this.spec = spec;
        }
    }

    private final int maxNodes;
    private final Map<Integer, Node> nodes = new TreeMap<>();
    private final Map<Integer, NodeElectricalState> nodeStates = new HashMap<>();
    private final Map<Integer, ClusterReport> reports = new HashMap<>();
    private final Map<Long, CableState> cableStates = new HashMap<>();
    private final Set<Integer> dirty = new TreeSet<>();
    private int nextId = 1;
    private long topologyVersion;
    private long clusterSolves;

    public ElectricalNetwork(int maxNodes) {
        if (maxNodes < 1) {
            throw new IllegalArgumentException("maxNodes deve ser >= 1");
        }
        this.maxNodes = maxNodes;
    }

    @Override
    public NetworkDomain domain() {
        return NetworkDomain.ELECTRICAL;
    }

    @Override
    public int nodeCount() {
        return nodes.size();
    }

    @Override
    public long topologyVersion() {
        return topologyVersion;
    }

    /** Numero acumulado de agrupamentos resolvidos (diagnostico de desempenho). */
    public long clusterSolveCount() {
        return clusterSolves;
    }

    // ---- topologia ----
    public int addNode(ElectricalNodeSpec spec) {
        if (spec == null) {
            throw new IllegalArgumentException("spec obrigatoria");
        }
        if (nodes.size() >= maxNodes) {
            throw new IllegalStateException("Limite de nos da rede atingido: " + maxNodes);
        }
        int id = nextId++;
        nodes.put(id, new Node(spec));
        dirty.add(id);
        topologyVersion++;
        return id;
    }

    public void removeNode(int id) {
        Node n = require(id);
        for (Edge e : new ArrayList<>(n.edges.values())) {
            int other = e.other(id);
            nodes.get(other).edges.remove(id);
            cableStates.remove(key(e.a, e.b));
            dirty.add(other);
        }
        nodes.remove(id);
        nodeStates.remove(id);
        reports.remove(id);
        dirty.remove(id);
        topologyVersion++;
    }

    /** Liga {@code a} a {@code b} com um cabo. A corrente de {@link #cableState} e positiva de a para b. */
    public void connect(int a, int b, CableSpec cable) {
        if (a == b) {
            throw new IllegalArgumentException("Um no nao pode se ligar a si mesmo");
        }
        if (cable == null) {
            throw new IllegalArgumentException("cable obrigatorio");
        }
        Node na = require(a);
        Node nb = require(b);
        if (na.edges.containsKey(b)) {
            throw new IllegalArgumentException("Ja existe cabo entre " + a + " e " + b);
        }
        Edge e = new Edge(a, b, cable);
        na.edges.put(b, e);
        nb.edges.put(a, e);
        dirty.add(a);
        dirty.add(b);
        topologyVersion++;
    }

    public void disconnect(int a, int b) {
        Node na = require(a);
        Node nb = require(b);
        if (na.edges.remove(b) == null) {
            throw new IllegalArgumentException("Nao existe cabo entre " + a + " e " + b);
        }
        nb.edges.remove(a);
        cableStates.remove(key(a, b));
        dirty.add(a);
        dirty.add(b);
        topologyVersion++;
    }

    /** Verdadeiro se ha um cabo direto entre os dois, aberto ou fechado. */
    public boolean linked(int a, int b) {
        return require(a).edges.containsKey(b);
    }

    /** Abre ou fecha um cabo (interruptor). */
    public void setClosed(int a, int b, boolean closed) {
        Edge e = require(a).edges.get(b);
        if (e == null) {
            throw new IllegalArgumentException("Nao existe cabo entre " + a + " e " + b);
        }
        require(b);
        if (e.closed != closed) {
            e.closed = closed;
            dirty.add(a);
            dirty.add(b);
            topologyVersion++;
        }
    }

    // ---- parametros (nao alteram a topologia) ----
    public void setSource(int id, SourceModel source) {
        Node n = require(id);
        n.spec = n.spec.withSource(source);
        dirty.add(id);
    }

    public void setLoad(int id, ElectricalLoad load) {
        Node n = require(id);
        n.spec = n.spec.withLoad(load);
        dirty.add(id);
    }

    // ---- solucao ----
    /** Recalcula so os agrupamentos afetados. Retorna quantos foram resolvidos. */
    public int solve() {
        if (dirty.isEmpty()) {
            return 0;
        }
        Set<Integer> done = new HashSet<>();
        int solved = 0;
        for (int seed : new ArrayList<>(dirty)) {
            if (!nodes.containsKey(seed) || done.contains(seed)) {
                continue;
            }
            done.addAll(solveCluster(seed));
            solved++;
        }
        dirty.clear();
        clusterSolves += solved;
        return solved;
    }

    public NodeElectricalState state(int id) {
        require(id);
        checkClean(id);
        return nodeStates.get(id);
    }

    /** Ultimo estado calculado, mesmo com alteracoes pendentes; sem tensao se o no ainda nao foi resolvido. */
    public NodeElectricalState lastState(int id) {
        require(id);
        return nodeStates.getOrDefault(id, NodeElectricalState.dead(0.0));
    }

    /** Ultima corrente calculada (A), sem sinal, mesmo com alteracoes pendentes. */
    public double lastCurrent(int a, int b) {
        CableState s = cableStates.get(key(a, b));
        return s == null ? 0.0 : Math.abs(s.currentAmperes());
    }

    /** Balanco do agrupamento ao qual o no pertence. */
    public ClusterReport report(int id) {
        require(id);
        checkClean(id);
        return reports.get(id);
    }

    public CableState cableState(int a, int b) {
        Edge e = require(a).edges.get(b);
        if (e == null) {
            throw new IllegalArgumentException("Nao existe cabo entre " + a + " e " + b);
        }
        checkClean(a);
        checkClean(b);
        CableState s = cableStates.get(key(a, b));
        if (s == null) {
            return CableState.IDLE;
        }
        // o estado e guardado com o sinal de (e.a -> e.b); devolve no sentido pedido
        return e.a == a ? s : new CableState(-s.currentAmperes(), s.lossWatts(), s.loadingFraction(), s.overloaded());
    }

    private void checkClean(int id) {
        if (dirty.contains(id)) {
            throw new IllegalStateException("No " + id + " com alteracoes pendentes: chame solve()");
        }
    }

    private List<Integer> solveCluster(int seed) {
        List<Integer> ids = new ArrayList<>();
        Map<Integer, Integer> index = new HashMap<>();
        Map<Long, Edge> closedEdges = new LinkedHashMap<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(seed);
        index.put(seed, 0);
        ids.add(seed);
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            for (Edge e : nodes.get(cur).edges.values()) {
                if (!e.closed) {
                    cableStates.put(key(e.a, e.b), CableState.IDLE);
                    continue;
                }
                closedEdges.putIfAbsent(key(e.a, e.b), e);
                int nb = e.other(cur);
                if (!index.containsKey(nb)) {
                    index.put(nb, ids.size());
                    ids.add(nb);
                    queue.add(nb);
                }
            }
        }
        int size = ids.size();
        ElectricalNodeSpec[] specs = new ElectricalNodeSpec[size];
        for (int i = 0; i < size; i++) {
            specs[i] = nodes.get(ids.get(i)).spec;
        }
        List<Edge> edgeList = new ArrayList<>(closedEdges.values());
        int[] ea = new int[edgeList.size()];
        int[] eb = new int[edgeList.size()];
        double[] r = new double[edgeList.size()];
        double[] imax = new double[edgeList.size()];
        for (int k = 0; k < edgeList.size(); k++) {
            Edge e = edgeList.get(k);
            ea[k] = index.get(e.a);
            eb[k] = index.get(e.b);
            r[k] = e.spec.resistanceOhms();
            imax[k] = e.spec.maxCurrentAmperes();
        }
        ElectricalCluster.Result res = new ElectricalCluster(ids, specs, ea, eb, r, imax).solve();
        for (int i = 0; i < size; i++) {
            nodeStates.put(ids.get(i), res.nodes()[i]);
            reports.put(ids.get(i), res.report());
        }
        for (int k = 0; k < edgeList.size(); k++) {
            Edge e = edgeList.get(k);
            cableStates.put(key(e.a, e.b), res.cables()[k]);
        }
        return ids;
    }

    private static long key(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return ((long) lo << 32) | (hi & 0xffffffffL);
    }

    private Node require(int id) {
        Node n = nodes.get(id);
        if (n == null) {
            throw new IllegalArgumentException("No inexistente: " + id);
        }
        return n;
    }
}
