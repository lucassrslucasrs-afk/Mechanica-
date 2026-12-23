package com.mechanica.electrical.motor;

import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.physics.power.TorqueSource;

/** Motor eletrico com regulador: pede mais da rede conforme o eixo perde rotacao. */
public final class ElectricMotor {
    private static final double EFFICIENCY = 0.9;
    public static final double RATED_WATTS = 17_000.0;
    /** Na rotacao de trabalho quem limita e a potencia, e nao a curva: assim quase tudo o que entra vira giro. */
    public static final TorqueSource TORQUE = new TorqueSource(2000.0, 60.0, 1000.0, EFFICIENCY, RATED_WATTS);
    /** Gasto ligado sem fazer nada (W). */
    private static final double IDLE_WATTS = 300.0;
    /** Rotacao sem carga, e a queda que faz o motor dar tudo (rad/s). */
    private static final double TARGET_OMEGA = 29.0;
    private static final double DROOP = 3.0;

    /** Aumento por passo: a rede tem tempo de acompanhar a partida. */
    private static final double RAMP_WATTS = 400.0;

    private double demand;

    /** Potencia que o motor pede da rede (W). */
    public double demand() {
        return demand;
    }

    /** @param volts tensao da rede no motor */
    public void update(boolean on, double omega, double volts) {
        if (!on || !MainsVoltage.usable(volts)) {
            demand = 0.0;
            return;
        }
        double wanted = Math.clamp((TARGET_OMEGA - omega) / DROOP, 0.0, 1.0) * MainsVoltage.foldback(volts);
        demand = Math.min(IDLE_WATTS + (RATED_WATTS - IDLE_WATTS) * wanted, demand + RAMP_WATTS);
    }

    /** Do que chegou da rede, o que vira forca no eixo. */
    public static double useful(double servedWatts) {
        return Math.max(0.0, servedWatts - IDLE_WATTS);
    }
}
