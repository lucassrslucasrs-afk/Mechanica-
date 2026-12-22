package com.mechanica.thermal.combustion;

/**
 * Uma unidade (item) de combustivel.
 *
 * @param energyJoules energia total liberavel (J, > 0)
 */
public record FuelSpec(FuelKind kind, double energyJoules) {
    /**
     * Potencia atribuida a fornalha vanilla (W): converte tempo de queima em energia. Valor de GAMEPLAY, unico ponto
     * de ajuste. Por ser proporcional ao tempo vanilla, preserva a relacao de valor entre todos os combustiveis.
     */
    public static final double VANILLA_FURNACE_WATTS = 50_000.0;
    private static final double SECONDS_PER_TICK = 0.05;

    public FuelSpec {
        if (kind == null) {
            throw new IllegalArgumentException("kind obrigatorio");
        }
        if (!(energyJoules > 0.0) || !Double.isFinite(energyJoules)) {
            throw new IllegalArgumentException("energyJoules deve ser > 0 e finito: " + energyJoules);
        }
    }

    /** Combustivel a partir do tempo de queima vanilla em ticks (carvao = 1600). */
    public static FuelSpec ofBurnTicks(FuelKind kind, int ticks) {
        return new FuelSpec(kind, ticks * SECONDS_PER_TICK * VANILLA_FURNACE_WATTS);
    }
}
