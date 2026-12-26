package com.mechanica.electrical.generator;

import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.physics.electrical.SourceModel;

/** Reator ligado na rede do jogo: tensao firme, que cede quando pedem mais do que ele da ali. Nunca recebe energia. */
public final class ReactorOutput {
    /** Na rede comum a tensao baixa limita o que sai dele (W). */
    public static final double MAX_WATTS = 60_000.0;
    private static final double VOLTS = 124.0;
    /** Resistencia em que ele da tudo com a tensao um pouco abaixo da nominal. */
    private static final double OWN_OHMS = 0.01;
    private static final double RELIEF = 0.5;

    private SourceModel source;
    private double ohms = OWN_OHMS;

    /** Nula parado. */
    public SourceModel source() {
        return source;
    }

    /**
     * @param volts tensao da rede nele
     * @param amperes corrente que ele entregou; negativa se recebeu
     * @return energia gasta por segundo (W)
     */
    public double update(boolean fuelled, double volts, double amperes) {
        double watts = source == null ? 0.0 : Math.max(0.0, source.emfVolts() * amperes);
        if (!fuelled || volts > MainsVoltage.MAX || source != null && amperes < 0.0 || source == null && volts > VOLTS) {
            source = null;
            ohms = OWN_OHMS;
            return watts;
        }
        double needed = (VOLTS - volts) * VOLTS / MAX_WATTS;
        double next = Math.max(OWN_OHMS, source == null ? OWN_OHMS : ohms + RELIEF * (Math.max(OWN_OHMS, needed) - ohms));
        if (source == null || Math.abs(next - ohms) > 0.01 * ohms) {
            ohms = next;
            source = new SourceModel(VOLTS, ohms);
        }
        return watts;
    }
}
