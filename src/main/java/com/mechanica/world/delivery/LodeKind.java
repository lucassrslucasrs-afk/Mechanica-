package com.mechanica.world.delivery;

import java.util.Locale;

/** Blocos de jazida: minerio do proprio jogo, em pedacos que so um veiculo leva longe. */
public enum LodeKind {
    COAL,
    COPPER,
    IRON;

    /** Peso de um bloco (kg). */
    public static final double MASS_KG = 500.0;

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_lode";
    }

    /** @return nulo se nao e um bloco de jazida */
    static LodeKind of(String item) {
        for (LodeKind k : values()) {
            if (item.equals("mechanica:" + k.id())) {
                return k;
            }
        }
        return null;
    }
}
