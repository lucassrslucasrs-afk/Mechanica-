package com.mechanica.structures.vehicle;

/** Quanto uma cacamba demora em cada bloco. So com o peso do veiculo ela arranha a terra; com oleo na junta, vai ate a pedra e o minerio. */
public final class Digging {
    private static final double SOFT = 1.0;
    private static final double HARD = 5.0;
    private static final double BARE = 0.35;
    private static final double SECONDS = 0.1;
    private static final double PER_HARDNESS = 0.4;

    private Digging() {}

    /**
     * @param hardness do bloco, na escala do jogo: terra 0,5 e pedra 1,5
     * @param oil pressao do oleo na junta que a move, de 0 a 1
     * @return segundos; infinito se ela nao quebra
     */
    public static double seconds(double hardness, double oil) {
        double strength = Math.max(BARE, oil);
        return hardness < 0.0 || hardness > Math.max(SOFT, HARD * oil) ? Double.POSITIVE_INFINITY : SECONDS + PER_HARDNESS * hardness / strength;
    }
}
