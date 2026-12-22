package com.mechanica.electrical.storage;

import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.materials.wear.ComponentCondition;

/**
 * Fisica das baterias (funcoes puras sobre {@link BatterySpec} e {@link BatteryState}).
 *
 * <p>Convencao de sinal da potencia: positiva = descarga (entregue a rede), negativa = carga (absorvida).
 * Em cada passo: autodescarga exponencial, limite de potencia com derating termico, energia armazenada
 * {@code +eta_c·P} (carga) ou {@code -P/eta_d} (descarga), perdas viram calor, temperatura relaxa
 * exponencialmente para o ambiente, e a saude cai com a energia movimentada (mais rapido a quente).
 */
public final class Battery {
    /** Tensao em circuito aberto vai de 0,9 a 1,1 da nominal (aproximacao linear em funcao do estado de carga). */
    public static final double OCV_MIN_FRACTION = 0.9;
    public static final double OCV_SPAN_FRACTION = 0.2;

    private Battery() {}

    public static double usableCapacityJoules(BatterySpec spec, BatteryState state) {
        return spec.capacityJoules() * state.health();
    }

    /** Estado de carga em [0, 1] em relacao a capacidade util atual. */
    public static double stateOfCharge(BatterySpec spec, BatteryState state) {
        return Math.min(1.0, state.storedJoules() / usableCapacityJoules(spec, state));
    }

    public static double openCircuitVoltage(BatterySpec spec, double stateOfCharge) {
        double soc = Math.max(0.0, Math.min(1.0, stateOfCharge));
        return spec.nominalVoltage() * (OCV_MIN_FRACTION + OCV_SPAN_FRACTION * soc);
    }

    /** Equivalente de Thevenin para a rede eletrica no estado atual. */
    public static SourceModel sourceModel(BatterySpec spec, BatteryState state) {
        return new SourceModel(openCircuitVoltage(spec, stateOfCharge(spec, state)), spec.internalResistanceOhms());
    }

    public static boolean isWornOut(BatterySpec spec, BatteryState state) {
        return state.health() <= spec.endOfLifeHealth();
    }

    /** Desgaste normalizado: 0 = nova, 1 = fim de vida (saude = endOfLifeHealth). */
    public static double wear(BatterySpec spec, BatteryState state) {
        return Math.min(1.0, (1.0 - state.health()) / (1.0 - spec.endOfLifeHealth()));
    }

    public static ComponentCondition condition(BatterySpec spec, BatteryState state) {
        return ComponentCondition.classify(wear(spec, state));
    }

    public static double maxDischargePower(BatterySpec spec, BatteryState state) {
        return isWornOut(spec, state) ? 0.0 : spec.maxDischargePowerWatts() * spec.window().powerFactor(state.temperatureKelvin());
    }

    public static double maxChargePower(BatterySpec spec, BatteryState state) {
        return isWornOut(spec, state) ? 0.0 : spec.maxChargePowerWatts() * spec.window().powerFactor(state.temperatureKelvin());
    }

    /** Temperatura em {@code dt} s com aquecimento constante {@code heatWatts}, em torno de {@code ambientKelvin}. */
    public static double relaxTemperature(BatterySpec spec, double temperatureKelvin, double heatWatts, double ambientKelvin, double dt) {
        double h = spec.coolingWattsPerKelvin();
        if (h == 0.0) {
            return temperatureKelvin + heatWatts * dt / spec.thermalMassJPerK();
        }
        double steady = ambientKelvin + heatWatts / h;
        return steady + (temperatureKelvin - steady) * Math.exp(-h * dt / spec.thermalMassJPerK());
    }

    /**
     * Passo completo (energia, perdas, autodescarga, termica e envelhecimento).
     *
     * @param requestedPowerWatts potencia pedida (+ descarga, - carga)
     * @param mode tipo de conexao
     * @param ambientKelvin temperatura ambiente
     * @param extraHeatWatts calor adicional (ex.: I²·r_interna quando acoplada a rede), >= 0
     */
    public static BatteryStep step(BatterySpec spec, BatteryState state, double requestedPowerWatts, PortMode mode,
                                   double dt, double ambientKelvin, double extraHeatWatts) {
        return step(spec, state, requestedPowerWatts, mode, dt, ambientKelvin, extraHeatWatts, true);
    }

    /**
     * Como {@link #step(BatterySpec, BatteryState, double, PortMode, double, double, double)}; com
     * {@code passive == false} nao aplica autodescarga nem relaxamento termico (so a troca de energia),
     * para adaptadores que chamam varias vezes por tick.
     */
    public static BatteryStep step(BatterySpec spec, BatteryState state, double requestedPowerWatts, PortMode mode,
                                   double dt, double ambientKelvin, double extraHeatWatts, boolean passive) {
        if (!Double.isFinite(requestedPowerWatts) || !(dt > 0.0) || !Double.isFinite(dt)
                || !Double.isFinite(ambientKelvin) || !(extraHeatWatts >= 0.0) || !Double.isFinite(extraHeatWatts)) {
            throw new IllegalArgumentException("Argumentos invalidos para o passo da bateria");
        }
        double usable = usableCapacityJoules(spec, state);
        double stored = state.storedJoules();
        if (passive) {
            stored *= Math.exp(-spec.selfDischargePerSecond() * dt);
        }
        stored = Math.min(stored, usable);

        double accepted = 0.0; // + descarga, - carga
        double loss = 0.0;
        BatteryLimit limit = BatteryLimit.NONE;
        double newStored = stored;
        double moved = 0.0;

        if (requestedPowerWatts != 0.0) {
            boolean discharge = requestedPowerWatts > 0.0;
            double request = Math.abs(requestedPowerWatts);
            if (isWornOut(spec, state)) {
                limit = BatteryLimit.WORN_OUT;
            } else if (spec.window().powerFactor(state.temperatureKelvin()) == 0.0) {
                limit = BatteryLimit.TEMPERATURE;
            } else if (discharge && mode == PortMode.INPUT_ONLY || !discharge && mode == PortMode.OUTPUT_ONLY) {
                limit = BatteryLimit.PORT_MODE;
            } else if (discharge) {
                double cap = maxDischargePower(spec, state);
                double energyCap = stored * spec.dischargeEfficiency() / dt;
                double p = Math.min(request, Math.min(cap, energyCap));
                if (energyCap <= 0.0) {
                    limit = BatteryLimit.EMPTY;
                } else if (p < request) {
                    limit = energyCap < Math.min(request, cap) ? BatteryLimit.CAPACITY : BatteryLimit.POWER;
                }
                accepted = p;
                moved = p * dt / spec.dischargeEfficiency();
                newStored = stored - moved;
                loss = p * (1.0 / spec.dischargeEfficiency() - 1.0);
            } else {
                double cap = maxChargePower(spec, state);
                double room = Math.max(0.0, usable - stored);
                double roomCap = room / (spec.chargeEfficiency() * dt);
                double p = Math.min(request, Math.min(cap, roomCap));
                if (roomCap <= 0.0) {
                    limit = BatteryLimit.FULL;
                } else if (p < request) {
                    limit = roomCap < Math.min(request, cap) ? BatteryLimit.CAPACITY : BatteryLimit.POWER;
                }
                accepted = 0.0 - p; // evita -0.0 quando nada e aceito
                moved = p * spec.chargeEfficiency() * dt;
                newStored = stored + moved;
                loss = p * (1.0 - spec.chargeEfficiency());
            }
        }
        newStored = Math.max(0.0, Math.min(usable, newStored));

        double temperature = state.temperatureKelvin();
        if (passive) {
            temperature = relaxTemperature(spec, temperature, loss + extraHeatWatts, ambientKelvin, dt);
        } else {
            temperature += (loss + extraHeatWatts) * dt / spec.thermalMassJPerK();
        }
        double equivalentCycles = moved / (2.0 * spec.capacityJoules());
        double fade = spec.fadePerEquivalentCycle() * equivalentCycles * spec.window().agingFactor(temperature);
        double health = Math.max(spec.endOfLifeHealth() * 0.5, state.health() - fade);
        health = Math.min(1.0, health);
        BatteryState next = new BatteryState(newStored, temperature, health, state.throughputJoules() + moved);
        return new BatteryStep(next, accepted, loss, limit);
    }
}
