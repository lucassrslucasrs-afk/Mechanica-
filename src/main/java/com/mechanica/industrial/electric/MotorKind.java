package com.mechanica.industrial.electric;

import java.util.Locale;

/** Tipo do motor, pelas pecas: com excitatriz e sincrono, sem ela e de inducao. */
public enum MotorKind {
    /** Escorrega um pouco com carga; aguenta sobrecarga curta. */
    INDUCTION(0.85, 3.0),
    /** Giro firme e mais rendimento; forcado demais, perde o sincronismo e desarma. */
    SYNCHRONOUS(0.91, 0.8);

    private final double efficiency;
    private final double droop;

    MotorKind(double efficiency, double droop) {
        this.efficiency = efficiency;
        this.droop = droop;
    }

    /** Rendimento sem inversor. */
    public double efficiency() {
        return efficiency;
    }

    /** Quanto o giro cai, nos eixos do mundo, ate o motor dar tudo (rad/s). */
    public double droop() {
        return droop;
    }

    public String translationKey() {
        return "motor.mechanica.kind." + name().toLowerCase(Locale.ROOT);
    }
}
