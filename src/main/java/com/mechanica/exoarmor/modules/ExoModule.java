package com.mechanica.exoarmor.modules;

import static com.mechanica.exoarmor.core.ExoPiece.ARMS;
import static com.mechanica.exoarmor.core.ExoPiece.BOOTS;
import static com.mechanica.exoarmor.core.ExoPiece.CHESTPLATE;
import static com.mechanica.exoarmor.core.ExoPiece.HELMET;
import static com.mechanica.exoarmor.core.ExoPiece.LEGGINGS;

import com.mechanica.exoarmor.core.ExoPiece;
import java.util.List;
import java.util.Locale;

/**
 * Modulos universais: entram nos espacos de modulo das pecas, mas cada um so nas pecas onde faz sentido (a lista
 * {@code pieces}, na ordem em que a armadura tenta encaixar). Um modulo novo e uma linha aqui e o efeito em {@link ExoLoadout}.
 *
 * <p>Massas de equipamento portatil real: uma bateria de 300 kJ (~80 Wh) de litio pesa ~1 kg com a caixa (aqui 6 kg, chumbo
 * acido da era do mod); uma placa de aco extra de 5 mm sobre a peca, ~5 kg.
 */
public enum ExoModule {
    /** Bateria auxiliar: 300 kJ a mais, usada depois da principal. */
    AUX_BATTERY(List.of(CHESTPLATE, LEGGINGS), 6.0, 0.0, 1, 2),
    /** Amplificador mecanico: redutor que da 50% a mais de torque as articulacoes da peca, com 5% de perda. */
    MECH_AMPLIFIER(List.of(LEGGINGS, ARMS, BOOTS), 3.0, 0.0, 1, 1),
    /** Propulsor: impulso no salto e freio de queda, pagos em energia. */
    THRUSTER(List.of(CHESTPLATE, BOOTS), 4.0, 0.0, 1, 3),
    /** Refrigerador: radiador e ventoinha que tiram 4 W/K a mais dos motores, gastando 15 W. */
    COOLER(List.of(CHESTPLATE, LEGGINGS), 3.0, 15.0, 1, 2),
    /** Sensor avancado: identificacao a 64 blocos, com a armadura do alvo e os hostis perto. */
    ADV_SENSOR(List.of(HELMET), 1.0, 8.0, 1, 3),
    /** Magnetizador: puxa os itens do chao ate 6 blocos, se couberem no inventario. */
    MAGNET(List.of(CHESTPLATE, ARMS), 2.0, 0.0, 1, 2),
    /** Blindagem adicional: placa extra, +2 de armadura e a estrutura aguenta um terco a mais. */
    PLATING(List.of(CHESTPLATE, LEGGINGS, HELMET, BOOTS, ARMS), 5.0, 0.0, 2, 1),
    /** Armazenamento: 9 espacos de itens dentro da peca. */
    STORAGE(List.of(CHESTPLATE, LEGGINGS), 3.0, 0.0, 1, 1),
    /** Reparador automatico: conserta as chapas gastando chapas de aco do inventario e energia. */
    AUTO_REPAIR(List.of(CHESTPLATE), 3.0, 0.0, 1, 3),
    /** Estabilizador: giroscopio que segura o empurrao e ajuda o amortecedor. */
    STABILIZER(List.of(LEGGINGS, BOOTS), 2.0, 0.0, 1, 1);

    private final List<ExoPiece> pieces;
    private final double massKg;
    private final double watts;
    private final int maxPerPiece;
    private final int minGeneration;

    ExoModule(List<ExoPiece> pieces, double massKg, double watts, int maxPerPiece, int minGeneration) {
        this.pieces = pieces;
        this.massKg = massKg;
        this.watts = watts;
        this.maxPerPiece = maxPerPiece;
        this.minGeneration = minGeneration;
    }

    /**
     * Geracao minima da peca: MK-I so leva o que e mecanico (placas, armazenamento, redutor, giroscopio); MK-II, o
     * eletromecanico (bateria auxiliar, refrigerador, ima); MK-III, o que pede controle eletronico (propulsor, sensor
     * avancado, reparador).
     */
    public com.mechanica.exoarmor.core.ExoGeneration minGeneration() {
        return com.mechanica.exoarmor.core.ExoGeneration.of(minGeneration);
    }

    /** Pecas onde encaixa, na ordem de preferencia. */
    public List<ExoPiece> pieces() {
        return pieces;
    }

    public double massKg() {
        return massKg;
    }

    /** Consumo fixo enquanto ligado (W); os que gastam por uso contam a parte. */
    public double watts() {
        return watts;
    }

    public int maxPerPiece() {
        return maxPerPiece;
    }

    public String id() {
        return "exo_module_" + name().toLowerCase(Locale.ROOT);
    }
}
