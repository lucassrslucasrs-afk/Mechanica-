package com.mechanica.config;

import com.mechanica.physics.units.Temperature;

/**
 * Copia imutavel e VALIDADA das configuracoes de servidor, usada pelos sistemas de simulacao
 * (evita ler a spec do NeoForge em caminhos quentes). Nao depende de classes do Minecraft.
 *
 * @param ambientTemperatureKelvin temperatura ambiente base em K (sempre > 0)
 */
public record ServerSettings(
        double ambientTemperatureKelvin,
        SimulationDifficulty difficulty,
        int tickBudgetMillis,
        int maxNetworkNodes,
        int offscreenSimulationIntervalTicks,
        int maxStructureBlocks,
        int maxStructureMassTonnes,
        int maxStructureExtentBlocks) {

    public ServerSettings {
        double minK = Temperature.celsiusToKelvin(ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.min());
        double maxK = Temperature.celsiusToKelvin(ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.max());
        if (!(ambientTemperatureKelvin > 0.0) || ambientTemperatureKelvin < minK || ambientTemperatureKelvin > maxK) {
            throw new IllegalArgumentException("Temperatura ambiente fora da faixa: " + ambientTemperatureKelvin + " K");
        }
        if (difficulty == null) {
            throw new IllegalArgumentException("difficulty obrigatoria");
        }
        if (!ConfigLimits.TICK_BUDGET_MILLIS.contains(tickBudgetMillis)) {
            throw new IllegalArgumentException("tickBudgetMillis fora da faixa: " + tickBudgetMillis);
        }
        if (!ConfigLimits.MAX_NETWORK_NODES.contains(maxNetworkNodes)) {
            throw new IllegalArgumentException("maxNetworkNodes fora da faixa: " + maxNetworkNodes);
        }
        if (!ConfigLimits.OFFSCREEN_SIMULATION_INTERVAL_TICKS.contains(offscreenSimulationIntervalTicks)) {
            throw new IllegalArgumentException("offscreenSimulationIntervalTicks fora da faixa: " + offscreenSimulationIntervalTicks);
        }
        if (!ConfigLimits.MAX_STRUCTURE_BLOCKS.contains(maxStructureBlocks)) {
            throw new IllegalArgumentException("maxStructureBlocks fora da faixa: " + maxStructureBlocks);
        }
        if (!ConfigLimits.MAX_STRUCTURE_MASS_TONNES.contains(maxStructureMassTonnes)) {
            throw new IllegalArgumentException("maxStructureMassTonnes fora da faixa: " + maxStructureMassTonnes);
        }
        if (!ConfigLimits.MAX_STRUCTURE_EXTENT_BLOCKS.contains(maxStructureExtentBlocks)) {
            throw new IllegalArgumentException("maxStructureExtentBlocks fora da faixa: " + maxStructureExtentBlocks);
        }
    }

    /** Com os limites padrao de estruturas moveis. */
    public ServerSettings(double ambientTemperatureKelvin, SimulationDifficulty difficulty, int tickBudgetMillis,
                          int maxNetworkNodes, int offscreenSimulationIntervalTicks) {
        this(ambientTemperatureKelvin, difficulty, tickBudgetMillis, maxNetworkNodes, offscreenSimulationIntervalTicks,
                ConfigLimits.MAX_STRUCTURE_BLOCKS.def(), ConfigLimits.MAX_STRUCTURE_MASS_TONNES.def(),
                ConfigLimits.MAX_STRUCTURE_EXTENT_BLOCKS.def());
    }

    public static ServerSettings defaults() {
        return new ServerSettings(
                Temperature.celsiusToKelvin(ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.def()),
                SimulationDifficulty.STANDARD,
                ConfigLimits.TICK_BUDGET_MILLIS.def(),
                ConfigLimits.MAX_NETWORK_NODES.def(),
                ConfigLimits.OFFSCREEN_SIMULATION_INTERVAL_TICKS.def());
    }
}
