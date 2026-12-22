package com.mechanica.thermal.steam;

/**
 * Resultado de um intervalo da turbina.
 *
 * @param inputWatts potencia ideal media do vapor: a entrada da {@code TorqueSource} no eixo
 * @param shaftJoules trabalho entregue ao eixo
 * @param exhaust vapor de escape (ja entregue ao condensador, se houver)
 */
public record TurbineStep(Status status, double inputWatts, double shaftJoules, SteamFlow exhaust) {
    public enum Status {
        /** Valvula fechada. */
        CLOSED,
        /** Pressao de entrada nao supera a de escape. */
        NO_PRESSURE,
        RUNNING,
        /** Protecao: rotacao acima da maxima, vapor cortado ate cair a 90 %. */
        OVERSPEED_TRIP
    }
}
