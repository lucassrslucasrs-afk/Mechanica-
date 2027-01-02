package com.mechanica.renewable;

/**
 * Vento do mundo. Igual em todo lugar na mesma hora (as frentes sao maiores que o mundo que se anda), muda devagar ao longo do
 * dia e dos dias, tem rajadas de alguns segundos e cresce com a altura pela lei logaritmica. Chuva e trovoada ventam mais.
 * Blocos em volta tiram vento: ver {@link #speed}.
 */
public final class Wind {
    /** Media a 10 m do chao, sem chuva (m/s). */
    public static final double MEAN = 6.5;
    /** Altura de referencia das medidas (m). */
    static final double REFERENCE = 10.0;
    /** Rugosidade de campo com grama (m). */
    static final double ROUGHNESS = 0.1;
    /** Acima disto (m do chao) o vento para de crescer. */
    static final double CEILING = 120.0;
    private static final double TICKS_PER_DAY = 24_000.0;

    private Wind() {}

    private static double phase(long seed, int k) {
        long h = seed * 0x9E3779B97F4A7C15L + k * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 31;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53 * 2.0 * Math.PI;
    }

    /** Fator do vento de fundo, de 0,25 a 1,75: somas de ondas com periodos de dias, horas e minutos do jogo. */
    static double base(long seed, double ticks) {
        double t = ticks / TICKS_PER_DAY;
        double v = 0.45 * Math.sin(2.0 * Math.PI * t / 3.7 + phase(seed, 1))
                + 0.25 * Math.sin(2.0 * Math.PI * t * 1.3 + phase(seed, 2))
                + 0.12 * Math.sin(2.0 * Math.PI * t * 7.9 + phase(seed, 3));
        return Math.clamp(1.0 + v, 0.25, 1.75);
    }

    /** Rajada: ate 20% a mais ou a menos, em segundos. */
    static double gust(long seed, double ticks) {
        return 1.0 + 0.10 * Math.sin(ticks / 90.0 + phase(seed, 4)) + 0.05 * Math.sin(ticks / 31.0 + phase(seed, 5));
    }

    /** De onde ele vem, em radianos a partir do norte no sentido horario; gira devagar ao longo dos dias. */
    public static double direction(long seed, double ticks) {
        double t = ticks / TICKS_PER_DAY;
        return Math.floorMod((long) Math.toDegrees(phase(seed, 6) + 1.2 * Math.sin(2.0 * Math.PI * t / 5.3) + 0.6 * Math.sin(2.0 * Math.PI * t * 0.9 + phase(seed, 7))), 360L)
                * Math.PI / 180.0;
    }

    /** Quanto mais forte que a 10 m (lei logaritmica do perfil de vento). */
    public static double height(double metersAboveGround) {
        double h = Math.clamp(metersAboveGround, 1.0, CEILING);
        return Math.log(h / ROUGHNESS) / Math.log(REFERENCE / ROUGHNESS);
    }

    public static double weather(boolean raining, boolean thundering) {
        return thundering ? 1.8 : raining ? 1.35 : 1.0;
    }

    /**
     * Vento num lugar (m/s).
     *
     * @param metersAboveGround altura acima do chao da regiao (o nivel do mar, no jogo)
     * @param shelter parte do vento tirada pelos blocos em volta, de 0 a 1
     */
    public static double speed(long seed, double ticks, double metersAboveGround, boolean raining, boolean thundering, double shelter) {
        return MEAN * base(seed, ticks) * gust(seed, ticks) * height(metersAboveGround) * weather(raining, thundering) * (1.0 - Math.clamp(shelter, 0.0, 1.0));
    }
}
