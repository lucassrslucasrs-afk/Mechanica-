package com.mechanica.thermal.combustion;

import com.mechanica.thermal.transfer.HeatTransferMath;
import com.mechanica.thermal.transfer.ThermalNetwork;

/**
 * Fornalha: queima itens e aquece um corpo. A chama cede calor como uma corrente de gas quente, entao o rendimento
 * cai conforme o corpo esquenta e o corpo nunca passa da temperatura da chama.
 *
 * <p>Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class Firebox {
    /** Itens que podem ser consumidos num unico passo; limita o trabalho com combustiveis minusculos. */
    public static final int MAX_ITEMS_PER_STEP = 64;
    /** Fracao do passo desprezada como arredondamento. */
    private static final double TIME_EPSILON = 1.0e-12;

    private final FireboxSpec spec;
    private FuelKind kind;
    private double remaining;
    private boolean cutOff;

    public Firebox(FireboxSpec spec, FireboxState state) {
        if (spec == null || state == null) {
            throw new IllegalArgumentException("spec e state obrigatorios");
        }
        this.spec = spec;
        this.kind = state.kind();
        this.remaining = state.remainingJoules();
        this.cutOff = state.cutOff();
    }

    public FireboxSpec spec() {
        return spec;
    }

    public FireboxState state() {
        return new FireboxState(kind, remaining, cutOff);
    }

    /**
     * Queima durante {@code seconds} e entrega o calor ao corpo da rede, como a potencia dele neste intervalo (a
     * fornalha passa a ser dona de {@code setHeatPower} do corpo). Chamar {@code network.advance(seconds)} em seguida.
     */
    public CombustionStep heat(ThermalNetwork network, int bodyId, double seconds, FireboxControl control,
                               FuelSupply supply, double airKelvin) {
        CombustionStep s = step(seconds, network.temperature(bodyId), network.heatCapacity(bodyId), control, supply, airKelvin);
        network.setHeatPower(bodyId, Math.max(0.0, s.deliveredJoules()) / seconds);
        if (s.deliveredJoules() < 0.0) {
            network.addHeat(bodyId, s.deliveredJoules());
        }
        return s;
    }

    /**
     * Um intervalo de queima sobre um corpo a {@code bodyKelvin}. As demais trocas do corpo nao participam do calculo;
     * usar passos curtos perante a constante de tempo dele.
     */
    public CombustionStep step(double seconds, double bodyKelvin, double bodyCapacityJPerK, FireboxControl control,
                               FuelSupply supply, double airKelvin) {
        FireboxSpec.requirePositive(seconds, "seconds");
        FireboxSpec.requirePositive(bodyKelvin, "bodyKelvin");
        FireboxSpec.requirePositive(bodyCapacityJPerK, "bodyCapacityJPerK");
        FireboxSpec.requirePositive(airKelvin, "airKelvin");
        Tally t = new Tally(bodyKelvin);
        double left = seconds;
        FireboxStatus blocked = null;
        while (left > TIME_EPSILON * seconds) {
            blocked = blockedBy(t.body, control, supply);
            if (blocked != null || (kind == null && t.items >= MAX_ITEMS_PER_STEP)) {
                break;
            }
            if (kind == null) {
                FuelSpec next = supply.peek().orElseThrow();
                supply.take();
                kind = next.kind();
                remaining = next.energyJoules();
                t.items++;
            }
            left -= kind.burns() ? burn(t, left, bodyCapacityJPerK, control, airKelvin)
                    : contact(t, left, bodyCapacityJPerK, control);
        }
        FireboxStatus status = t.fuel == 0.0 && blocked != null ? blocked
                : blocked == FireboxStatus.OVERHEAT_CUTOFF ? blocked
                : t.unburnt > 0.0 ? FireboxStatus.SMOKING : FireboxStatus.BURNING;
        return new CombustionStep(status, t.fuel, t.delivered, t.fuel - t.unburnt - t.delivered, t.unburnt,
                t.source, t.airRatio, t.items);
    }

    /** Motivo para nao queimar agora, ou nulo. Nunca consome combustivel. */
    private FireboxStatus blockedBy(double body, FireboxControl control, FuelSupply supply) {
        cutOff = body >= spec.maxOperatingKelvin()
                || (cutOff && body > FireboxSpec.RESTART_FRACTION * spec.maxOperatingKelvin());
        if (cutOff) {
            return FireboxStatus.OVERHEAT_CUTOFF;
        }
        if (control.feed() == 0.0) {
            return FireboxStatus.OFF;
        }
        FuelKind next = kind != null ? kind : supply.peek().map(FuelSpec::kind).orElse(null);
        if (next == null) {
            return FireboxStatus.NO_FUEL;
        }
        if (next.burns()) {
            return control.air() == 0.0 ? FireboxStatus.NO_AIR : null;
        }
        return next.contactKelvin() <= body ? FireboxStatus.SOURCE_TOO_COLD : null;
    }

    /** Queima o item em uso; retorna o tempo gasto (s). */
    private double burn(Tally t, double seconds, double capacity, FireboxControl control, double airKelvin) {
        double fuelWatts = control.feed() * spec.maxFuelWatts();
        double air = control.air() * spec.maxAirKgPerS();
        double flame = CombustionMath.flameTemperature(kind, air, fuelWatts, airKelvin);
        double conductance = HeatTransferMath.coolantStream(CombustionMath.gasFlow(kind, air, fuelWatts),
                CombustionMath.GAS_SPECIFIC_HEAT, spec.heatTransferWPerK());
        double burnOut = remaining / fuelWatts;
        double toLimit = timeToLimit(t.body, flame, conductance, capacity);
        double time = Math.min(seconds, Math.min(burnOut, toLimit));
        double fuel = time == burnOut ? remaining : fuelWatts * time;
        double heat = -capacity * (flame - t.body) * Math.expm1(-conductance * time / capacity);
        t.source = flame;
        t.airRatio = CombustionMath.airRatio(air, fuelWatts);
        t.unburnt += fuel * (1.0 - CombustionMath.burntFraction(t.airRatio));
        spend(t, fuel, heat, capacity, time == toLimit);
        return time;
    }

    /** Lava: so perde a energia que o corpo recebe. */
    private double contact(Tally t, double seconds, double capacity, FireboxControl control) {
        double source = kind.contactKelvin();
        double limitWatts = control.feed() * spec.maxFuelWatts();
        // a potencia maxima vale enquanto o corpo esta frio; depois manda a diferenca de temperatura
        double conductance = Math.min(spec.heatTransferWPerK(), limitWatts / (source - t.body));
        double toLimit = timeToLimit(t.body, source, conductance, capacity);
        double time = Math.min(seconds, toLimit);
        double heat = -capacity * (source - t.body) * Math.expm1(-conductance * time / capacity);
        if (heat >= remaining) {
            time *= remaining / heat;
            heat = remaining;
        }
        t.source = source;
        t.airRatio = 0.0;
        spend(t, heat, heat, capacity, time == toLimit);
        return time;
    }

    /** Segundos ate o corpo chegar a temperatura de corte; infinito se a fonte nao o leva ate la. */
    private double timeToLimit(double body, double source, double conductance, double capacity) {
        double limit = spec.maxOperatingKelvin();
        return source <= limit ? Double.POSITIVE_INFINITY
                : capacity / conductance * Math.log((source - body) / (source - limit));
    }

    private void spend(Tally t, double fuel, double heat, double capacity, boolean reachedLimit) {
        t.fuel += fuel;
        t.delivered += heat;
        t.body = reachedLimit ? spec.maxOperatingKelvin() : t.body + heat / capacity;
        remaining -= fuel;
        if (!(remaining > 0.0)) {
            remaining = 0.0;
            kind = null;
        }
    }

    private static final class Tally {
        double body;
        double fuel;
        double delivered;
        double unburnt;
        double source;
        double airRatio;
        int items;

        Tally(double body) {
            this.body = body;
        }
    }
}
