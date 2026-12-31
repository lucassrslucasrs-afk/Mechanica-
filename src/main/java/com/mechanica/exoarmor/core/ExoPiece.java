package com.mechanica.exoarmor.core;

import java.util.Locale;

/**
 * As cinco pecas da exoarmadura e os numeros da geracao MK-I (aco e mecanica basica).
 *
 * <p>Balanceamento, para comparar com o jogo: o conjunto MK-I da 19 pontos de armadura e 1,5 de resistencia, entre a de ferro
 * (15, 0) e a de diamante (20, 2), porque sao chapas de aco grossas. Em troca pesa 39 kg, que sem assistencia motorizada
 * deixam o jogador mais lento (ver {@link ExoWear#speedPenalty}). A estrutura (pontos de dano que a peca aguenta ate perder a
 * integridade) fica na escala da durabilidade de ferro do jogo, que gasta ~1 ponto a cada 4 de dano: uma peca de ferro
 * aguenta ~600 de dano, a de aco aqui aguenta de 280 a 560. Os espacos de modulo sao os do projeto (2, 4, 2, 2, 2).
 */
public enum ExoPiece {
    /** Capacete: visor, sensores e processador entram no modulo de energia. */
    HELMET(3, 0.25, 4.0, 280.0, 2, 0.0),
    /** Peitoral: o centro da armadura; leva as bracadeiras e, depois, a bateria. */
    CHESTPLATE(7, 0.5, 14.0, 560.0, 4, 0.0),
    /** Bracadeiras: atuadores dos ombros; vao montadas no peitoral (o jogo nao tem espaco proprio para os bracos). */
    ARMS(1, 0.25, 6.0, 280.0, 2, 0.0),
    /** Calcas: pistoes dos joelhos e o amortecimento principal. */
    LEGGINGS(6, 0.25, 10.0, 480.0, 2, 900.0),
    /** Botas: amortecedores do calcanhar e solas. */
    BOOTS(2, 0.25, 5.0, 280.0, 2, 600.0);

    private final int armor;
    private final double toughness;
    private final double massKg;
    private final double structure;
    private final int moduleSlots;
    private final double damperJoules;

    ExoPiece(int armor, double toughness, double massKg, double structure, int moduleSlots, double damperJoules) {
        this.armor = armor;
        this.toughness = toughness;
        this.massKg = massKg;
        this.structure = structure;
        this.moduleSlots = moduleSlots;
        this.damperJoules = damperJoules;
    }

    /** Pontos de armadura com a estrutura inteira. */
    public int armor() {
        return armor;
    }

    public double toughness() {
        return toughness;
    }

    public double massKg() {
        return massKg;
    }

    /** Dano (em pontos de vida) que leva a integridade de 1 a 0. */
    public double structure() {
        return structure;
    }

    public int moduleSlots() {
        return moduleSlots;
    }

    /**
     * Energia que o amortecedor passivo (mola e pistao, sem energia) absorve numa queda com o mecanismo inteiro (J).
     * Uma mola de joelho de exoesqueleto real absorve algumas centenas de joules; as botas levam o calcanhar, as calcas o joelho.
     */
    public double damperJoules() {
        return damperJoules;
    }

    public String id() {
        return "exo_" + name().toLowerCase(Locale.ROOT);
    }
}
