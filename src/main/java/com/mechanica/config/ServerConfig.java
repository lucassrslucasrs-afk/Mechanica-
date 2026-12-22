package com.mechanica.config;

import com.mechanica.physics.units.Temperature;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Configuracoes de servidor (mechanica-server.toml, sincronizadas com os clientes pelo NeoForge).
 * Todos os intervalos vem de {@link ConfigLimits}, impedindo estados fisicos impossiveis.
 */
public final class ServerConfig {
    private ServerConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.push("simulation");
    }

    public static final ModConfigSpec.DoubleValue AMBIENT_TEMPERATURE_CELSIUS = BUILDER
            .comment("Temperatura ambiente base em graus Celsius (convertida para Kelvin internamente).")
            .defineInRange("ambientTemperatureCelsius",
                    ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.def(),
                    ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.min(),
                    ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.max());

    public static final ModConfigSpec.EnumValue<SimulationDifficulty> DIFFICULTY = BUILDER
            .comment("Dificuldade da simulacao (desgaste e perdas). Nao altera as leis fisicas nem a conservacao de energia.")
            .defineEnum("difficulty", SimulationDifficulty.STANDARD);

    static {
        BUILDER.pop().push("processing");
    }

    public static final ModConfigSpec.IntValue TICK_BUDGET_MILLIS = BUILDER
            .comment("Orcamento maximo de tempo por tick (ms) para a simulacao industrial.")
            .defineInRange("tickBudgetMillis",
                    ConfigLimits.TICK_BUDGET_MILLIS.def(),
                    ConfigLimits.TICK_BUDGET_MILLIS.min(),
                    ConfigLimits.TICK_BUDGET_MILLIS.max());

    public static final ModConfigSpec.IntValue MAX_NETWORK_NODES = BUILDER
            .comment("Maximo de nos por rede (mecanica, eletrica, termica, fluidos).")
            .defineInRange("maxNetworkNodes",
                    ConfigLimits.MAX_NETWORK_NODES.def(),
                    ConfigLimits.MAX_NETWORK_NODES.min(),
                    ConfigLimits.MAX_NETWORK_NODES.max());

    static {
        BUILDER.pop().push("structures");
    }

    public static final ModConfigSpec.IntValue MAX_STRUCTURE_BLOCKS = BUILDER
            .comment("Maximo de blocos em uma estrutura movel.")
            .defineInRange("maxBlocks",
                    ConfigLimits.MAX_STRUCTURE_BLOCKS.def(),
                    ConfigLimits.MAX_STRUCTURE_BLOCKS.min(),
                    ConfigLimits.MAX_STRUCTURE_BLOCKS.max());

    public static final ModConfigSpec.IntValue MAX_STRUCTURE_MASS_TONNES = BUILDER
            .comment("Massa maxima de uma estrutura movel, em toneladas.")
            .defineInRange("maxMassTonnes",
                    ConfigLimits.MAX_STRUCTURE_MASS_TONNES.def(),
                    ConfigLimits.MAX_STRUCTURE_MASS_TONNES.min(),
                    ConfigLimits.MAX_STRUCTURE_MASS_TONNES.max());

    public static final ModConfigSpec.IntValue MAX_STRUCTURE_EXTENT_BLOCKS = BUILDER
            .comment("Maior dimensao de uma estrutura movel, em blocos.")
            .defineInRange("maxExtentBlocks",
                    ConfigLimits.MAX_STRUCTURE_EXTENT_BLOCKS.def(),
                    ConfigLimits.MAX_STRUCTURE_EXTENT_BLOCKS.min(),
                    ConfigLimits.MAX_STRUCTURE_EXTENT_BLOCKS.max());

    static {
        BUILDER.pop().push("performance");
    }

    public static final ModConfigSpec.IntValue OFFSCREEN_SIMULATION_INTERVAL_TICKS = BUILDER
            .comment("Intervalo (ticks) de simulacao de redes sem jogadores por perto. 1 = sem reducao.")
            .defineInRange("offscreenSimulationIntervalTicks",
                    ConfigLimits.OFFSCREEN_SIMULATION_INTERVAL_TICKS.def(),
                    ConfigLimits.OFFSCREEN_SIMULATION_INTERVAL_TICKS.min(),
                    ConfigLimits.OFFSCREEN_SIMULATION_INTERVAL_TICKS.max());

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** Le os valores atuais da spec. So chamar com a config carregada (lanca IllegalStateException caso contrario). */
    static ServerSettings snapshot() {
        return new ServerSettings(
                Temperature.celsiusToKelvin(AMBIENT_TEMPERATURE_CELSIUS.getAsDouble()),
                DIFFICULTY.get(),
                TICK_BUDGET_MILLIS.getAsInt(),
                MAX_NETWORK_NODES.getAsInt(),
                OFFSCREEN_SIMULATION_INTERVAL_TICKS.getAsInt(),
                MAX_STRUCTURE_BLOCKS.getAsInt(),
                MAX_STRUCTURE_MASS_TONNES.getAsInt(),
                MAX_STRUCTURE_EXTENT_BLOCKS.getAsInt());
    }
}
