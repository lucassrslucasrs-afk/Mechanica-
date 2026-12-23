package com.mechanica.industrial.metallurgy;

/**
 * Receita de tratamento termico.
 *
 * @param soakKelvin temperatura em que o metal muda por dentro
 * @param soakSeconds quanto tempo precisa ficar nela
 * @param quench resfriar de repente na agua (endurece); falso = devagar no ar (amacia)
 */
public record HeatTreatment(double soakKelvin, double soakSeconds, boolean quench) {
    public HeatTreatment {
        if (!(soakKelvin > 0.0) || !(soakSeconds > 0.0) || !Double.isFinite(soakKelvin + soakSeconds)) {
            throw new IllegalArgumentException("Tratamento invalido");
        }
    }
}
