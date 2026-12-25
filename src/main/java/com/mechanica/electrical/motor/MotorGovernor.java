package com.mechanica.electrical.motor;

import com.mechanica.electrical.grid.MainsVoltage;

/** Controlador de um motor montado: decide quanto pedir da rede. Aceita a tensao comum e a alta, e respeita o que os cabos aguentam. */
public final class MotorGovernor {
    /** Corrente por cabo ligado (A), com folga para o limite do cabo. */
    public static final double AMPERES_PER_CABLE = 135.0;
    /** Rotacao sem carga, e a queda que faz o motor dar tudo (rad/s). */
    private static final double TARGET_OMEGA = 29.0;
    private static final double DROOP = 3.0;
    private static final double IDLE_FRACTION = 0.01;
    /** De parado ao maximo em tres segundos: a rede tem tempo de acompanhar. */
    private static final double RAMP_TICKS = 60.0;

    private double demand;

    /** Potencia que o motor pede da rede (W). */
    public double demand() {
        return demand;
    }

    /**
     * @param volts tensao da rede no motor
     * @param cables quantos cabos chegam nele
     */
    public void update(MotorDesign design, boolean on, double omega, double volts, int cables) {
        double common = MainsVoltage.onCommonScale(volts);
        if (!on || !MainsVoltage.usable(common)) {
            demand = 0.0;
            return;
        }
        double wanted = Math.clamp((TARGET_OMEGA - Math.abs(omega)) / DROOP, 0.0, 1.0) * MainsVoltage.foldback(common);
        double idle = idle(design);
        double most = limit(design, volts, cables);
        demand = Math.min(most, Math.min(idle + (design.inputWatts() - idle) * wanted, demand + design.inputWatts() / RAMP_TICKS));
    }

    /** O maximo que os cabos deixam passar nesta tensao (W). */
    public static double limit(MotorDesign design, double volts, int cables) {
        return Math.min(design.inputWatts(), AMPERES_PER_CABLE * Math.max(1, cables) * volts);
    }

    private static double idle(MotorDesign design) {
        return IDLE_FRACTION * design.inputWatts();
    }

    /** Do que chegou da rede, o que vai para o rotor (W). */
    public static double useful(MotorDesign design, double servedWatts) {
        return Math.max(0.0, servedWatts - idle(design));
    }
}
