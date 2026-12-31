package com.mechanica.industrial.electric;

import com.mechanica.electrical.grid.MainsVoltage;
import java.util.Locale;

/**
 * Controlador do motor eletrico montado: decide quanto pedir da rede, aquece as bobinas e desarma o motor quando precisa.
 * Desarma por calor (volta sozinho quando esfria), por sobrecarga (o eixo segurado abaixo de 70% do giro por 8 s, no de
 * inducao) e por perda de sincronismo (abaixo de 85% do giro por 1 s, no sincrono); os dois ultimos voltam depois de 10 s.
 */
public final class MotorDrive {
    /** Corrente por cabo ligado (A), a mesma do motor montado pequeno. */
    public static final double AMPERES_PER_CABLE = 135.0;
    private static final double IDLE_FRACTION = 0.01;
    private static final double SOFT_RAMP_SECONDS = 3.0;
    private static final double HARD_RAMP_SECONDS = 1.0;
    private static final double OVERLOAD_FRACTION = 0.7;
    private static final double OVERLOAD_SECONDS = 8.0;
    private static final double PULLOUT_FRACTION = 0.85;
    private static final double PULLOUT_SECONDS = 1.0;
    private static final double RESET_SECONDS = 10.0;
    private static final double COOL_MARGIN = 40.0;

    public enum Trip {
        NONE, OVERHEAT, OVERLOAD, PULLOUT;

        public String translationKey() {
            return "motor.mechanica.trip." + name().toLowerCase(Locale.ROOT);
        }
    }

    private double demand;
    private double kelvin = MotorPerformance.AIR_KELVIN;
    private double strain;
    private double resetIn;
    private Trip trip = Trip.NONE;

    public double demand() {
        return demand;
    }

    public double kelvin() {
        return kelvin;
    }

    public Trip trip() {
        return trip;
    }

    /** Para guardar e voltar ao abrir o mundo. */
    public void restore(double savedKelvin, Trip savedTrip) {
        kelvin = Math.max(MotorPerformance.AIR_KELVIN, savedKelvin);
        trip = savedTrip;
        resetIn = RESET_SECONDS;
    }

    /** Inicializar pelo painel: limpa sobrecarga e perda de sincronismo; o calor so sai esfriando. */
    public void reset() {
        if (trip == Trip.OVERLOAD || trip == Trip.PULLOUT) {
            trip = Trip.NONE;
            strain = 0.0;
        }
    }

    /** O maximo que os cabos deixam passar nesta tensao (W). */
    public static double cableLimit(double volts, int cables) {
        return AMPERES_PER_CABLE * Math.max(1, cables) * volts;
    }

    /**
     * Um passo do controlador.
     *
     * @param omega giro do eixo do controlador (rad/s)
     * @param volts tensao da rede no controlador
     * @param cables cabos que chegam nele
     * @param seconds duracao do passo
     */
    public void update(MotorLayout l, double speed, boolean on, double omega, double volts, int cables, double seconds) {
        if (trip != Trip.NONE) {
            demand = 0.0;
            resetIn -= seconds;
            boolean cool = kelvin < MotorPerformance.MAX_KELVIN - COOL_MARGIN;
            if (trip == Trip.OVERHEAT ? cool : resetIn <= 0.0) {
                trip = Trip.NONE;
                strain = 0.0;
            }
            return;
        }
        double common = MainsVoltage.onCommonScale(volts);
        if (!on || !l.valid() || !MainsVoltage.usable(common)) {
            demand = 0.0;
            strain = 0.0;
            return;
        }
        double target = MotorPerformance.targetOmega(l, speed);
        double input = MotorPerformance.inputWatts(l, speed);
        double wanted = Math.clamp((target - Math.abs(omega)) / l.kind().droop(), 0.0, 1.0) * MainsVoltage.foldback(common);
        double idle = IDLE_FRACTION * input;
        double ramp = l.count(MotorPart.STARTER) > 0 ? SOFT_RAMP_SECONDS : HARD_RAMP_SECONDS;
        demand = Math.min(cableLimit(volts, cables), Math.min(idle + (input - idle) * wanted, demand + input * seconds / ramp));
        // protecoes: o eixo segurado com o motor dando tudo
        boolean full = wanted >= 0.999 && demand >= 0.95 * Math.min(input, cableLimit(volts, cables));
        double floor = (l.kind() == MotorKind.SYNCHRONOUS ? PULLOUT_FRACTION : OVERLOAD_FRACTION) * target;
        strain = full && Math.abs(omega) < floor ? strain + seconds : Math.max(0.0, strain - seconds);
        double limit = l.kind() == MotorKind.SYNCHRONOUS ? PULLOUT_SECONDS : OVERLOAD_SECONDS;
        if (strain > limit) {
            trip(l.kind() == MotorKind.SYNCHRONOUS ? Trip.PULLOUT : Trip.OVERLOAD);
        }
    }

    /** Aquece com a perda do que a rede entregou e esfria para o ar. */
    public void heat(MotorLayout l, double servedWatts, double seconds) {
        if (!l.valid()) {
            kelvin += (MotorPerformance.AIR_KELVIN - kelvin) * Math.min(1.0, seconds / 60.0);
            return;
        }
        double loss = Math.max(0.0, servedWatts) * (1.0 - MotorPerformance.efficiency(l));
        double flow = loss - MotorPerformance.conductance(l) * (kelvin - MotorPerformance.AIR_KELVIN);
        kelvin += flow * seconds / MotorPerformance.heatCapacity(l);
        if (kelvin > MotorPerformance.MAX_KELVIN && trip == Trip.NONE) {
            trip(Trip.OVERHEAT);
        }
    }

    /** Do que chegou da rede, o que vai para o rotor (W). */
    public static double useful(MotorLayout l, double speed, double servedWatts) {
        return Math.max(0.0, servedWatts - IDLE_FRACTION * MotorPerformance.inputWatts(l, speed));
    }

    private void trip(Trip why) {
        trip = why;
        demand = 0.0;
        strain = 0.0;
        resetIn = RESET_SECONDS;
    }
}
