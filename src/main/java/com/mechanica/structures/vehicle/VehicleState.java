package com.mechanica.structures.vehicle;

/** Estado de operacao. */
public enum VehicleState {
    OFF,
    /** Motores ganhando rotacao. */
    STARTING,
    /** Ligado e parado. */
    READY,
    OPERATING;

    /** Avisos, que podem aparecer juntos em qualquer estado. */
    public enum Warning {
        /** Asa inclinada demais em relacao ao ar: perdeu sustentacao. */
        STALL,
        /** A sustentacao maxima nao segura o peso. */
        OVERWEIGHT,
        /** A fonte nao da a potencia pedida. */
        LOW_POWER,
        UNMANNED,
        /** Nenhum motor esta ligado as rodas. */
        NO_DRIVE,
        /** Engrenagens que pedem rotacoes diferentes. */
        JAMMED,
        /** Ha helice que nenhum motor gira. */
        LOOSE_PROPELLER,
        /** Ha superficie de controle que o painel nao comanda. */
        LOOSE_SURFACE,
        /** Nao pegou, ou morreu, por falta de combustivel. */
        NO_FUEL,
        /** O piloto acelera com o motor desligado. */
        ENGINE_OFF,
        /** Quente demais: falta radiador, e ele perde forca para se proteger. */
        HOT_ENGINE,
        /** Pistoes gastos: menos forca e mais carvao. */
        WORN_ENGINE,
        /** So ha motores eletricos, e nenhuma bateria carregada ligada a eles por cabo. */
        NO_CHARGE,
        /** Nenhuma helice de barco esta dentro d'agua. */
        DRY_SCREW,
        /** Agua passando pela borda do casco. */
        FLOODED,
        /** A borda do casco esta quase na agua. */
        LOW_RIM,
        /** Motor a carvao debaixo da agua: sem ar ele nao queima nada. */
        NO_AIR,
        /** Tanques de lastro cheios, e ele ainda boia. */
        TOO_LIGHT,
        /** Perto do chao, descendo, com o trem de pouso recolhido. */
        GEAR_UP,
        /** Peso demais para o chassi: ele verga, e aos poucos entorta. */
        WEAK_FRAME,
        /** Ha chassi torto. */
        BENT_FRAME,
        /** Peso demais em algum pneu. */
        WEAK_TIRES,
        /** Algum pneu quase careca. */
        WORN_TIRES,
        /** Suspensao sem mola. */
        NO_SPRING,
        /** Mola que nao aguenta o peso: vai ao batente. */
        WEAK_SPRINGS,
        /** Mola ou amortecedor quase no fim. */
        WORN_SUSPENSION,
        /** Bolsas de ar vazias. */
        NO_PRESSURE,
        /** Suspensao articulada sozinha. */
        LONE_BOGIE,
        /** Uma caixa ou diferencial patina: o motor e forte demais para ela. */
        WEAK_DRIVE,
        /** Freios quentes: seguram menos ate esfriar. */
        HOT_BRAKES,
        /** Freio quase no fim. */
        WORN_BRAKES,
        /** Um braco nao ergue o peso que tem. */
        WEAK_ARM,
        /** Um braco ou o chassi articulado bateu em algo. */
        BLOCKED_ARM,
        /** Falta oleo no circuito hidraulico. */
        LOW_OIL,
        /** Oleo sujo: menos pressao. */
        DIRTY_OIL,
        /** Pecas de esteira sem a esteira. */
        NO_TRACK,
        /** Peso demais numa esteira. */
        WEAK_TRACK,
        /** Esteira quase no fim. */
        WORN_TRACK,
        /** A asa chegou ao fator de carga que aguenta: manobra forte demais para o peso. */
        AIRFRAME_LIMIT,
        /** Tocou o chao depressa demais: gastou molas, amortecedores e pneus. */
        HARD_LANDING,
        /** Ha asa rasgada ou torta: sustenta menos ate ser trocada. */
        TORN_WING
    }

    public String translationKey() {
        return "vehicle.mechanica.state." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
