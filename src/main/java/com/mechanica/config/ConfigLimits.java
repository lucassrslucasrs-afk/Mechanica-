package com.mechanica.config;

/**
 * Unica fonte dos limites e padroes de configuracao. As specs do NeoForge e as validacoes
 * ({@link ServerSettings}) usam estes mesmos valores. Valores marcados "gameplay" sao aproximacoes
 * de jogabilidade (nao constantes fisicas) e serao revistos no Modulo 54.
 */
public final class ConfigLimits {
    private ConfigLimits() {}

    public record IntRange(int min, int def, int max) {
        public IntRange {
            if (min > def || def > max) {
                throw new IllegalArgumentException("Faixa invalida: " + min + " <= " + def + " <= " + max);
            }
        }

        public boolean contains(int v) {
            return v >= min && v <= max;
        }
    }

    public record DoubleRange(double min, double def, double max) {
        public DoubleRange {
            if (!(min <= def && def <= max)) {
                throw new IllegalArgumentException("Faixa invalida: " + min + " <= " + def + " <= " + max);
            }
        }

        public boolean contains(double v) {
            return v >= min && v <= max;
        }
    }

    // --- Servidor: simulacao ---
    /** Temperatura ambiente base em °C (gameplay). Minimo bem acima do zero absoluto. */
    public static final DoubleRange AMBIENT_TEMPERATURE_CELSIUS = new DoubleRange(-50.0, 20.0, 60.0);

    // --- Servidor: limites de processamento (gameplay) ---
    /** Orcamento de tempo por tick para simulacao, em ms. Um tick do jogo dura 50 ms. */
    public static final IntRange TICK_BUDGET_MILLIS = new IntRange(1, 10, 40);
    /** Maximo de nos por rede (mecanica/eletrica/termica/fluidos). */
    public static final IntRange MAX_NETWORK_NODES = new IntRange(16, 4096, 65536);

    // --- Servidor: estruturas moveis (gameplay) ---
    /** Maximo de blocos numa estrutura movel. */
    public static final IntRange MAX_STRUCTURE_BLOCKS = new IntRange(16, 2048, 32768);
    /** Massa maxima de uma estrutura movel, em toneladas (um bloco de ferro macico tem ~7,9 t). */
    public static final IntRange MAX_STRUCTURE_MASS_TONNES = new IntRange(10, 10_000, 1_000_000);
    /** Maior dimensao de uma estrutura movel, em blocos. */
    public static final IntRange MAX_STRUCTURE_EXTENT_BLOCKS = new IntRange(4, 64, 256);

    // --- Servidor: desempenho (gameplay) ---
    /** Intervalo, em ticks, de simulacao de redes sem jogador por perto. 1 = sem reducao. */
    public static final IntRange OFFSCREEN_SIMULATION_INTERVAL_TICKS = new IntRange(1, 20, 200);

    // --- Cliente: visualizacao (gameplay/UX) ---
    /** Distancia maxima, em blocos, para animar componentes. */
    public static final IntRange ANIMATION_DISTANCE_BLOCKS = new IntRange(8, 48, 128);
    /** Opacidade dos paineis de HUD. */
    public static final DoubleRange HUD_OPACITY = new DoubleRange(0.1, 0.8, 1.0);
}
