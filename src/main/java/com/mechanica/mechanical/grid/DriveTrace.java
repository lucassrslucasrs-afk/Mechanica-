package com.mechanica.mechanical.grid;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Quem gira preso a quem, sem simular nada: segue pontas de eixo, dentes e correias a partir de um bloco. As regras de encaixe sao as
 * de {@link ShaftGrid}; aqui nada tem inercia, o que basta para um veiculo, em que quem manda na rotacao e o chao.
 */
public final class DriveTrace {
    /** Diferenca de razao que ainda conta como igual. */
    private static final double TOLERANCE = 1.0e-6;
    /** O que chega de uma bomba a um motor hidraulico, pela mangueira. */
    private static final double PIPED_EFFICIENCY = 0.85;

    /**
     * Um bloco que passa rotacao.
     *
     * @param ends pontas de eixo
     * @param cog dentes, ou nulo
     * @param belt bloco ligado por correia ou barra, ou nulo
     * @param beltEfficiency so vale com ela
     * @param out para onde aponta um carda com barra; nulo nos outros
     * @param piped o que o oleo liga a ele, com a rotacao de la dividida pela daqui; a ligacao precisa estar nos dois
     */
    public record Node(Map<Face, Transmission> ends, Cog cog, GridPos belt, double beltEfficiency, Face out, Map<GridPos, Double> piped) {
        public Node {
            ends = Map.copyOf(ends);
            piped = Map.copyOf(piped);
        }

        public Node(Map<Face, Transmission> ends, Cog cog, GridPos belt, double beltEfficiency, Face out) {
            this(ends, cog, belt, beltEfficiency, out, Map.of());
        }

        public Node pipedTo(Map<GridPos, Double> others) {
            return new Node(ends, cog, belt, beltEfficiency, out, others);
        }

        public static Node of(Map<Face, Transmission> ends) {
            return new Node(ends, null, null, 1.0, null);
        }
    }

    /**
     * @param ratio rotacao do bloco dividida pela do primeiro, medidas pelo lado positivo do eixo da grade
     * @param efficiency parte da potencia que chega ate ele
     */
    public record Turn(double ratio, double efficiency) {}

    /**
     * @param turns cada bloco alcancado, inclusive o primeiro
     * @param joints lados em que dois deles se encostam e se ligam
     * @param jammed dois caminhos pedem rotacoes diferentes ao mesmo bloco: nada gira
     */
    public record Cluster(Map<GridPos, Turn> turns, Set<Bond> joints, boolean jammed) {}

    private record Link(GridPos to, double ratio, double efficiency) {}

    private DriveTrace() {}

    /** @param nodes o que ha numa posicao; nulo se nada passa rotacao ali */
    public static Cluster from(GridPos start, Function<GridPos, Node> nodes, int maxBlocks) {
        Map<GridPos, Turn> turns = new HashMap<>();
        Set<Bond> joints = new HashSet<>();
        boolean jammed = false;
        ArrayDeque<GridPos> open = new ArrayDeque<>(List.of(start));
        turns.put(start, new Turn(1.0, 1.0));
        while (!open.isEmpty()) {
            GridPos pos = open.poll();
            Turn mine = turns.get(pos);
            for (Link link : links(pos, nodes, joints)) {
                double ratio = mine.ratio * link.ratio;
                Turn known = turns.get(link.to);
                if (known != null) {
                    jammed |= Math.abs(known.ratio - ratio) > TOLERANCE * Math.abs(ratio);
                } else if (turns.size() < maxBlocks) {
                    turns.put(link.to, new Turn(ratio, mine.efficiency * link.efficiency));
                    open.add(link.to);
                }
            }
        }
        return new Cluster(Map.copyOf(turns), Set.copyOf(joints), jammed);
    }

    private static List<Link> links(GridPos pos, Function<GridPos, Node> nodes, Set<Bond> joints) {
        List<Link> out = new ArrayList<>();
        Node node = nodes.apply(pos);
        if (node == null) {
            return out;
        }
        node.ends.forEach((face, mine) -> {
            GridPos to = pos.relative(face);
            Node other = nodes.apply(to);
            Transmission theirs = other == null ? null : other.ends.get(face.opposite());
            if (theirs != null && mine.engaged() && theirs.engaged()) {
                out.add(new Link(to, mine.ratio() / theirs.ratio(), mine.efficiency() * theirs.efficiency()));
                joints.add(new Bond(pos, face));
            }
        });
        if (node.cog != null) {
            for (Cog.Contact c : node.cog.contacts(pos)) {
                Node other = nodes.apply(c.pos());
                if (other != null && other.cog != null && other.cog.size() == c.size() && other.cog.axis() == node.cog.axis()) {
                    out.add(new Link(c.pos(), node.cog.ratioTo(other.cog), Cog.EFFICIENCY));
                    for (Face f : Face.values()) {
                        if (pos.relative(f).equals(c.pos())) {
                            joints.add(new Bond(pos, f));
                        }
                    }
                }
            }
        }
        node.piped.forEach((to, ratio) -> {
            Node other = nodes.apply(to);
            if (other != null && other.piped.containsKey(pos)) {
                out.add(new Link(to, ratio, PIPED_EFFICIENCY));
            }
        });
        if (node.belt != null) {
            Node other = nodes.apply(node.belt);
            if (other != null && pos.equals(other.belt)) {
                out.add(new Link(node.belt, node.out == null || other.out == null ? 1.0 : DriveBar.ratio(node.out, other.out), node.beltEfficiency));
            }
        }
        return out;
    }
}
