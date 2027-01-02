package com.mechanica.renewable;

/**
 * Sol do jogo: nasce no tick 0 do dia, fica a pino no 6000 e se poe no 12000. A luz que chega a um painel deitado e o seno
 * da altura do sol; um painel que segue o sol recebe a luz toda. Com nuvem de chuva so chega a luz difusa.
 */
public final class Sun {
    /** Luz plena no painel (W/m²), o padrao de teste dos paineis de verdade. */
    public static final double FULL = 1000.0;
    private static final double DAY = 24_000.0;
    private static final double DAYLIGHT = 12_000.0;
    /** Com o sol baixo, um pouco de luz difusa do ceu ainda chega. */
    private static final double DIFFUSE = 0.08;

    private Sun() {}

    /** Altura do sol sobre o horizonte (rad); negativa de noite. */
    public static double elevation(long dayTime) {
        double t = Math.floorMod(dayTime, (long) DAY);
        return t <= DAYLIGHT ? 0.5 * Math.PI * Math.sin(Math.PI * t / DAYLIGHT) : -0.5 * Math.PI * Math.sin(Math.PI * (t - DAYLIGHT) / (DAY - DAYLIGHT));
    }

    public static double weather(boolean raining, boolean thundering) {
        return thundering ? 0.1 : raining ? 0.3 : 1.0;
    }

    /**
     * Parte da luz plena que chega ao painel, de 0 a 1.
     *
     * @param tracking verdadeiro se o painel segue o sol
     */
    public static double fraction(long dayTime, boolean raining, boolean thundering, boolean tracking) {
        double e = elevation(dayTime);
        if (e <= 0.0) {
            return 0.0;
        }
        double direct = tracking ? 1.0 : Math.sin(e);
        return Math.min(1.0, direct * (1.0 - DIFFUSE) + DIFFUSE) * weather(raining, thundering) * Math.min(1.0, e / 0.05);
    }

    /** Angulo do painel que segue o sol, a partir de deitado (rad): de -90° no nascer a +90° no por. */
    public static double trackerTilt(long dayTime) {
        double t = Math.floorMod(dayTime, (long) DAY);
        return t <= DAYLIGHT ? Math.PI * (t / DAYLIGHT - 0.5) : 0.0;
    }
}
