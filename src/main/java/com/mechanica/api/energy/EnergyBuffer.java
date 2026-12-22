package com.mechanica.api.energy;

/**
 * Armazenamento simples de energia que implementa o contrato de {@link IEnergyStorageNode}.
 * Serve de implementacao de referencia e de base para as baterias (Modulo 19). NAO aplica limites de
 * potencia (dependem do intervalo de tempo, definido pelo chamador) nem eficiencia.
 * Nao e thread-safe: acessar apenas da thread de simulacao do servidor.
 */
public final class EnergyBuffer implements IEnergyStorageNode {
    private final EnergyType type;
    private final double capacityJoules;
    private final double maxInputPowerWatts;
    private final double maxOutputPowerWatts;
    private double storedJoules;

    public EnergyBuffer(EnergyType type, double capacityJoules, double initialJoules,
                        double maxInputPowerWatts, double maxOutputPowerWatts) {
        if (type == null) {
            throw new IllegalArgumentException("type obrigatorio");
        }
        requireNonNegativeFinite(capacityJoules, "capacityJoules");
        requireNonNegativeFinite(initialJoules, "initialJoules");
        requireNonNegativeFinite(maxInputPowerWatts, "maxInputPowerWatts");
        requireNonNegativeFinite(maxOutputPowerWatts, "maxOutputPowerWatts");
        if (initialJoules > capacityJoules) {
            throw new IllegalArgumentException("initialJoules > capacityJoules");
        }
        this.type = type;
        this.capacityJoules = capacityJoules;
        this.storedJoules = initialJoules;
        this.maxInputPowerWatts = maxInputPowerWatts;
        this.maxOutputPowerWatts = maxOutputPowerWatts;
    }

    private static void requireNonNegativeFinite(double v, String name) {
        if (!Double.isFinite(v) || v < 0.0) {
            throw new IllegalArgumentException(name + " deve ser finito e >= 0: " + v);
        }
    }

    @Override
    public EnergyType energyType() {
        return type;
    }

    @Override
    public double capacityJoules() {
        return capacityJoules;
    }

    @Override
    public double storedJoules() {
        return storedJoules;
    }

    @Override
    public double maxOutputPowerWatts() {
        return maxOutputPowerWatts;
    }

    @Override
    public double demandPowerWatts() {
        return storedJoules >= capacityJoules ? 0.0 : maxInputPowerWatts;
    }

    @Override
    public double extractEnergy(double joules, boolean simulate) {
        requireNonNegativeFinite(joules, "joules");
        double taken = Math.min(joules, storedJoules);
        if (!simulate) {
            storedJoules -= taken;
        }
        return taken;
    }

    @Override
    public double insertEnergy(double joules, boolean simulate) {
        requireNonNegativeFinite(joules, "joules");
        double accepted = Math.min(joules, capacityJoules - storedJoules);
        if (!simulate) {
            storedJoules += accepted;
        }
        return accepted;
    }
}
