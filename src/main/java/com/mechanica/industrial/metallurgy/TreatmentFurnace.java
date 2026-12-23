package com.mechanica.industrial.metallurgy;

import com.mechanica.thermal.ThermalMath;
import com.mechanica.thermal.ThermalSpec;
import com.mechanica.thermal.combustion.Firebox;
import com.mechanica.thermal.combustion.FireboxControl;
import com.mechanica.thermal.combustion.FireboxSpec;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FireboxStatus;
import com.mechanica.thermal.combustion.FuelSupply;

/** Forno de tratamento: aquece a peca, segura a temperatura e resfria do jeito certo. */
public final class TreatmentFurnace {
    public enum Phase {
        EMPTY,
        HEATING,
        SOAKING,
        COOLING,
        DONE
    }

    /** Etapa, temperatura da peca e tempo ja cumprido na temperatura; e o que se salva. */
    public record State(Phase phase, double kelvin, double soakedSeconds) {
        public State {
            if (phase == null || !(kelvin > 0.0) || !(soakedSeconds >= 0.0) || !Double.isFinite(kelvin + soakedSeconds)) {
                throw new IllegalArgumentException("Estado de tratamento invalido");
            }
        }
    }

    /** Folga acima da temperatura de tratamento (K). */
    private static final double OVERSHOOT = 20.0;
    private static final double CHAMBER_CAPACITY = 2_000.0;
    private static final double CHAMBER_LOSS = 3.0;
    /** Resfriamento da peca, em relacao a massa (W/(K·kg)). */
    private static final double AIR_COOLING = 10.0;
    private static final double WATER_COOLING = 150.0;
    private static final double RELEASE_KELVIN = 350.0;
    private static final FireboxSpec FIREBOX = FireboxSpec.withAirRatio(50_000.0, 1.2, 40.0, 1_700.0);

    private final Firebox firebox;
    private State state;
    private FireboxStatus status = FireboxStatus.OFF;

    public TreatmentFurnace(State state, FireboxState fire) {
        this.state = state;
        this.firebox = new Firebox(FIREBOX, fire);
    }

    public State state() {
        return state;
    }

    public FireboxState fireState() {
        return firebox.state();
    }

    public FireboxStatus fireStatus() {
        return status;
    }

    /** Forno e peca, enquanto aquecem juntos (J/K). */
    public static double capacity(double kilograms, double specificHeat) {
        return CHAMBER_CAPACITY + kilograms * specificHeat;
    }

    /** Acima disto (K) o fogo descansa. */
    public static double limitKelvin(HeatTreatment t) {
        return t.soakKelvin() + OVERSHOOT;
    }

    /** Verdadeiro nas etapas em que calor ajuda. */
    public boolean takesHeat() {
        return state.phase() == Phase.HEATING || state.phase() == Phase.SOAKING;
    }

    /** Calor que nao vem do fogo. */
    public void addHeat(double joules, double capacity) {
        state = new State(state.phase(), Math.max(1.0, state.kelvin() + joules / capacity), state.soakedSeconds());
    }

    public void load(double kelvin) {
        if (state.phase() != Phase.EMPTY) {
            throw new IllegalStateException("Forno ocupado");
        }
        state = new State(Phase.HEATING, kelvin, 0.0);
    }

    public void unload(double ambientKelvin) {
        state = new State(Phase.EMPTY, ambientKelvin, 0.0);
    }

    /**
     * @param kilograms massa da peca
     * @param specificHeat dela
     * @param water ha agua encostada no forno
     * @return falso se parou esperando agua
     */
    public boolean tick(HeatTreatment t, double kilograms, double specificHeat, boolean on, boolean water, FuelSupply fuel, double ambientKelvin,
                        double seconds) {
        status = FireboxStatus.OFF;
        switch (state.phase()) {
            case EMPTY, DONE -> {
                return true;
            }
            case HEATING, SOAKING -> {
                double capacity = capacity(kilograms, specificHeat);
                boolean burn = on && state.kelvin() < limitKelvin(t);
                var step = firebox.step(seconds, state.kelvin(), capacity, burn ? FireboxControl.FULL : FireboxControl.OFF, fuel, ambientKelvin);
                status = step.status();
                double now = ThermalMath.temperatureAfter(new ThermalSpec(capacity, CHAMBER_LOSS), state.kelvin(), ambientKelvin, 0.0, seconds)
                        + step.deliveredJoules() / capacity;
                boolean hot = now >= t.soakKelvin();
                double soaked = state.soakedSeconds() + (hot ? seconds : 0.0); // o tempo so conta na temperatura
                state = new State(soaked >= t.soakSeconds() ? Phase.COOLING : hot ? Phase.SOAKING : Phase.HEATING, now, soaked);
                return true;
            }
            case COOLING -> {
                if (t.quench() && !water) {
                    // sem agua a peca fica no forno, quente, ate alguem por
                    return false;
                }
                double now = ThermalMath.temperatureAfter(new ThermalSpec(kilograms * specificHeat, kilograms * (t.quench() ? WATER_COOLING : AIR_COOLING)),
                        state.kelvin(), ambientKelvin, 0.0, seconds);
                state = new State(now <= Math.max(RELEASE_KELVIN, ambientKelvin + 1.0) ? Phase.DONE : Phase.COOLING, now, state.soakedSeconds());
                return true;
            }
        }
        throw new IllegalStateException();
    }
}
