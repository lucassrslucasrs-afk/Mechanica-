package com.mechanica.mechanical;

import com.mechanica.api.network.INetwork;
import com.mechanica.api.network.NetworkDomain;
import com.mechanica.physics.power.LoadProfile;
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
 * e resolvido em regime permanente por {@link ClusterModel}. Mudancas marcam apenas os nos afetados como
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
        final Map<Integer, Edge> edges = new TreeMap<>();
        /** Agrupamento que calculou este no e a posicao dele la; nulo ate a primeira solucao. */
        ClusterModel model;
        int index;
        /** Velocidade imposta de fora, a valer na proxima solucao; NaN = nenhuma. */
        double imposed = Double.NaN;

        Node(NodeSpec spec) {
            this.spec = spec;
        }

        /** Velocidade atual do eixo (rad/s). */
        double omega() {
            return !Double.isNaN(imposed) ? imposed : model == null ? 0.0 : model.omega(index);
        }
    }

    private final int maxNodes;
    private final Map<Integer, Node> nodes = new HashMap<>();
    private final Set<ClusterModel> active = new LinkedHashSet<>();
    /** Nos com ligacoes mudadas: o agrupamento e redescoberto. */
    private final Set<Integer> dirty = new TreeSet<>();
    /** Nos so com valores mudados (carga, potencia): a forma do agrupamento e reaproveitada. */
    private final Set<Integer> retuned = new TreeSet<>();
    private int nextId = 1;
    private long topologyVersion;
    private long clusterSolves;
    private long dynamicSteps;
    /** Nulo = so o atrito para os eixos. */
    private IdleBrake idleBrake;

    public MechanicalNetwork(int maxNodes) {
        if (maxNodes < 1) {
            throw new IllegalArgumentException("maxNodes deve ser >= 1");
        }
        this.maxNodes = maxNodes;
    }

    /** Agrupamentos sem nenhuma fonte com potencia passam a frear sozinhos. */
    public void setIdleBrake(IdleBrake brake) {
        idleBrake = brake;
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
            e += 0.5 * n.spec.inertiaKgM2() * n.omega() * n.omega();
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
        if (n.model != null) {
            active.remove(n.model);
        }
        nodes.remove(id);
        dirty.remove(id);
        retuned.remove(id);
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

    /** Nos ligados e engatados a este: a velocidade deste dividida pela de cada um. */
    public Map<Integer, Double> speedRatios(int id) {
        Map<Integer, Double> out = new TreeMap<>();
        for (Edge e : require(id).edges.values()) {
            if (e.engaged) {
                out.put(e.other(id), e.factorFrom(e.other(id)));
            }
        }
        return out;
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
        retuned.add(id);
    }

    /** Define a velocidade angular dinamica de um no (condicao inicial); o agrupamento e reprojetado. */
    public void setSpeed(int id, double omega) {
        if (!Double.isFinite(omega)) {
            throw new IllegalArgumentException("omega nao finito: " + omega);
        }
        require(id).imposed = omega;
        dirty.add(id);
    }

    public void setFriction(int id, Friction friction) {
        Node n = require(id);
        n.spec = n.spec.withFriction(friction);
        retuned.add(id);
    }

    public void setInertia(int id, double inertiaKgM2) {
        Node n = require(id);
        n.spec = n.spec.withInertia(inertiaKgM2);
        retuned.add(id);
    }

    public void setLoad(int id, LoadProfile load) {
        Node n = require(id);
        n.spec = n.spec.withLoad(load);
        retuned.add(id);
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
            m.advance(dtSeconds);
            if (idleBrake != null) {
                m.brake(idleBrake, dtSeconds);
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
        Node n = require(id);
        if (dirty.contains(id) || retuned.contains(id)) {
            throw new IllegalStateException("No " + id + " com alteracoes pendentes: chame solve() ou advance()");
        }
        return n.model == null ? null : n.model.state(n.index);
    }

    /** Ultimo estado publicado, mesmo com alteracoes pendentes; em repouso se o no ainda nao foi resolvido. */
    public NodeState lastState(int id) {
        Node n = require(id);
        return n.model == null ? NodeState.atRest(ClusterStatus.IDLE) : n.model.state(n.index);
    }

    public int maxNodes() {
        return maxNodes;
    }

    private int rebuildDirty(boolean settleToSteady) {
        if (dirty.isEmpty() && retuned.isEmpty()) {
            return 0;
        }
        Set<ClusterModel> fresh = new HashSet<>();
        for (int seed : dirty) {
            if (!fresh.contains(nodes.get(seed).model)) {
                fresh.add(install(explore(seed), settleToSteady));
            }
        }
        for (int seed : retuned) {
            // se uma ligacao mudou, o agrupamento ja foi refeito acima, com os valores novos
            if (!fresh.contains(nodes.get(seed).model)) {
                fresh.add(install(nodes.get(seed).model.shape, settleToSteady));
            }
        }
        dirty.clear();
        retuned.clear();
        clusterSolves += fresh.size();
        return fresh.size();
    }

    /** Monta o modelo com os valores atuais dos nos, conservando o momento angular, e o poe no lugar dos anteriores. */
    private ClusterModel install(ClusterTopology shape, boolean settleToSteady) {
        int size = shape.size();
        Node[] members = new Node[size];
        NodeSpec[] specs = new NodeSpec[size];
        double[] omega = new double[size];
        double idle = 0.0;
        for (int i = 0; i < size; i++) {
            Node node = nodes.get(shape.ids[i]);
            members[i] = node;
            specs[i] = node.spec;
            omega[i] = node.omega();
            idle = node.model == null ? idle : Math.max(idle, node.model.idleSeconds);
        }
        ClusterModel m = new ClusterModel(shape, specs);
        m.idleSeconds = m.powered() ? 0.0 : idle;
        if (shape.conflict) {
            m.jam();
        } else if (settleToSteady || m.jEff <= 0.0) {
            m.settleToSteady();
        } else {
            m.start(ClusterModel.projectOmega(shape.rho, specs, omega, m.jEff));
        }
        ClusterModel last = null;
        for (int i = 0; i < size; i++) {
            Node node = members[i];
            if (node.model != null && node.model != last) {
                last = node.model;
                active.remove(last);
            }
            node.model = m;
            node.index = i;
            node.imposed = Double.NaN;
        }
        if (!m.settled) {
            active.add(m);
        }
        return m;
    }

    /** Percorre as ligacoes engatadas a partir de um no. */
    private ClusterTopology explore(int seed) {
        List<Integer> ids = new ArrayList<>();
        Map<Integer, Integer> index = new HashMap<>();
        List<Double> rho = new ArrayList<>();
        List<Integer> parent = new ArrayList<>();
        List<Double> eta = new ArrayList<>();
        boolean conflict = false;
        index.put(seed, 0);
        ids.add(seed);
        rho.add(1.0);
        parent.add(-1);
        eta.add(1.0);
        for (int cur = 0; cur < ids.size(); cur++) { // em largura: o pai sempre vem antes
            int id = ids.get(cur);
            double rhoCur = rho.get(cur);
            for (Edge e : nodes.get(id).edges.values()) {
                if (!e.engaged) {
                    continue;
                }
                int nb = e.other(id);
                double rhoNb = rhoCur * e.factorFrom(id);
                Integer idx = index.get(nb);
                if (idx == null) {
                    index.put(nb, ids.size());
                    ids.add(nb);
                    rho.add(rhoNb);
                    parent.add(cur);
                    eta.add(e.efficiency);
                } else {
                    double known = rho.get(idx);
                    double scale = Math.max(Math.abs(known), Math.abs(rhoNb));
                    conflict |= Math.abs(known - rhoNb) > CONFLICT_TOLERANCE * scale;
                }
            }
        }
        return new ClusterTopology(ids.stream().mapToInt(Integer::intValue).toArray(), rho.stream().mapToDouble(Double::doubleValue).toArray(),
                parent.stream().mapToInt(Integer::intValue).toArray(), eta.stream().mapToDouble(Double::doubleValue).toArray(), conflict);
    }

    private Node require(int id) {
        Node n = nodes.get(id);
        if (n == null) {
            throw new IllegalArgumentException("No inexistente: " + id);
        }
        return n;
    }
}
