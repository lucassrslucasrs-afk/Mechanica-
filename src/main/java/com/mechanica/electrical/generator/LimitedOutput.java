package com.mechanica.electrical.generator;

import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.physics.electrical.SourceModel;

/**
 * Fonte que entrega no maximo uma potencia que muda (o vento, o sol): tensao firme pouco acima da nominal, com a resistencia
 * interna acertada a cada passo para que o que sai nao passe do que ha. Com pouca carga a tensao sobe ate a dela e nada sobra;
 * com carga demais, a resistencia cresce e a tensao da rede cede, como num painel de verdade. Nunca recebe energia.
 */
public final class LimitedOutput {
    /** Tensao sem carga (V). */
    static final double VOLTS = 126.0;
    /** Abaixo disto (W) a fonte sai da rede. */
    static final double MIN_WATTS = 1.0;
    private static final double MIN_OHMS = 0.005;
    private static final double MAX_OHMS = 1.0e6;
    /** Mudanca de resistencia que vale refazer a conta da rede. */
    private static final double STEP = 0.02;

    private SourceModel source;
    private double ohms = Double.NaN;
    private double watts;

    public SourceModel source() {
        return source;
    }

    /** Potencia entregue na ultima conta (W). */
    public double watts() {
        return watts;
    }

    /** Resistencia em que a potencia maxima sai com a tensao nominal. */
    static double rated(double maxWatts) {
        return Math.clamp((VOLTS - MainsVoltage.NOMINAL) * MainsVoltage.NOMINAL / maxWatts, MIN_OHMS, MAX_OHMS);
    }

    /**
     * @param maxWatts o que ha para dar agora (W)
     * @param volts tensao da rede nos terminais
     * @param amperes corrente que saiu (positiva saindo)
     * @return verdadeiro se a fonte mudou (quem chama a repassa para a rede)
     */
    public boolean update(double maxWatts, double volts, double amperes) {
        watts = source == null ? 0.0 : Math.max(0.0, volts * amperes);
        if (!(maxWatts >= MIN_WATTS) || volts > MainsVoltage.MAX) {
            boolean was = source != null;
            source = null;
            ohms = Double.NaN;
            return was;
        }
        double next;
        if (source == null || Double.isNaN(ohms)) {
            next = rated(maxWatts);
        } else if (watts > maxWatts) {
            next = ohms * Math.min(2.0, watts / maxWatts); // passou: aperta
        } else if (volts < VOLTS - 0.5) {
            next = ohms * Math.max(0.5, Math.sqrt(Math.max(watts, MIN_WATTS) / maxWatts)); // sobrou e ha quem queira: solta
            next = Math.max(next, rated(maxWatts) * 0.25);
        } else {
            next = ohms;
        }
        next = Math.clamp(next, MIN_OHMS, MAX_OHMS);
        if (source == null || Math.abs(next - ohms) > STEP * ohms) {
            ohms = next;
            source = new SourceModel(VOLTS, ohms);
            return true;
        }
        return false;
    }
}
