package com.mechanica.backpack.propulsion;

/**
 * Os quatro modulos de propulsao. Cada um e um conjunto fisico que se troca sem refazer a mochila, e so cabe um por vez.
 *
 * <ul>
 *   <li>Vapor (MK-II): caldeira, agua e combustivel solido; demora a aquecer, a pressao manda no empuxo, sem ruido eletrico.</li>
 *   <li>Eletrica (MK-III): ventoinhas nas baterias; resposta na hora, empuxo limitado pelo que as baterias fornecem.</li>
 *   <li>Combustivel (MK-III): micro turbina com galoes; o empuxo mais forte, demora a girar e esquenta.</li>
 *   <li>Hibrida (MK-IV): turbina e ventoinhas juntas; escolhe a fonte principal e a outra ajuda, com teto proprio.</li>
 * </ul>
 */
public enum PropulsionKind {
    STEAM(1_500.0, 14.0, 2),
    ELECTRIC(2_000.0, 8.0, 3),
    FUEL(3_000.0, 10.0, 3),
    HYBRID(3_500.0, 15.0, 4);

    private final double maxThrust;
    private final double massKg;
    private final int minGeneration;

    PropulsionKind(double maxThrust, double massKg, int minGeneration) {
        this.maxThrust = maxThrust;
        this.massKg = massKg;
        this.minGeneration = minGeneration;
    }

    /** Empuxo maximo (N). */
    public double maxThrust() {
        return maxThrust;
    }

    /** Peso do modulo seco (kg); a agua e o combustivel somam a parte. */
    public double massKg() {
        return massKg;
    }

    public int minGeneration() {
        return minGeneration;
    }

    public String id() {
        return "backpack_" + name().toLowerCase(java.util.Locale.ROOT) + "_module";
    }
}
