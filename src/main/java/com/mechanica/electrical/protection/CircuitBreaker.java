package com.mechanica.electrical.protection;

/**
 * Disjuntor termomagnetico: disparo termico de tempo inverso (sobrecarga) e disparo magnetico instantaneo
 * quando {@code |I| >= magneticMultiple x nominal} (curto-circuito). Rearmavel.
 */
public final class CircuitBreaker implements ProtectiveDevice {
    private final ThermalElement element;
    private final double magneticThresholdAmperes;
    private boolean tripped;

    /**
     * @param magneticMultiple multiplo da corrente nominal para o disparo instantaneo (> 1, tipicamente 5 a 10)
     */
    public CircuitBreaker(double ratingAmperes, double meltEnergyA2s, double coolingTimeConstantSeconds, double magneticMultiple) {
        if (!(magneticMultiple > 1.0) || !Double.isFinite(magneticMultiple)) {
            throw new IllegalArgumentException("magneticMultiple deve ser > 1: " + magneticMultiple);
        }
        this.element = new ThermalElement(ratingAmperes, meltEnergyA2s, coolingTimeConstantSeconds);
        this.magneticThresholdAmperes = magneticMultiple * ratingAmperes;
    }

    @Override
    public double ratingAmperes() {
        return element.rating();
    }

    public double magneticThresholdAmperes() {
        return magneticThresholdAmperes;
    }

    @Override
    public boolean isTripped() {
        return tripped;
    }

    @Override
    public boolean update(double currentAmperes, double dt) {
        if (tripped) {
            return false;
        }
        double i = Math.abs(currentAmperes);
        if (i >= magneticThresholdAmperes || element.update(i, dt)) {
            tripped = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean checkInstantaneous(double currentAmperes) {
        if (!tripped && Math.abs(currentAmperes) >= magneticThresholdAmperes) {
            tripped = true;
            return true;
        }
        return false;
    }

    @Override
    public void reset() {
        tripped = false;
        element.reset();
    }

    @Override
    public double thermalFraction() {
        return tripped ? 1.0 : element.fraction();
    }
}
