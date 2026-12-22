package com.mechanica.mechanical;

import com.mechanica.api.network.INetwork;
import com.mechanica.api.network.NetworkDomain;
import com.mechanica.physics.power.LoadProfile;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Rede mecanica: grafo de nos ligados por relacoes de velocidade {@code omega_b = ratio x omega_a}.
 *
 * <p>Ligacoes desengatadas (embreagens) nao transmitem. Cada agrupamento conectado por ligacoes engatadas
 * e resolvido em regime permanente por {@link ClusterSolver}. Mudancas marcam apenas os nos afetados como
 * "sujos": {@link #solve()} recalcula SO os agrupamentos que contem nos sujos; os demais mantem o resultado
 * em cache. A topologia so muda com adicao/remocao de nos e ligacoes e com engate/desengate
 * ({@link #topologyVersion()}); mudar parametros de fonte/carga nao altera a topologia.
 *
 * <p>Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class MechanicalNetwork implements INetwork {
    private static final double CONFLICT_TOLERANCE = 1.0e-9;

    private static final class Edge {
        final int a;
        final int b;
        final double ratio; // omega_b / omega_a
        final double efficiency;
        boolean engaged = true;

        Edge(int a, int b, double ratio, double efficiency) {
            this.a = a;
            this.b = b;
            this.ratio = ratio;
            this.efficiency = efficiency;
        }

        /** Fator de velocidade ao ir de {@code from} para o outro extremo. */
        double factorFrom(int from) {
            return from == a ? ratio : 1.0 / ratio;
        }

        int other(int from) {
            return from == a ? b : a;
        }
    }

    private static final class Node {
        NodeSpec spec;
        double omega; // velocidade dinamica atual do eixo
        final Map<Integer, Edge> edges = new TreeMap<>();

        Node(NodeSpec spec) {
            this.spec = spec;
        }
    }

    private final int maxNodes;
    private final Map<Integer, Node> nodes = new TreeMap<>();
    private final Map<Integer, NodeState> results = new HashMap<>();
    private final Map<Integer, ClusterModel> modelOf = new HashMap<>();
    private final Set<ClusterModel> active = new LinkedHashSet<>();
    private final Set<Integer> dirty = new TreeSet<>();
    private int nextId = 1;
    private long topologyVersion;
    private long clusterSolves;
    private long dynamicSteps;

    public MechanicalNetwork(int maxNodes) {
        if (maxNodes < 1) {
            throw new IllegalArgumentException("maxNodes deve ser >= 1");
        }
        this.maxNodes = maxNodes;
    }

    // ---- INetwork ----
    @Override
    public NetworkDomain domain() {
        return NetworkDomain.MECHANICAL;
    }

    @Override
    public int nodeCount() {
        return nodes.size();
    }

    @Override
    public long topologyVersion() {
        return topologyVersion;
    }

    /** Numero acumulado de agrupamentos reconstruidos/resolvidos (diagnostico de desempenho). */
    public long clusterSolveCount() {
        return clusterSolves;
    }

    /** Numero acumulado de passos dinamicos de agrupamentos (agrupamentos em regime nao contam). */
    public long clusterStepCount() {
        return dynamicSteps;
    }

    /** Energia cinetica de rotacao total da rede, 1/2 sum J omega² (J). */
    public double totalKineticEnergy() {
        double e = 0.0;
        for (Node n : nodes.values()) {
            e += 0.5 * n.spec.inertiaKgM2() * n.omega * n.omega;
        }
        return e;
    }

    // ---- topologia ----
    public int addNode(NodeSpec spec) {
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
            dirty.add(other);
        }
        ClusterModel old = modelOf.remove(id);
        if (old != null) {
            active.remove(old);
        }
        nodes.remove(id);
        results.remove(id);
        dirty.remove(id);
        topologyVersion++;
    }

    /** Liga {@code a} a {@code b} com {@code omega_b = ratio x omega_a}, sem perdas. */
    public void connect(int a, int b, double ratio) {
        connect(a, b, ratio, 1.0);
    }

    /** Como {@link #connect(int, int, double)} com eficiencia da transmissao em (0, 1]. */
    public void connect(int a, int b, double ratio, double efficiency) {
        if (!(efficiency > 0.0 && efficiency <= 1.0)) {
            throw new IllegalArgumentException("efficiency fora de (0, 1]: " + efficiency);
        }
        if (a == b) {
            throw new IllegalArgumentException("Um no nao pode se ligar a si mesmo");
        }
        if (!Double.isFinite(ratio) || ratio == 0.0) {
            throw new IllegalArgumentException("ratio deve ser finito e diferente de zero: " + ratio);
        }
        Node na = require(a);
        Node nb = require(b);
        if (na.edges.containsKey(b)) {
            throw new IllegalArgumentException("Ja existe ligacao entre " + a + " e " + b);
        }
        Edge e = new Edge(a, b, ratio, efficiency);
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
            throw new IllegalArgumentException("Nao existe ligacao entre " + a + " e " + b);
        }
        nb.edges.remove(a);
        dirty.add(a);
        dirty.add(b);
        topologyVersion++;
    }

    /** Engata ou desengata (embreagem) uma ligacao existente. */
    public void setEngaged(int a, int b, boolean engaged) {
        Edge e = require(a).edges.get(b);
        if (e == null) {
            throw new IllegalArgumentException("Nao existe ligacao entre " + a + " e " + b);
        }
        require(b);
        if (e.engaged != engaged) {
            e.engaged = engaged;
            dirty.add(a);
            dirty.add(b);
            topologyVersion++;
        }
    }

    // ---- parametros (nao alteram a topologia) ----
    public void setInputPower(int id, double watts) {
        Node n = require(id);
        n.spec = n.spec.withInputPower(watts);
        dirty.add(id);
    }

    /** Define a velocidade angular dinamica de um no (condicao inicial); o agrupamento e reprojetado. */
    public void setSpeed(int id, double omega) {
        if (!Double.isFinite(omega)) {
            throw new IllegalArgumentException("omega nao finito: " + omega);
        }
        require(id).omega = omega;
        dirty.add(id);
    }

    public void setFriction(int id, Friction friction) {
        Node n = require(id);
        n.spec = n.spec.withFriction(friction);
        dirty.add(id);
    }

    public void setInertia(int id, double inertiaKgM2) {
        Node n = require(id);
        n.spec = n.spec.withInertia(inertiaKgM2);
        dirty.add(id);
    }

    public void setLoad(int id, LoadProfile load) {
        Node n = require(id);
        n.spec = n.spec.withLoad(load);
        dirty.add(id);
    }

    // ---- solucao ----
    /**
     * Solucao QUASE-ESTATICA: recalcula somente os agrupamentos afetados e os leva instantaneamente ao regime
     * permanente (ignora a inercia). Retorna quantos foram resolvidos.
     */
    public int solve() {
        return rebuildDirty(true);
    }

    /**
     * Passo DINAMICO de {@code dtSeconds}: reconstroi os agrupamentos afetados (conservando o momento angular
     * ao juntar/separar) e integra apenas os que ainda nao estao em regime. Retorna quantos agrupamentos
     * foram integrados (0 se tudo esta em regime).
     */
    public int advance(double dtSeconds) {
        if (!(dtSeconds >= 0.0) || !Double.isFinite(dtSeconds)) {
            throw new IllegalArgumentException("dtSeconds invalido: " + dtSeconds);
        }
        rebuildDirty(false);
        int stepped = 0;
        for (ClusterModel m : new ArrayList<>(active)) {
            if (m.advance(dtSeconds)) {
                publish(m);
            }
            stepped++;
            if (m.settled) {
                active.remove(m);
            }
        }
        dynamicSteps += stepped;
        return stepped;
    }

    /** Estado do no apos {@link #solve()}/{@link #advance(double)}. Falha se houver alteracoes pendentes nele. */
    public NodeState state(int id) {
        require(id);
        if (dirty.contains(id)) {
            throw new IllegalStateException("No " + id + " com alteracoes pendentes: chame solve() ou advance()");
        }
        return results.get(id);
    }

    private int rebuildDirty(boolean settleToSteady) {
        if (dirty.isEmpty()) {
            return 0;
        }
        Set<Integer> done = new HashSet<>();
        int rebuilt = 0;
        for (int seed : new ArrayList<>(dirty)) {
            if (!nodes.containsKey(seed) || done.contains(seed)) {
                continue;
            }
            ClusterModel m = buildCluster(seed, settleToSteady);
            for (int id : m.ids) {
                ClusterModel old = modelOf.put(id, m);
                if (old != null) {
                    active.remove(old);
                }
            }
            publish(m);
            if (!m.settled) {
                active.add(m);
            }
            done.addAll(m.ids);
            rebuilt++;
        }
        dirty.clear();
        clusterSolves += rebuilt;
        return rebuilt;
    }

    private void publish(ClusterModel m) {
        NodeState[] states = m.states();
        for (int i = 0; i < m.n; i++) {
            int id = m.ids.get(i);
            results.put(id, states[i]);
            nodes.get(id).omega = states[i].omega();
        }
    }

    private ClusterModel buildCluster(int seed, boolean settleToSteady) {
        List<Integer> ids = new ArrayList<>();
        Map<Integer, Integer> index = new HashMap<>();
        List<Double> rhoList = new ArrayList<>();
        List<Integer> parentList = new ArrayList<>();
        List<Double> etaList = new ArrayList<>();
        boolean conflict = false;

        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(seed);
        index.put(seed, 0);
        ids.add(seed);
        rhoList.add(1.0);
        parentList.add(-1);
        etaList.add(1.0);
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            int curIdx = index.get(cur);
            double rhoCur = rhoList.get(curIdx);
            for (Edge e : nodes.get(cur).edges.values()) {
                if (!e.engaged) {
                    continue;
                }
                int nb = e.other(cur);
                double rhoNb = rhoCur * e.factorFrom(cur);
                Integer idx = index.get(nb);
                if (idx == null) {
                    index.put(nb, ids.size());
                    ids.add(nb);
                    rhoList.add(rhoNb);
                    parentList.add(curIdx);
                    etaList.add(e.efficiency);
                    queue.add(nb);
                } else {
                    double known = rhoList.get(idx);
                    double scale = Math.max(Math.abs(known), Math.abs(rhoNb));
                    if (Math.abs(known - rhoNb) > CONFLICT_TOLERANCE * scale) {
                        conflict = true;
                    }
                }
            }
        }
        int size = ids.size();
        double[] rho = new double[size];
        int[] parent = new int[size];
        double[] eta = new double[size];
        NodeSpec[] specs = new NodeSpec[size];
        double[] nodeOmega = new double[size];
        for (int i = 0; i < size; i++) {
            rho[i] = rhoList.get(i);
            parent[i] = parentList.get(i);
            eta[i] = etaList.get(i);
            Node node = nodes.get(ids.get(i));
            specs[i] = node.spec;
            nodeOmega[i] = node.omega;
        }
        ClusterModel m = new ClusterModel(ids, rho, parent, eta, specs, conflict);
        if (conflict) {
            m.omegaRef = 0.0;
            m.settled = true;
        } else if (settleToSteady || m.jEff <= 0.0) {
            m.settleToSteady();
        } else {
            m.omegaRef = ClusterModel.projectOmega(rho, specs, nodeOmega, m.jEff);
        }
        return m;
    }

    private Node require(int id) {
        Node n = nodes.get(id);
        if (n == null) {
            throw new IllegalArgumentException("No inexistente: " + id);
        }
        return n;
    }
}
