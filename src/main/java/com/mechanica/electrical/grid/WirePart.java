package com.mechanica.electrical.grid;

import com.mechanica.api.network.Face;
import com.mechanica.electrical.protection.ProtectiveDevice;
import com.mechanica.electrical.transformer.TransformerSpec;
import java.util.Set;

/**
 * Pedaco da fiacao que ocupa um bloco.
 *
 * @param ends lados com contato
 * @param outlet lado da saida, em pecas com dois lados separados; nulo nas outras
 * @param device protecao de um {@link Kind#GATE}, ou nulo
 * @param transformer so em {@link Kind#TRANSFORMER}
 * @param grade tipo do cabo; nas outras pecas, sempre o comum
 */
public record WirePart(Kind kind, Set<Face> ends, Face outlet, ProtectiveDevice device, TransformerSpec transformer, CableGrade grade) {
    public enum Kind {
        CABLE,
        /** Aparelho: fonte, carga ou os dois. */
        TERMINAL,
        /** Aparelho com um ponto de conexao so, que so aceita cabo: encostar outro aparelho nele nao liga nada. */
        CLAMP,
        /** Contato que abre e fecha. */
        GATE,
        TRANSFORMER
    }

    public WirePart {
        ends = Set.copyOf(ends);
        grade = grade == null ? CableGrade.COPPER : grade;
        boolean split = kind == Kind.GATE || kind == Kind.TRANSFORMER;
        if (split != (outlet != null) || split && !ends.equals(Set.of(outlet, outlet.opposite())) || (kind == Kind.TRANSFORMER) != (transformer != null)) {
            throw new IllegalArgumentException("Peca eletrica invalida: " + kind + ", " + ends + ", " + outlet);
        }
    }

    public static WirePart cable(Set<Face> ends) {
        return new WirePart(Kind.CABLE, ends, null, null, null, CableGrade.COPPER);
    }

    public static WirePart cable(Set<Face> ends, CableGrade grade) {
        return new WirePart(Kind.CABLE, ends, null, null, null, grade);
    }

    public static WirePart terminal(Set<Face> ends) {
        return new WirePart(Kind.TERMINAL, ends, null, null, null, null);
    }

    public static WirePart clamp(Face side) {
        return new WirePart(Kind.CLAMP, Set.of(side), null, null, null, null);
    }

    public static WirePart gate(Face outlet, ProtectiveDevice device) {
        return new WirePart(Kind.GATE, Set.of(outlet, outlet.opposite()), outlet, device, null, null);
    }

    public static WirePart transformer(Face outlet, TransformerSpec spec) {
        return new WirePart(Kind.TRANSFORMER, Set.of(outlet, outlet.opposite()), outlet, null, spec, null);
    }
}
