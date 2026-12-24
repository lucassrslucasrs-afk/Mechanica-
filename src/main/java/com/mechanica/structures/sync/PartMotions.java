package com.mechanica.structures.sync;

/**
 * Pecas que se mexem num veiculo, no cliente. O servidor manda um numero por peca: rotacao (rad/s) de helices e rodas, ou angulo (rad)
 * de superficies moveis. Entre um envio e outro as rotacoes continuam e os angulos se aproximam do ultimo valor.
 */
public final class PartMotions {
    /** Pecas de uma estrutura do maior tamanho permitido. */
    public static final int MAX_PARTS = 32_768;
    private static final double TICK_SECONDS = 0.05;
    /** Parte do caminho ate o angulo novo andada por tick. */
    private static final double APPROACH = 0.35;

    private final boolean[] spins;
    private final double[] target;
    private final double[] previous;
    private final double[] current;

    /** @param spins por peca: verdadeiro se gira sem parar, falso se so inclina */
    public PartMotions(boolean[] spins) {
        this.spins = spins.clone();
        this.target = new double[spins.length];
        this.previous = new double[spins.length];
        this.current = new double[spins.length];
    }

    /** Ignora uma mensagem que nao e desta estrutura. */
    public void receive(float[] values) {
        if (values.length != target.length) {
            return;
        }
        for (int i = 0; i < values.length; i++) {
            target[i] = Float.isFinite(values[i]) ? values[i] : 0.0;
        }
    }

    public void tick() {
        for (int i = 0; i < target.length; i++) {
            previous[i] = current[i];
            current[i] += spins[i] ? target[i] * TICK_SECONDS : APPROACH * (target[i] - current[i]);
        }
    }

    /** Rotacao (rad/s) ou, nas pecas que nao giram, o ultimo valor recebido; zero para {@code part} negativo. */
    public double latest(int part) {
        return part < 0 || part >= target.length ? 0.0 : target[part];
    }

    /** Angulo (rad) para desenhar; zero para {@code part} negativo. */
    public double angle(int part, double partialTick) {
        return part < 0 || part >= current.length ? 0.0 : previous[part] + (current[part] - previous[part]) * partialTick;
    }
}
