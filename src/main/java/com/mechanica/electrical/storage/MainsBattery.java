package com.mechanica.electrical.storage;

import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.physics.electrical.SourceModel;

/**
 * Bateria ligada direto na rede do jogo: carrega quando a rede tem mais tensao que ela e descarrega quando tem menos. Celulas em
 * serie levam qualquer {@link BatteryTier} a tensao da rede.
 */
public final class MainsBattery {
    private static final double BANK_VOLTS = 115.0;
    /** Queda de tensao a plena potencia, em relacao a nominal. */
    private static final double SAG = 0.05;
    /** Na rede comum a tensao baixa limita o que passa por ela (W). */
    private static final double MAX_WATTS = 100_000.0;
    private static final double MARGIN = 0.5;
    /** Quanto a resistencia se corrige por passo quando a corrente passa do limite. */
    private static final double RELIEF = 0.5;

    private final BatterySpec spec;
    private final double ownOhms;
    private BatteryState state;
    private SourceModel source;
    private double ohms;
    private double watts;
    private BatteryLimit limit = BatteryLimit.NONE;

    public MainsBattery(BatteryTier tier, BatteryState state) {
        this.spec = bank(tier.spec());
        this.state = state;
        this.ownOhms = spec.internalResistanceOhms();
        this.ohms = ownOhms;
    }

    /** A mesma energia, na tensao da rede. */
    public static BatterySpec bank(BatterySpec s) {
        return new BatterySpec(s.capacityJoules(), Math.min(MAX_WATTS, s.maxChargePowerWatts()), Math.min(MAX_WATTS, s.maxDischargePowerWatts()), s.chargeEfficiency(), s.dischargeEfficiency(),
                BANK_VOLTS, SAG * BANK_VOLTS * BANK_VOLTS / Math.min(MAX_WATTS, s.maxDischargePowerWatts()), s.selfDischargePerSecond(), s.thermalMassJPerK(),
                s.coolingWattsPerKelvin(), s.window(), s.fadePerEquivalentCycle(), s.endOfLifeHealth());
    }

    public BatterySpec spec() {
        return spec;
    }

    public BatteryState state() {
        return state;
    }

    public SourceModel source() {
        return source;
    }

    /** Potencia no ultimo passo: positiva entregando, negativa carregando. */
    public double watts() {
        return watts;
    }

    public BatteryLimit limit() {
        return limit;
    }

    /** Gasta, ou quente ou fria demais: nao carrega nem entrega. */
    public boolean stopped() {
        return Battery.isWornOut(spec, state) || spec.window().powerFactor(state.temperatureKelvin()) == 0.0;
    }

    public BatteryActivity activity(BatteryActivity before) {
        return BatteryActivity.of(watts, spec.maxDischargePowerWatts(), stopped(), before);
    }

    public double charge() {
        return Battery.stateOfCharge(spec, state);
    }

    /** Calor vindo de fora, ou tirado se negativo (J). */
    public void addHeat(double joules) {
        state = new BatteryState(state.storedJoules(), Math.max(1.0, state.temperatureKelvin() + joules / spec.thermalMassJPerK()), state.health(),
                state.throughputJoules());
    }

    /**
     * @param volts tensao da rede na bateria
     * @param amperes corrente que ela entregou; negativa se recebeu
     */
    public void update(double volts, double amperes, double ambientKelvin, double seconds) {
        double asked = source == null ? 0.0 : source.emfVolts() * amperes;
        double heat = source == null ? 0.0 : amperes * amperes * source.internalResistanceOhms();
        BatteryStep step = Battery.step(spec, state, asked, PortMode.BIDIRECTIONAL, seconds, ambientKelvin, heat);
        state = step.newState();
        watts = step.acceptedPowerWatts();
        limit = step.limit();
        double emf = Battery.openCircuitVoltage(spec, charge());
        boolean gives = Battery.maxDischargePower(spec, state) > 0.0 && state.storedJoules() > 0.0;
        boolean takes = Battery.maxChargePower(spec, state) > 0.0 && charge() < 1.0;
        boolean charging = source == null ? volts > emf + MARGIN : amperes < 0.0;
        if (volts > MainsVoltage.MAX || (charging ? !takes : !gives)) {
            source = null;
            ohms = ownOhms;
            return;
        }
        double cap = (charging ? Battery.maxChargePower(spec, state) : Battery.maxDischargePower(spec, state)) / emf;
        double needed = Math.abs(emf - volts) / cap;
        ohms = source == null ? Math.max(ownOhms, needed) : Math.max(ownOhms, ohms + RELIEF * (Math.max(ownOhms, needed) - ohms));
        SourceModel next = new SourceModel(emf, ohms);
        if (source == null || Math.abs(next.emfVolts() - source.emfVolts()) > 1.0e-3 * emf || Math.abs(ohms - source.internalResistanceOhms()) > 1.0e-2 * ohms) {
            source = next;
        }
    }
}
