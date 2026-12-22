package com.mechanica.fluid;

import com.mechanica.api.network.INetwork;
import com.mechanica.api.network.NetworkDomain;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reservatorios, juncoes e contornos ligados por tubos. Fluidos diferentes convivem na mesma rede, mas nunca se ligam.
 *
 * <p>Mudancas remontam so o agrupamento afetado; agrupamentos sem vazao param de ser calculados ate algo mudar. Um
 * contorno (lago, atmosfera) tem pressao fixa e nao une agrupamentos. Nao e thread-safe: usar so na thread de
 * simulacao do servidor.
 */
public final class FluidNetwork implements INetwork {
    private final int maxNodes;
    private final Map<Integer, FluidNode> nodes = new HashMap<>();
    private final Map<Integer, FluidPipe> pipes = new HashMap<>();
    private final Set<FluidCluster> active = new LinkedHashSet<>();
    private final Set<Integer> dirty = new LinkedHashSet<>();
    private int nextId = 1;
    private long version;
    private long rebuilds;
    private double boundaryKg;
    private double boundaryJoules;
    private long unconverged;

    /** @param maxNodes limite de nos (ver {@code ServerSettings.maxNetworkNodes}) */
    public FluidNetwork(int maxNodes) {
        if (maxNodes < 1) {
            throw new IllegalArgumentException("maxNodes deve ser >= 1: " + maxNodes);
        }
        this.maxNodes = maxNodes;
    }

    @Override
    public NetworkDomain domain() {
        return NetworkDomain.FLUID;
    }

    @Override
    public int nodeCount() {
        return nodes.size();
    }

    @Override
    public long topologyVersion() {
        return version;
    }

    /** Agrupamentos remontados ate agora (diagnostico). */
    public long rebuildCount() {
        return rebuilds;
    }

    /** Agrupamentos que ainda consomem processamento. */
    public int activeClusterCount() {
        rebuild();
        return active.size();
    }

    /** Passos em que o solver nao convergiu (diagnostico: deve ficar em zero). */
    public long unconvergedSteps() {
        return unconverged;
    }

    /** Massa liquida que entrou pelos contornos (kg; negativa = saiu). */
    public double boundaryMassKg() {
        return boundaryKg;
    }

    /** Energia termica m·c·T que entrou pelos contornos (J). */
    public double boundaryEnergyJoules() {
        return boundaryJoules;
    }

    // ---------- topologia ----------

    /** @param elevationMeters altura da base em relacao a uma referencia comum da rede (m) */
    public int addTank(FluidProperties fluid, TankSpec tank, double elevationMeters, FluidContents contents) {
        if (tank == null || contents == null) {
            throw new IllegalArgumentException("tank e contents obrigatorios");
        }
        FluidNode node = newNode(fluid, tank, elevationMeters, contents.kelvin());
        if (contents.massKg() > node.maxMass() * (1.0 + 1.0e-6)) {
            throw new IllegalArgumentException("Conteudo nao cabe: " + contents.massKg() + " > " + node.maxMass() + " kg");
        }
        node.mass = Math.min(contents.massKg(), node.maxMass());
        node.refreshPotential();
        return register(node);
    }

    public int addJunction(FluidProperties fluid, double elevationMeters, double maxPressurePa, double kelvin) {
        return addTank(fluid, TankSpec.junction(maxPressurePa), elevationMeters, new FluidContents(0.0, kelvin));
    }

    /** Fonte ou destino de tamanho ilimitado com pressao absoluta e temperatura fixas: lago, rio, atmosfera. */
    public int addBoundary(FluidProperties fluid, double elevationMeters, double pressurePa, double kelvin) {
        FluidChecks.positive(pressurePa, "pressurePa");
        FluidNode node = newNode(fluid, null, elevationMeters, kelvin);
        node.potential = node.potentialOf(pressurePa);
        return register(node);
    }

    private FluidNode newNode(FluidProperties fluid, TankSpec tank, double elevation, double kelvin) {
        if (fluid == null) {
            throw new IllegalArgumentException("fluid obrigatorio");
        }
        if (!Double.isFinite(elevation)) {
            throw new IllegalArgumentException("elevationMeters nao finita");
        }
        FluidChecks.positive(kelvin, "kelvin");
        if (nodes.size() >= maxNodes) {
            throw new IllegalStateException("Limite de nos da rede de fluidos atingido: " + maxNodes);
        }
        return new FluidNode(nextId, fluid, tank, elevation, kelvin);
    }

    private int register(FluidNode node) {
        nodes.put(node.id, node);
        nextId++;
        invalidate(node);
        version++;
        return node.id;
    }

    /** Remove o no e seus tubos. O conteudo deve ser retirado antes, se nao for para se perder. */
    public void removeNode(int nodeId) {
        FluidNode node = node(nodeId);
        for (int pipe : List.copyOf(node.pipes)) {
            disconnect(pipe);
        }
        invalidate(node);
        nodes.remove(nodeId);
        dirty.remove(nodeId);
        version++;
    }

    /** Liga dois nos de mesmo fluido; o sentido {@code from -> to} vale para bomba e valvula de retencao. */
    public int connect(int from, int to, PipeSpec spec) {
        FluidNode a = node(from);
        FluidNode b = node(to);
        if (spec == null) {
            throw new IllegalArgumentException("spec obrigatoria");
        }
        if (from == to || (a.fixed() && b.fixed())) {
            throw new IllegalArgumentException("Um tubo precisa de dois nos distintos, um deles reservatorio ou juncao");
        }
        if (!a.fluid.equals(b.fluid)) {
            throw new IllegalArgumentException("Fluidos diferentes nao se ligam");
        }
        if (spec.pump() != null && a.fluid.isGas()) {
            throw new IllegalArgumentException("Bomba so trabalha com liquido");
        }
        FluidPipe p = new FluidPipe(nextId++, a, b, spec);
        pipes.put(p.id, p);
        a.pipes.add(p.id);
        b.pipes.add(p.id);
        invalidate(p);
        version++;
        return p.id;
    }

    public void disconnect(int pipeId) {
        FluidPipe p = pipe(pipeId);
        invalidate(p);
        p.from.pipes.remove(pipeId);
        p.to.pipes.remove(pipeId);
        pipes.remove(pipeId);
        version++;
    }

    // ---------- comandos ----------

    /** Abertura da valvula do tubo, de 0 (fechada) a 1. */
    public void setOpening(int pipeId, double opening) {
        if (!(opening >= 0.0 && opening <= 1.0)) {
            throw new IllegalArgumentException("opening deve estar em [0, 1]: " + opening);
        }
        FluidPipe p = pipe(pipeId);
        if (p.opening != opening) {
            invalidate(p);
            p.opening = opening;
            p.massFlow = 0.0;
        }
    }

    /** Rotacao da bomba como fracao da nominal (0 = parada; o fluido ainda pode passar por ela). */
    public void setPumpSpeed(int pipeId, double fraction) {
        FluidChecks.nonNegative(fraction, "fraction");
        FluidPipe p = pipe(pipeId);
        if (p.spec.pump() == null) {
            throw new IllegalArgumentException("O tubo " + pipeId + " nao tem bomba");
        }
        if (p.pumpSpeed != fraction) {
            p.pumpSpeed = fraction;
            invalidate(p);
        }
    }

    /** Coloca fluido no reservatorio; retorna o que coube (kg). */
    public double insert(int nodeId, double kilograms, double kelvin) {
        FluidChecks.nonNegative(kilograms, "kilograms");
        FluidChecks.positive(kelvin, "kelvin");
        FluidNode node = tank(nodeId);
        double accepted = Math.max(0.0, Math.min(kilograms, node.maxMass() - node.mass));
        if (accepted > 0.0) {
            node.kelvin = (node.mass * node.kelvin + accepted * kelvin) / (node.mass + accepted);
            node.mass += accepted;
            node.refreshPotential();
            invalidate(node);
        }
        return accepted;
    }

    /** Retira fluido do reservatorio; retorna o que saiu (kg), na temperatura do no. */
    public double extract(int nodeId, double kilograms) {
        FluidChecks.nonNegative(kilograms, "kilograms");
        FluidNode node = tank(nodeId);
        double taken = Math.min(kilograms, node.mass);
        if (taken > 0.0) {
            node.mass -= taken;
            node.refreshPotential();
            invalidate(node);
        }
        return taken;
    }

    /** Aquece (ou esfria, se negativo) o conteudo. */
    public void addHeat(int nodeId, double joules) {
        FluidNode node = tank(nodeId);
        double capacity = heatCapacity(nodeId);
        double after = node.kelvin + joules / capacity;
        if (!(after > 0.0) || !Double.isFinite(after)) {
            throw new IllegalArgumentException("Calor invalido para o conteudo: " + joules + " J em " + capacity + " J/K");
        }
        node.kelvin = after;
        if (node.fluid.isGas()) {
            node.refreshPotential(); // a pressao do gas sobe com a temperatura
        }
        invalidate(node);
    }

    // ---------- leitura ----------

    public TankState state(int nodeId) {
        return node(nodeId).state();
    }

    public PipeState pipeState(int pipeId) {
        return pipe(pipeId).state();
    }

    public FluidContents contents(int nodeId) {
        FluidNode node = tank(nodeId);
        return new FluidContents(node.mass, node.kelvin);
    }

    /** Capacidade termica do conteudo, m·c (J/K). */
    public double heatCapacity(int nodeId) {
        FluidNode node = tank(nodeId);
        return node.mass * node.fluid.specificHeat();
    }

    // ---------- simulacao ----------

    public void advance(double seconds) {
        FluidChecks.nonNegative(seconds, "seconds");
        rebuild();
        if (seconds == 0.0) {
            return;
        }
        for (var it = active.iterator(); it.hasNext();) {
            FluidCluster c = it.next();
            c.advance(seconds);
            boundaryKg += c.boundaryKg;
            boundaryJoules += c.boundaryJoules;
            unconverged += c.unconverged;
            if (c.still()) {
                it.remove();
            }
        }
    }

    private void invalidate(FluidPipe p) {
        invalidate(p.from);
        invalidate(p.to);
    }

    private void invalidate(FluidNode node) {
        if (node.fixed()) {
            return; // contornos nao pertencem a agrupamentos
        }
        FluidCluster c = node.cluster;
        if (c != null) {
            active.remove(c);
            for (FluidNode member : c.nodes) {
                member.cluster = null;
                dirty.add(member.id);
            }
        }
        dirty.add(node.id);
    }

    private void rebuild() {
        for (int id : dirty) {
            FluidNode start = nodes.get(id);
            if (start.cluster == null) {
                build(start);
            }
        }
        dirty.clear();
    }

    private void build(FluidNode start) {
        Map<Integer, Integer> index = new HashMap<>();
        List<FluidNode> members = new ArrayList<>();
        Set<FluidPipe> open = new LinkedHashSet<>();
        ArrayDeque<FluidNode> queue = new ArrayDeque<>(List.of(start));
        index.put(start.id, 0);
        members.add(start);
        while (!queue.isEmpty()) {
            FluidNode node = queue.poll();
            for (int pipeId : node.pipes) {
                FluidPipe p = pipes.get(pipeId);
                if (p.closed()) {
                    continue;
                }
                open.add(p);
                FluidNode other = p.from == node ? p.to : p.from;
                if (!other.fixed() && index.putIfAbsent(other.id, members.size()) == null) {
                    members.add(other);
                    queue.add(other);
                }
            }
        }
        List<FluidPipe> list = new ArrayList<>(open);
        int[] from = list.stream().mapToInt(p -> index.getOrDefault(p.from.id, -1)).toArray();
        int[] to = list.stream().mapToInt(p -> index.getOrDefault(p.to.id, -1)).toArray();
        FluidCluster c = new FluidCluster(members, list, from, to);
        members.forEach(m -> m.cluster = c);
        if (!c.still()) {
            active.add(c);
        }
        rebuilds++;
    }

    private FluidNode node(int id) {
        FluidNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("No de fluido inexistente: " + id);
        }
        return node;
    }

    private FluidNode tank(int id) {
        FluidNode node = node(id);
        if (node.fixed()) {
            throw new IllegalArgumentException("O no " + id + " e um contorno, nao um reservatorio");
        }
        return node;
    }

    private FluidPipe pipe(int id) {
        FluidPipe p = pipes.get(id);
        if (p == null) {
            throw new IllegalArgumentException("Tubo inexistente: " + id);
        }
        return p;
    }
}
