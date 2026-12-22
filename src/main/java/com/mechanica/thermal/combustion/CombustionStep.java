package com.mechanica.thermal.combustion;

/**
 * Resultado de um intervalo. Vale sempre {@code fuel = delivered + flue + unburnt}.
 *
 * @param fuelJoules energia retirada do combustivel
 * @param deliveredJoules calor que entrou no corpo (negativo se os gases sairam aquecidos por ele)
 * @param flueJoules calor levado pelos gases, em relacao a temperatura do ar de entrada
 * @param unburntJoules energia perdida como fumaca por falta de ar
 * @param flameKelvin temperatura da chama ou da lava na ultima queima; 0 se nao houve
 * @param airRatio ar fornecido / necessario na ultima queima; 0 se nao houve ou nao se aplica
 * @param itemsUsed itens retirados do suprimento
 */
public record CombustionStep(FireboxStatus status, double fuelJoules, double deliveredJoules, double flueJoules,
                             double unburntJoules, double flameKelvin, double airRatio, int itemsUsed) {
    /** Fracao da energia do combustivel que chegou ao corpo (0 se nada queimou). */
    public double efficiency() {
        return fuelJoules > 0.0 ? deliveredJoules / fuelJoules : 0.0;
    }
}
