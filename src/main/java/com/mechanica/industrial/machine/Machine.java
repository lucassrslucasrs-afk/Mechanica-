package com.mechanica.industrial.machine;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.machine.MachineTotals;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.materials.component.ComponentKind;
import com.mechanica.materials.strength.StructuralStatus;
import com.mechanica.materials.wear.WearInputs;
import com.mechanica.materials.wear.WearModel;
import com.mechanica.materials.wear.WearState;
import com.mechanica.thermal.ThermalMath;
import java.util.Map;
import java.util.Optional;

/**
 * Parte comum de toda maquina: decide se pode trabalhar, esquenta e se desgasta. Maquinas de lote usam {@link #tick};
 * as continuas (motores, bombas) chamam {@link #check} e depois {@link #operated}.
 *
 * <p>Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class Machine {
    /** Lotes por tick, no maximo: limita o trabalho com receitas minusculas. */
    public static final int MAX_JOBS_PER_TICK = 16;

    private final MachineSpec spec;
    private boolean on;
    private double throttle;
    private double kelvin;
    private boolean tripped;
    private String job;
    private double progress;
    private WearState wear;
    private MachineTotals totals;

    public Machine(MachineSpec spec, MachineStatus status) {
        this.spec = spec;
        this.on = status.on();
        this.throttle = status.throttle();
        this.kelvin = status.kelvin();
        this.tripped = status.tripped();
        this.job = status.job();
        this.progress = status.progressJoules();
        this.wear = status.wear();
        this.totals = status.totals();
    }

    public MachineSpec spec() {
        return spec;
    }

    public MachineStatus status() {
        return new MachineStatus(on, throttle, kelvin, tripped, job, progress, wear, totals);
    }

    public boolean isOn() {
        return on;
    }

    /** Ritmo pedido, de 0 a 1. */
    public double throttle() {
        return throttle;
    }

    public double kelvin() {
        return kelvin;
    }

    public WearState wear() {
        return wear;
    }

    public MachineTotals totals() {
        return totals;
    }

    /** Soma aos contadores. As maquinas de lote ja fazem isto em {@link #tick}. */
    public void count(double receivedJoules, double usefulJoules, long jobs) {
        totals = totals.plus(receivedJoules, usefulJoules, jobs);
    }

    /** Potencia maxima agora: nominal, no ritmo pedido (W). */
    public double targetWatts() {
        return throttle * spec.ratedWatts();
    }

    // ---------- comandos ----------

    public void setOn(boolean value) {
        requireControl(MachineControl.SWITCH);
        on = value;
    }

    public void setThrottle(double value) {
        requireControl(MachineControl.THROTTLE);
        if (!(value >= 0.0 && value <= 1.0)) {
            throw new IllegalArgumentException("throttle fora de [0, 1]: " + value);
        }
        throttle = value;
    }

    private void requireControl(MachineControl c) {
        if (!spec.controls().contains(c)) {
            throw new UnsupportedOperationException("Maquina sem o comando " + c);
        }
    }

    /** Manutencao: retira desgaste. */
    public void repair(double wearReduction) {
        wear = WearModel.repair(wear, wearReduction);
    }

    // ---------- verificacao ----------

    /** Primeiro motivo para nao trabalhar, do mais grave ao menos; vazio se pode. Nao olha entrada, saida nem energia. */
    public Optional<MachineIssue> check(MachineEnvironment env) {
        if (spec.wear() != null && wear.effectiveWear() >= 1.0) {
            return issue(MachineIssue.Kind.WORN_OUT);
        }
        if (!on || throttle == 0.0) {
            return issue(MachineIssue.Kind.SWITCHED_OFF);
        }
        if (spec.thermal() != null) {
            double max = spec.thermal().maxKelvin();
            tripped = kelvin > max || (tripped && kelvin > MachineThermal.RESTART_FRACTION * max);
            if (tripped) {
                return issue(MachineIssue.Kind.TOO_HOT);
            }
        }
        for (Map.Entry<ComponentKind, Integer> need : spec.components().entrySet()) {
            if (env.installed().getOrDefault(need.getKey(), 0) < need.getValue()) {
                return issue(MachineIssue.Kind.MISSING_COMPONENT);
            }
        }
        for (OperatingCondition c : spec.conditions()) {
            Double value = c.quantity() == Quantity.TEMPERATURE && spec.thermal() != null && !env.readings().containsKey(c.quantity())
                    ? Double.valueOf(kelvin) : env.readings().get(c.quantity());
            if (value == null || !(value >= c.min())) {
                return Optional.of(MachineIssue.condition(c, true));
            }
            if (value > c.max()) {
                return Optional.of(MachineIssue.condition(c, false));
            }
        }
        return Optional.empty();
    }

    private static Optional<MachineIssue> issue(MachineIssue.Kind kind) {
        return Optional.of(MachineIssue.of(kind));
    }

    // ---------- trabalho ----------

    /**
     * Um tick de maquina de lote.
     *
     * @param availableJoules energia que a rede oferece neste tick; so {@code usedJoules} do resultado e gasto
     */
    public MachineStep tick(MachineEnvironment env, MachineWork work, double availableJoules, double seconds) {
        if (!(availableJoules >= 0.0) || !Double.isFinite(availableJoules) || !(seconds > 0.0) || !Double.isFinite(seconds)) {
            throw new IllegalArgumentException("Tick invalido: " + availableJoules + " J, " + seconds + " s");
        }
        Optional<MachineIssue> stop = check(env);
        double budget = Math.min(availableJoules, targetWatts() * seconds);
        double left = budget;
        double fraction = 0.0;
        int completed = 0;
        if (stop.isEmpty()) {
            // falta de material ou de espaco e mais util de avisar do que falta de energia
            Optional<MachineWork.Job> first = work.next();
            stop = first.isEmpty() ? issue(MachineIssue.Kind.NO_INPUT) : refuse(first.get(), work);
        }
        if (stop.isEmpty() && (budget == 0.0 || budget < spec.minPowerFraction() * spec.ratedWatts() * seconds)) {
            stop = issue(MachineIssue.Kind.LOW_POWER);
        }
        double efficiency = spec.wear() == null ? 1.0 : WearModel.efficiencyMultiplier(wear);
        while (stop.isEmpty() && left > 0.0 && completed < MAX_JOBS_PER_TICK) {
            Optional<MachineWork.Job> next = work.next();
            stop = next.isEmpty() ? issue(MachineIssue.Kind.NO_INPUT) : refuse(next.get(), work);
            if (stop.isPresent()) {
                break;
            }
            MachineWork.Job j = next.get();
            if (!j.id().equals(job)) {
                job = j.id();
                progress = 0.0;
            }
            double needed = Math.max(0.0, j.joules() - progress) / efficiency; // gasta, o desgaste desperdica energia
            if (needed > left) {
                progress += left * efficiency;
                left = 0.0;
                fraction = progress / j.joules();
            } else {
                left -= needed;
                progress = 0.0;
                job = "";
                work.complete(j);
                completed++;
            }
        }
        double used = budget - left;
        count(availableJoules, used * efficiency, completed);
        operated(env, used / seconds, used / (spec.ratedWatts() * seconds), seconds);
        if (used > 0.0) {
            return new MachineStep(MachineState.OPERATING, null, used, fraction, completed);
        }
        MachineIssue why = stop.orElseGet(() -> MachineIssue.of(MachineIssue.Kind.LOW_POWER));
        return MachineStep.stopped(why, work.next().filter(j -> j.id().equals(job)).map(j -> progress / j.joules()).orElse(0.0));
    }

    /** Motivo para nao fazer este lote, ou vazio. */
    Optional<MachineIssue> refuse(MachineWork.Job j, MachineWork work) {
        Optional<MachineIssue> own = work.refusal(j);
        if (own.isPresent()) {
            return own;
        }
        if (j.massKg() > spec.batchKg()) {
            return issue(MachineIssue.Kind.TOO_MUCH_MATERIAL);
        }
        if (j.strengthPascals() > spec.strengthPascals()) {
            return issue(MachineIssue.Kind.TOO_HARD);
        }
        return work.hasRoom(j) ? Optional.empty() : issue(MachineIssue.Kind.OUTPUT_FULL);
    }

    /**
     * Aquecimento e desgaste de um tick. Chamar sempre, inclusive parada: e quando ela esfria.
     *
     * @param usedWatts potencia usada
     * @param loadRatio carga em relacao a nominal; acima de 1 = sobrecarga
     */
    public void operated(MachineEnvironment env, double usedWatts, double loadRatio, double seconds) {
        if (spec.thermal() != null) {
            double heat = usedWatts * spec.thermal().heatFraction() * Math.max(1.0, loadRatio);
            kelvin = ThermalMath.temperatureAfter(spec.thermal().body(), kelvin, env.ambientKelvin(), heat, seconds);
        }
        if (spec.wear() != null && loadRatio > 0.0) {
            double max = spec.thermal() == null ? Double.MAX_VALUE : spec.thermal().maxKelvin();
            wear = WearModel.advance(wear, spec.wear(), new WearInputs(loadRatio, 1.0, kelvin, max, 1.0, 1.0,
                    WearModel.REFERENCE_WEAR_RESISTANCE, StructuralStatus.NOMINAL, env.wearMultiplier(), 0.0), seconds);
        }
    }
}
