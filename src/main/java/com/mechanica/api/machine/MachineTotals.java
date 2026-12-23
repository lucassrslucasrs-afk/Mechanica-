package com.mechanica.api.machine;

/**
 * Contadores de uma maquina desde que foi colocada.
 *
 * @param receivedJoules energia recebida: do eixo ou do combustivel
 * @param usefulJoules parte que virou trabalho; 0 se a maquina nao sabe medir
 * @param jobs trabalhos terminados
 */
public record MachineTotals(double receivedJoules, double usefulJoules, long jobs) {
    public static final MachineTotals ZERO = new MachineTotals(0.0, 0.0, 0L);

    public MachineTotals {
        if (!(receivedJoules >= 0.0) || !Double.isFinite(receivedJoules) || !(usefulJoules >= 0.0) || !Double.isFinite(usefulJoules) || jobs < 0L) {
            throw new IllegalArgumentException("Contadores invalidos: " + receivedJoules + ", " + usefulJoules + ", " + jobs);
        }
    }

    public MachineTotals plus(double received, double useful, long done) {
        return new MachineTotals(receivedJoules + received, usefulJoules + useful, jobs + done);
    }

    /** De 0 a 1; {@code NaN} se nao ha como saber. */
    public double efficiency() {
        return receivedJoules > 0.0 && usefulJoules > 0.0 ? Math.min(1.0, usefulJoules / receivedJoules) : Double.NaN;
    }
}
