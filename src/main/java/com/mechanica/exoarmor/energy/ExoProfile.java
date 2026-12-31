package com.mechanica.exoarmor.energy;

import java.util.List;
import java.util.Locale;

/**
 * Perfis de funcionamento: mudam a ordem de prioridade e a reserva de bateria, nunca criam energia. Abaixo da reserva so
 * fica o essencial; quando falta potencia, desliga primeiro o que esta no fim da lista.
 *
 * <p>A lista de cada perfil leva so as cargas que ele aceita; a unidade de processamento vem sempre antes de tudo.
 */
public enum ExoProfile {
    BALANCED(0.15, 1.0, List.of(ExoLoad.HUD, ExoLoad.THERMAL, ExoLoad.ENTITY_ID, ExoLoad.NIGHT_VISION)),
    INDUSTRIAL(0.20, 1.0, List.of(ExoLoad.THERMAL, ExoLoad.HUD, ExoLoad.ENTITY_ID)),
    EXPLORATION(0.10, 0.7, List.of(ExoLoad.HUD, ExoLoad.NIGHT_VISION, ExoLoad.ENTITY_ID, ExoLoad.THERMAL)),
    MOBILITY(0.15, 1.0, List.of(ExoLoad.HUD, ExoLoad.THERMAL)),
    PROTECTION(0.25, 0.6, List.of(ExoLoad.THERMAL, ExoLoad.HUD, ExoLoad.ENTITY_ID, ExoLoad.NIGHT_VISION)),
    ECONOMY(0.50, 0.4, List.of(ExoLoad.HUD, ExoLoad.THERMAL));

    private final double reserve;
    private final double actuators;
    private final List<ExoLoad> order;

    ExoProfile(double reserve, double actuators, List<ExoLoad> order) {
        this.reserve = reserve;
        this.actuators = actuators;
        this.order = order;
    }

    /** Parte do que os atuadores pedem que a bateria paga (0 a 1); o resto fica sem assistencia. Abaixo da reserva, nada. */
    public double actuators() {
        return actuators;
    }

    /** Carga da bateria (0 a 1) abaixo da qual so o essencial fica ligado. */
    public double reserve() {
        return reserve;
    }

    /** Prioridade, da mais alta para a mais baixa, sem a unidade de processamento. */
    public List<ExoLoad> order() {
        return order;
    }

    public ExoProfile next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
