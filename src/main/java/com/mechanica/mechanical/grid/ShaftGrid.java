package com.mechanica.mechanical.grid;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.ClusterStatus;
import com.mechanica.mechanical.IdleBrake;
import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.NodeState;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Rede mecanica de um mundo. Blocos vizinhos se ligam sozinhos quando os dois tem uma ponta de eixo na face em que se
 * encostam, e engrenagens quando os dentes se tocam ({@link Cog}). Correias ligam blocos distantes. A rotacao de cada no e medida em torno do sentido positivo do eixo, entao blocos em linha giram iguais.
 */
public final class ShaftGrid {
    /**
     * @param ends pontas do bloco e como cada uma se liga a ele
     * @param cog dentes em volta do bloco, ou nulo
     */
    private record Entry(int node, Map<Face, Transmission> ends, Cog cog) {}

    private final MechanicalNetwork network;
    private final Map<GridPos, Entry> entries = new HashMap<>();
    private final Map<Integer, GridPos> positions = new HashMap<>();

    public ShaftGrid(int maxNodes) {
        network = new MechanicalNetwork(maxNodes);
        network.setIdleBrake(IdleBrake.STANDARD);
    }

    /**
     * Poe um bloco na rede; se ja havia um ali, troca.
     *
     * @param ends faces com ponta de eixo
     * @return falso se a rede esta no limite de nos
     */
    public boolean add(GridPos pos, NodeSpec spec, Set<Face> ends) {
        return add(pos, spec, ends, Map.of());
    }

    /** @param transmissions pontas que nao sao rigidas */
    public boolean add(GridPos pos, NodeSpec spec, Set<Face> ends, Map<Face, Transmission> transmissions) {
        return add(pos, spec, ends, transmissions, null);
    }

    /** @param cog dentes em volta do bloco, ou nulo */
    public boolean add(GridPos pos, NodeSpec spec, Set<Face> ends, Map<Face, Transmission> transmissions, Cog cog) {
        remove(pos);
        if (network.nodeCount() >= network.maxNodes()) {
            return false;
        }
        Entry e = new Entry(network.addNode(spec), new EnumMap<>(Face.class), cog);
        entries.put(pos, e);
        positions.put(e.node, pos);
        for (Face f : ends) {
            e.ends.put(f, transmissions.getOrDefault(f, Transmission.DIRECT));
            link(pos, e, f);
        }
        if (cog != null) {
            for (Cog.Contact c : cog.contacts(pos)) {
                Entry other = entries.get(c.pos());
                if (other != null && other.cog != null && other.cog.size() == c.size() && other.cog.axis() == cog.axis()) {
                    network.connect(e.node, other.node, cog.ratioTo(other.cog), Cog.EFFICIENCY);
                }
            }
        }
        return true;
    }

    /**
     * Passa uma correia ou barra entre dois blocos da rede. Ela some quando um deles sai.
     *
     * @param ratio rotacao do segundo dividida pela do primeiro
     * @return falso se um deles nao esta na rede
     */
    public boolean connectBelt(GridPos a, GridPos b, double ratio, double efficiency) {
        Entry one = entries.get(a);
        Entry two = entries.get(b);
        if (one == null || two == null) {
            return false;
        }
        if (!network.speedRatios(one.node).containsKey(two.node)) {
            network.connect(one.node, two.node, ratio, efficiency);
        }
        return true;
    }

    public void disconnectBelt(GridPos a, GridPos b) {
        Entry one = entries.get(a);
        Entry two = entries.get(b);
        if (one != null && two != null && network.speedRatios(one.node).containsKey(two.node)) {
            network.disconnect(one.node, two.node);
        }
    }

    /** Blocos que giram presos a este: a velocidade deste dividida pela de cada um. */
    public Map<GridPos, Double> speedRatios(GridPos pos) {
        Entry e = entries.get(pos);
        Map<GridPos, Double> out = new HashMap<>();
        if (e != null) {
            network.speedRatios(e.node).forEach((node, ratio) -> out.put(positions.get(node), ratio));
        }
        return out;
    }

    /** Liga a ponta ao vizinho, se ele tiver uma ponta encostada nela. */
    private void link(GridPos pos, Entry e, Face f) {
        Entry other = neighbor(pos, f);
        if (other != null) {
            Transmission mine = e.ends.get(f);
            Transmission theirs = other.ends.get(f.opposite());
            network.connect(e.node, other.node, mine.ratio() / theirs.ratio(), mine.efficiency() * theirs.efficiency());
            network.setEngaged(e.node, other.node, mine.engaged() && theirs.engaged());
        }
    }

    private Entry neighbor(GridPos pos, Face f) {
        Entry other = entries.get(pos.relative(f));
        return other != null && other.ends.containsKey(f.opposite()) ? other : null;
    }

    /** Muda uma ponta com a rede em movimento. As rotacoes se ajustam conservando o momento angular. */
    public void setTransmission(GridPos pos, Face end, Transmission t) {
        Entry e = require(pos);
        if (!e.ends.containsKey(end)) {
            throw new IllegalArgumentException("Bloco em " + pos + " sem ponta em " + end);
        }
        if (t.equals(e.ends.put(end, t))) {
            return;
        }
        Entry other = neighbor(pos, end);
        if (other != null) {
            network.disconnect(e.node, other.node);
            link(pos, e, end);
        }
    }

    public void remove(GridPos pos) {
        Entry e = entries.remove(pos);
        if (e != null) {
            network.removeNode(e.node);
            positions.remove(e.node);
        }
    }

    public boolean contains(GridPos pos) {
        return entries.containsKey(pos);
    }

    public int size() {
        return entries.size();
    }

    /** Potencia de entrada de um motor (W). Mudar so quando o valor muda: cada troca refaz a conta da rede. */
    public void setInputPower(GridPos pos, double watts) {
        network.setInputPower(require(pos).node, watts);
    }

    /** Carga de uma maquina; nulo = nenhuma. */
    public void setLoad(GridPos pos, LoadProfile load) {
        network.setLoad(require(pos).node, load);
    }

    public void advance(double seconds) {
        network.advance(seconds);
    }

    /** Estado depois do ultimo {@link #advance}; parado se o bloco entrou depois dele ou nao esta na rede. */
    public NodeState state(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null ? NodeState.atRest(ClusterStatus.IDLE) : network.lastState(e.node);
    }

    private Entry require(GridPos pos) {
        Entry e = entries.get(pos);
        if (e == null) {
            throw new IllegalArgumentException("Sem bloco mecanico em " + pos);
        }
        return e;
    }
}
