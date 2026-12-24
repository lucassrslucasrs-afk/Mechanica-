package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;

/**
 * Bloco com funcao num veiculo.
 *
 * @param facing para onde aponta; so a helice de lado precisa dele, o resto segue a frente do veiculo
 * @param upright asa em pe: deriva ou leme
 * @param size so para helices
 */
public record VehicleBlock(Kind kind, Face facing, boolean upright, PropellerSize size) {
    public enum Kind {
        ENGINE,
        PROPELLER,
        WING,
        CONTROL_SURFACE,
        WHEEL,
        ENVELOPE,
        COCKPIT,
        /** Leva o volante ate as rodas. */
        STEERING_ROD;

        /** Verdadeiro se tem uma peca que se mexe enquanto o veiculo anda. */
        public boolean moves() {
            return this == PROPELLER || this == CONTROL_SURFACE || this == WHEEL || this == ENGINE;
        }

        /** Verdadeiro se acompanha o volante. */
        public boolean steers() {
            return this == WHEEL || this == COCKPIT;
        }

        /** Verdadeiro se nao pega vento como um bloco inteiro: a conta da peca ja inclui, ou, na barra, e quase nada. */
        public boolean hasOwnDrag() {
            return this == PROPELLER || this == WING || this == CONTROL_SURFACE || this == STEERING_ROD;
        }
    }

    public VehicleBlock {
        if (kind == null || (kind == Kind.PROPELLER) != (size != null) || kind == Kind.PROPELLER && facing == null) {
            throw new IllegalArgumentException("Peca invalida: " + kind + ", " + facing + ", " + size);
        }
    }

    public static VehicleBlock of(Kind kind) {
        return new VehicleBlock(kind, null, false, null);
    }

    public static VehicleBlock propeller(Face facing, PropellerSize size) {
        return new VehicleBlock(Kind.PROPELLER, facing, false, size);
    }

    public static VehicleBlock wing(Kind kind, boolean upright) {
        return new VehicleBlock(kind, null, upright, null);
    }
}
