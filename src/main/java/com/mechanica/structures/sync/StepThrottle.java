package com.mechanica.structures.sync;

/**
 * Mantem a simulacao dentro do orcamento de tempo: um passo que custou mais que o orcamento "paga" pulando os ticks
 * seguintes. As estruturas ficam em camera lenta em vez de travar o servidor.
 */
public final class StepThrottle {
    /** Divida maxima, em orcamentos: evita uma pausa longa por um unico pico (coleta de lixo, por exemplo). */
    private static final double MAX_DEBT = 4.0;

    private double debtMillis;

    /** Verdadeiro se este tick pode simular. */
    public boolean ready(double budgetMillis) {
        if (debtMillis <= 0.0) {
            return true;
        }
        debtMillis = Math.max(0.0, debtMillis - budgetMillis);
        return false;
    }

    /** Informa quanto o passo custou. */
    public void spent(double millis, double budgetMillis) {
        debtMillis = Math.clamp(millis - budgetMillis, 0.0, MAX_DEBT * budgetMillis);
    }
}
