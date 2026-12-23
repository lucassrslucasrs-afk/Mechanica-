package com.mechanica.client.render;

/** Cor de um metal pela temperatura: cinza, vermelho escuro, laranja, amarelo claro. */
record HeatColor(float red, float green, float blue) {
    /** Abaixo disto (K) o metal nao brilha. */
    static final double GLOW_KELVIN = 800.0;

    private static final double[] KELVIN = {GLOW_KELVIN, 1000.0, 1300.0, 1700.0};
    private static final HeatColor[] COLORS = {new HeatColor(0.55F, 0.56F, 0.58F), new HeatColor(0.72F, 0.18F, 0.10F),
            new HeatColor(1.0F, 0.48F, 0.12F), new HeatColor(1.0F, 0.88F, 0.50F)};

    static HeatColor of(double kelvin) {
        if (!(kelvin > KELVIN[0])) {
            return COLORS[0];
        }
        for (int i = 1; i < KELVIN.length; i++) {
            if (kelvin < KELVIN[i]) {
                float t = (float) ((kelvin - KELVIN[i - 1]) / (KELVIN[i] - KELVIN[i - 1]));
                HeatColor a = COLORS[i - 1];
                HeatColor b = COLORS[i];
                return new HeatColor(a.red + t * (b.red - a.red), a.green + t * (b.green - a.green), a.blue + t * (b.blue - a.blue));
            }
        }
        return COLORS[COLORS.length - 1];
    }
}
