package com.mechanica.structures.vehicle;

/** Temperatura e desgaste de um motor montado por pecas. Quente demais, ele perde forca para se proteger e se gasta depressa. */
public final class EngineHealth {
    /** A partir daqui o motor comeca a perder forca (K). */
    public static final double HOT_KELVIN = 383.15;
    /** Trocar os pistoes so vale a pena a partir deste desgaste. */
    public static final double REPAIRABLE = 0.1;
    /** Desgaste em que o painel avisa. */
    public static final double WORN = 0.5;
    private static final double MAX_KELVIN = 1_000.0;
    /** Faixa em que a protecao vai de toda a forca ate a minima (K). */
    private static final double PROTECTION_RANGE = 20.0;
    private static final double LEAST_POWER = 0.35;
    private static final double SPECIFIC_HEAT = 500.0;
    /** Trabalhando sempre no maximo, os pistoes acabam em quatro horas. */
    private static final double LIFE_SECONDS = 4.0 * 3600.0;
    /** Vinte graus acima do limite, em dez minutos. */
    private static final double HOT_LIFE_SECONDS = 600.0;
    private static final double WORN_POWER_LOSS = 0.3;
    private static final double WORN_THIRST = 0.4;

    private final EngineSize size;
    private double kelvin;
    private double wear;

    public EngineHealth(EngineSize size, double kelvin, double wear) {
        if (!valid(kelvin, wear)) {
            throw new IllegalArgumentException("Motor invalido: " + kelvin + " K, desgaste " + wear);
        }
        this.size = size;
        this.kelvin = kelvin;
        this.wear = wear;
    }

    public static boolean valid(double kelvin, double wear) {
        return kelvin > 0.0 && kelvin <= MAX_KELVIN && wear >= 0.0 && wear <= 1.0;
    }

    public double kelvin() {
        return kelvin;
    }

    /** 0 = pistoes novos, 1 = acabados. */
    public double wear() {
        return wear;
    }

    public boolean hot() {
        return size.needsCare() && kelvin > HOT_KELVIN;
    }

    /** Parte da potencia que o motor consegue dar agora. */
    public double power() {
        if (!size.needsCare()) {
            return 1.0;
        }
        double protection = 1.0 - (1.0 - LEAST_POWER) * Math.max(0.0, kelvin - HOT_KELVIN) / PROTECTION_RANGE;
        return Math.max(LEAST_POWER, protection) * (1.0 - WORN_POWER_LOSS * wear);
    }

    /** Quantas vezes mais carvao um motor gasto usa. */
    public double thirst() {
        return 1.0 + WORN_THIRST * wear;
    }

    /** Combustivel gasto por segundo (W), com os pistoes como estao. */
    public double fuelWatts(double load) {
        return size.fuelWatts(load) * thirst();
    }

    /**
     * @param load parte da potencia em uso; negativo = desligado
     * @param radiators calor que os radiadores ligados levam por grau (W/K)
     */
    public void step(double load, double radiators, double ambientKelvin, double seconds) {
        if (!size.needsCare()) {
            return;
        }
        boolean on = load >= 0.0;
        double cooling = size.airCooling() + radiators;
        double capacity = size.massKg() * SPECIFIC_HEAT;
        double rest = ambientKelvin + (on ? size.heatWatts(load) * thirst() / cooling : 0.0);
        kelvin = Math.min(MAX_KELVIN, rest + (kelvin - rest) * Math.exp(-cooling * seconds / capacity)); // conta exata: vale para qualquer passo
        if (on) {
            double excess = Math.max(0.0, kelvin - HOT_KELVIN) / PROTECTION_RANGE;
            wear = Math.min(1.0, wear + seconds * (load / LIFE_SECONDS + excess / HOT_LIFE_SECONDS));
        }
    }

    /** Pistoes novos. */
    public void repair() {
        wear = 0.0;
    }
}
