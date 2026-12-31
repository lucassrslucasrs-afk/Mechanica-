package com.mechanica.industrial.core;

import java.util.Locale;

/** Pecas do nucleo energetico montado. */
public enum CorePart {
    /** Nucleo de conversao a hidrogenio. */
    HYDROGEN_CORE(CoreKind.HYDROGEN),
    /** Nucleo de potencia experimental. */
    FLUX_CORE(CoreKind.FLUX),
    /** Nucleo energetico ficticio de eter. */
    AETHER_CORE(CoreKind.AETHER),
    /** Camara (de conversao, experimental ou de contencao): cada nucleo precisa encostar numa. */
    CHAMBER(null),
    /** Estabilizador: segura a instabilidade dos nucleos de fluxo e de eter. */
    STABILIZER(null),
    /** Refrigeracao avancada: tira 60 kW de calor. */
    COOLING(null),
    /** Conversor energetico ou termico: passa ate 100 kW para a saida. */
    CONVERTER(null),
    /** Transmissor de potencia: a saida vira eletricidade nos cabos em vez de eixo. */
    TRANSMITTER(null),
    /** Monitoramento: mostra temperatura, instabilidade e combustivel em detalhe. */
    MONITOR(null),
    /** Controle de seguranca: desliga o nucleo instavel antes de passar do limite. */
    SAFETY(null),
    /** Modulo de alimentacao: leva o hidrogenio ate a celula. */
    FEED(null);

    private final CoreKind core;

    CorePart(CoreKind core) {
        this.core = core;
    }

    /** Tipo de nucleo, se esta peca e um nucleo; nulo se nao. */
    public CoreKind core() {
        return core;
    }

    public String translationKey() {
        return "core.mechanica.part." + name().toLowerCase(Locale.ROOT);
    }
}
