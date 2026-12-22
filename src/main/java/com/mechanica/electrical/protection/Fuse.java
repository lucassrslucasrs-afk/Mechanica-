package com.mechanica.electrical.protection;

/**
 * Fusivel: elemento termico de tempo inverso, de uso unico. Depois de queimado so volta com {@link #replace()}
 * (substituicao do fusivel, que consome o item). Nao tem atuacao magnetica propria: correntes de curto fazem o
 * elemento termico fundir em milissegundos.
 */
public final class Fuse implements ProtectiveDevice {
    private final ThermalElement element;
    private boolean blown;

    /**
     * @param ratingAmperes corrente nominal (A)
     * @param meltEnergyA2s energia de fusao I²t a frio acima da nominal (A²·s)
     * @param coolingTimeConstantSeconds constante de tempo de resfriamento do elemento (s)
     */
    public Fuse(double ratingAmperes, double meltEnergyA2s, double coolingTimeConstantSeconds) {
        this.element = new ThermalElement(ratingAmperes, meltEnergyA2s, coolingTimeConstantSeconds);
    }

    @Override
    public double ratingAmperes() {
        return element.rating();
    }

    @Override
    public boolean isTripped() {
        return blown;
    }

    @Override
    public boolean update(double currentAmperes, double dt) {
        if (blown) {
            return false;
        }
        if (element.update(Math.abs(currentAmperes), dt)) {
            blown = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean checkInstantaneous(double currentAmperes) {
        return false;
    }

    @Override
    public void reset() {
        throw new UnsupportedOperationException("Fusivel queimado nao rearma: use replace()");
    }

    /** Troca o fusivel por um novo. */
    public void replace() {
        blown = false;
        element.reset();
    }

    @Override
    public double thermalFraction() {
        return blown ? 1.0 : element.fraction();
    }
}
