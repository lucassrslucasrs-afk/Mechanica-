package com.mechanica.exoarmor.core;

import java.util.Map;

/**
 * Desgaste e protecao da exoarmadura, sem o jogo. Todas as contas da peca vivem aqui; o lado do Minecraft so chama.
 */
public final class ExoWear {
    private ExoWear() {}

    /** Fracao da protecao que fica com a estrutura destruida: a chapa amassada ainda segura alguma coisa. */
    public static final double WRECKED_PROTECTION = 0.25;
    /** Desgaste dos mecanismos das pernas por metro andado: ~50 km ate travar, como a revisao de uma junta de maquina. */
    public static final double WEAR_PER_METER = 2.0e-5;
    /** Desgaste por queda que o amortecedor segura inteira (no limite da capacidade): ~2000 quedas fortes. */
    public static final double WEAR_PER_FULL_LANDING = 5.0e-4;
    /** Lentidao por kg carregado sem assistencia: 39 kg tiram ~12% da velocidade, como uma mochila pesada. */
    public static final double SLOW_PER_KG = 0.003;
    /** Com peitoral, calcas e botas juntos, a estrutura leva o peso ate o chao e o jogador sente so 70% dele. */
    public static final double FRAME_SHARE = 0.7;
    /** Massa do jogador sem armadura (kg), para a energia da queda. */
    public static final double BODY_KG = 70.0;
    public static final double GRAVITY = 9.81;

    /** Pontos de armadura de uma peca no estado dado. */
    public static double armor(ExoPiece piece, ExoCondition c) {
        return piece.armor() * protection(c);
    }

    public static double toughness(ExoPiece piece, ExoCondition c) {
        return piece.toughness() * protection(c);
    }

    /** Quanto da protecao da peca sobra: cai junto com a integridade, mas nunca abaixo de {@link #WRECKED_PROTECTION}. */
    public static double protection(ExoCondition c) {
        return WRECKED_PROTECTION + (1.0 - WRECKED_PROTECTION) * c.integrity();
    }

    /**
     * Um golpe que a armadura segurou: cada peca vestida perde integridade conforme a parte do dano que levou. Como no jogo,
     * o dano se divide entre as pecas; cada uma perde {@code parte / estrutura}.
     *
     * @param damage dano do golpe antes da armadura (pontos de vida)
     */
    public static ExoCondition hit(ExoPiece piece, ExoCondition c, double damage, int piecesWorn) {
        if (damage <= 0.0 || piecesWorn <= 0) {
            return c;
        }
        double share = damage / piecesWorn;
        return c.withIntegrity(c.integrity() - share / piece.structure());
    }

    /** Desgaste dos mecanismos das pernas por caminhada. */
    public static ExoCondition walk(ExoCondition c, double meters) {
        return meters <= 0.0 ? c : c.withMechanism(c.mechanism() - meters * WEAR_PER_METER);
    }

    /** Massa total vestida e quanto dela o jogador sente (kg). */
    public static double felt(Map<ExoPiece, ExoCondition> worn) {
        return felt(worn, 0.0);
    }

    /** Com carga extra presa na armadura (a bateria nas costas), que a estrutura tambem leva ao chao. */
    public static double felt(Map<ExoPiece, ExoCondition> worn, double extraKg) {
        double kg = worn.keySet().stream().mapToDouble(ExoPiece::massKg).sum() + Math.max(0.0, extraKg);
        return frameCarries(worn) ? kg * FRAME_SHARE : kg;
    }

    /** Peitoral, calcas e botas inteiros: a estrutura passa o peso ate o chao. Com a estrutura destruida nao passa. */
    public static boolean frameCarries(Map<ExoPiece, ExoCondition> worn) {
        for (ExoPiece p : new ExoPiece[] {ExoPiece.CHESTPLATE, ExoPiece.LEGGINGS, ExoPiece.BOOTS}) {
            ExoCondition c = worn.get(p);
            if (c == null || c.wrecked()) {
                return false;
            }
        }
        return true;
    }

    /** Fracao da velocidade de andar que o peso tira, sem assistencia motorizada (0 a 1). */
    public static double speedPenalty(Map<ExoPiece, ExoCondition> worn) {
        return speedPenalty(worn, 0.0);
    }

    public static double speedPenalty(Map<ExoPiece, ExoCondition> worn, double extraKg) {
        return Math.min(0.5, felt(worn, extraKg) * SLOW_PER_KG);
    }

    /**
     * Uma queda. Os amortecedores das calcas e das botas seguram energia conforme o estado do mecanismo; a altura que eles
     * absorvem sai de E = m g h com a massa do jogador mais a da armadura.
     *
     * @param fallBlocks altura da queda (blocos = metros)
     * @return a queda que sobra para o jogo cobrar dano e o novo estado das pecas
     */
    public static Landing land(double fallBlocks, Map<ExoPiece, ExoCondition> worn) {
        return land(fallBlocks, worn, Map.of(), 0.0);
    }

    /**
     * Como acima, com amortecedores melhores ({@code dampers}: quanto a mais cada peca segura) e a massa dos modulos.
     */
    public static Landing land(double fallBlocks, Map<ExoPiece, ExoCondition> worn, Map<ExoPiece, Double> dampers, double extraKg) {
        double kg = BODY_KG + extraKg + worn.keySet().stream().mapToDouble(ExoPiece::massKg).sum();
        double energy = kg * GRAVITY * Math.max(0.0, fallBlocks);
        double capacity = worn.entrySet().stream().mapToDouble(e -> e.getKey().damperJoules() * dampers.getOrDefault(e.getKey(), 1.0) * e.getValue().mechanism()).sum();
        double absorbed = Math.min(energy, capacity);
        java.util.EnumMap<ExoPiece, ExoCondition> after = new java.util.EnumMap<>(ExoPiece.class);
        worn.forEach((piece, c) -> {
            double size = piece.damperJoules() * dampers.getOrDefault(piece, 1.0);
            double mine = size * c.mechanism();
            if (mine > 0.0 && capacity > 0.0) {
                double used = absorbed * mine / capacity; // cada amortecedor leva a sua parte
                after.put(piece, c.withMechanism(c.mechanism() - WEAR_PER_FULL_LANDING * used / size));
            } else {
                after.put(piece, c);
            }
        });
        double left = Math.max(0.0, fallBlocks - absorbed / (kg * GRAVITY));
        return new Landing(left, absorbed, after);
    }

    public record Landing(double fallBlocks, double absorbedJoules, Map<ExoPiece, ExoCondition> worn) {}
}
