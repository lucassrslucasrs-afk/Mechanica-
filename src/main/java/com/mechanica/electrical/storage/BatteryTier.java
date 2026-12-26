package com.mechanica.electrical.storage;

/**
 * Niveis tecnologicos de bateria. TODOS os valores sao aproximacoes de GAMEPLAY (escala de minutos de jogo,
 * nao de uma bateria real) e serao rebalanceados nos Modulos 53/54, onde os materiais vanilla de cada nivel
 * (p. ex. cobre/ferro/ouro/diamante com redstone) serao definidos.
 */
public enum BatteryTier {
    /** 1 MJ; descarga ate 2 kW (~8 min a plena potencia). */
    BASIC(new BatterySpec(1.0e6, 1_500.0, 2_000.0, 0.85, 0.90, 12.0, 0.05, 2.0e-7, 20_000.0, 15.0,
            new TemperatureWindow(233.15, 273.15, 318.15, 343.15), 2.0e-4, 0.70)),
    /** 5 MJ; descarga ate 8 kW. */
    ADVANCED(new BatterySpec(5.0e6, 6_000.0, 8_000.0, 0.90, 0.93, 48.0, 0.03, 1.0e-7, 100_000.0, 40.0,
            new TemperatureWindow(233.15, 273.15, 323.15, 348.15), 1.0e-4, 0.70)),
    /** 20 MJ; descarga ate 25 kW. */
    INDUSTRIAL(new BatterySpec(2.0e7, 20_000.0, 25_000.0, 0.94, 0.96, 96.0, 0.01, 5.0e-8, 400_000.0, 120.0,
            new TemperatureWindow(233.15, 273.15, 328.15, 353.15), 5.0e-5, 0.70)),
    /** 400 MJ; descarga ate 3 MW: para naves. */
    CRYSTAL(new BatterySpec(4.0e8, 1.5e6, 3.0e6, 0.97, 0.98, 480.0, 0.001, 1.0e-8, 8.0e6, 6_000.0,
            new TemperatureWindow(233.15, 273.15, 328.15, 353.15), 2.0e-5, 0.70));

    private final BatterySpec spec;

    BatteryTier(BatterySpec spec) {
        this.spec = spec;
    }

    public BatterySpec spec() {
        return spec;
    }
}
