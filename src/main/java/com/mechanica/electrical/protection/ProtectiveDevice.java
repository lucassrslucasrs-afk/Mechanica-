package com.mechanica.electrical.protection;

/**
 * Dispositivo de protecao ligado em serie com um cabo. Recebe a corrente do cabo a cada tick e decide se abre.
 * Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public interface ProtectiveDevice {
    /** Corrente nominal (A): abaixo dela o dispositivo nunca atua. */
    double ratingAmperes();

    boolean isTripped();

    /** Atualiza o estado termico com a corrente {@code currentAmperes} durante {@code dt} s. Retorna true se atuou agora. */
    boolean update(double currentAmperes, double dt);

    /** Verifica apenas a atuacao instantanea (magnetica) para a corrente dada; usado em cascatas no mesmo tick. */
    boolean checkInstantaneous(double currentAmperes);

    /** Rearma o dispositivo (disjuntor). Fusiveis nao rearmam: lanca excecao. */
    void reset();

    /** Fracao de "aquecimento" acumulada ate o disparo termico, em [0, 1]. */
    double thermalFraction();
}
