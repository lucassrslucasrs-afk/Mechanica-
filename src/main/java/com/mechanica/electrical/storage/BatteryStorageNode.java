package com.mechanica.electrical.storage;

import com.mechanica.api.energy.EnergyType;
import com.mechanica.api.energy.IEnergyStorageNode;

/**
 * Adaptador mutavel de uma bateria ao contrato {@link IEnergyStorageNode} do Modulo 05 (joules por chamada).
 * Cada chamada representa uma troca durante um tick de {@code tickSeconds}: a potencia e a energia dividida
 * pelo tick, sujeita ao limite de potencia, a temperatura, ao tipo de conexao, a capacidade e as eficiencias
 * (entra {@code eta_c} da energia, sai {@code 1/eta_d} do armazenamento).
 *
 * <p>Efeitos de tempo (autodescarga e relaxamento termico) so ocorrem em {@link #tick()}, uma vez por tick.
 * Nao e thread-safe.
 */
public final class BatteryStorageNode implements IEnergyStorageNode {
    private final EnergyType type;
    private final BatterySpec spec;
    private final PortMode mode;
    private final double tickSeconds;
    private BatteryState state;
    private double ambientKelvin;

    public BatteryStorageNode(EnergyType type, BatterySpec spec, BatteryState initial, PortMode mode,
                              double tickSeconds, double ambientKelvin) {
        if (type == null || spec == null || initial == null || mode == null) {
            throw new IllegalArgumentException("type, spec, initial e mode sao obrigatorios");
        }
        if (!(tickSeconds > 0.0) || !Double.isFinite(tickSeconds) || !Double.isFinite(ambientKelvin)) {
            throw new IllegalArgumentException("tickSeconds e ambientKelvin invalidos");
        }
        this.type = type;
        this.spec = spec;
        this.state = initial;
        this.mode = mode;
        this.tickSeconds = tickSeconds;
        this.ambientKelvin = ambientKelvin;
    }

    public BatteryState state() {
        return state;
    }

    public void setAmbientKelvin(double kelvin) {
        this.ambientKelvin = kelvin;
    }

    /** Avanca os efeitos passivos (autodescarga, temperatura) por um tick. */
    public void tick() {
        state = Battery.step(spec, state, 0.0, mode, tickSeconds, ambientKelvin, 0.0, true).newState();
    }

    @Override
    public EnergyType energyType() {
        return type;
    }

    @Override
    public double maxOutputPowerWatts() {
        return mode == PortMode.INPUT_ONLY ? 0.0 : Battery.maxDischargePower(spec, state);
    }

    @Override
    public double demandPowerWatts() {
        if (mode == PortMode.OUTPUT_ONLY || Battery.stateOfCharge(spec, state) >= 1.0) {
            return 0.0;
        }
        return Battery.maxChargePower(spec, state);
    }

    @Override
    public double capacityJoules() {
        return Battery.usableCapacityJoules(spec, state);
    }

    @Override
    public double storedJoules() {
        return state.storedJoules();
    }

    @Override
    public double extractEnergy(double joules, boolean simulate) {
        requireNonNegativeFinite(joules);
        if (joules == 0.0) {
            return 0.0;
        }
        BatteryStep s = Battery.step(spec, state, joules / tickSeconds, mode, tickSeconds, ambientKelvin, 0.0, false);
        if (!simulate) {
            state = s.newState();
        }
        return s.acceptedPowerWatts() * tickSeconds;
    }

    @Override
    public double insertEnergy(double joules, boolean simulate) {
        requireNonNegativeFinite(joules);
        if (joules == 0.0) {
            return 0.0;
        }
        BatteryStep s = Battery.step(spec, state, -joules / tickSeconds, mode, tickSeconds, ambientKelvin, 0.0, false);
        if (!simulate) {
            state = s.newState();
        }
        return 0.0 - s.acceptedPowerWatts() * tickSeconds;
    }

    private static void requireNonNegativeFinite(double v) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException("joules deve ser finito e >= 0: " + v);
        }
    }
}
