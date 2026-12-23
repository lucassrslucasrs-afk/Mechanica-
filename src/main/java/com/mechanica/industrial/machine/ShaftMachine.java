package com.mechanica.industrial.machine;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.mechanical.NodeState;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;
import java.util.Map;

/**
 * Maquina movida por eixo. Tem uma embreagem propria: so pesa no eixo quando ha o que fazer, entao gira livre ate pegar
 * velocidade. Material mais resistente pesa mais.
 */
public final class ShaftMachine {
    /** Peso no eixo com material muito mole, em relacao ao nominal. */
    private static final double MIN_LOAD = 0.3;
    /** Parte do torque que nao depende da velocidade. */
    private static final double DRY_FRACTION = 0.4;

    private final double ratedOmega;
    private final Machine machine;
    private LoadProfile load;

    /** @param ratedOmega rotacao nominal (rad/s) */
    public ShaftMachine(MachineSpec spec, double ratedOmega, MachineStatus status) {
        if (!(ratedOmega > 0.0) || !Double.isFinite(ratedOmega)) {
            throw new IllegalArgumentException("Rotacao nominal invalida: " + ratedOmega);
        }
        this.ratedOmega = ratedOmega;
        this.machine = new Machine(spec, status);
    }

    public Machine machine() {
        return machine;
    }

    /** Carga a aplicar no eixo depois do ultimo tick; nula com a embreagem solta. */
    public LoadProfile load() {
        return load;
    }

    /** @param shaft estado do no da maquina depois do ultimo passo da rede, com a carga de {@link #load} */
    public MachineStep tick(MachineWork work, NodeState shaft, double ambientKelvin, double wearMultiplier, double seconds) {
        MachineEnvironment env = new MachineEnvironment(
                Map.of(Quantity.ROTATION_SPEED, Rotation.radPerSecondToRpm(Math.abs(shaft.omega()))), Map.of(), ambientKelvin, wearMultiplier);
        double received = load == null ? 0.0 : Math.max(0.0, -shaft.powerWatts()) * seconds;
        MachineStep step = machine.tick(env, work, received, seconds);
        // sem energia, mas com o resto pronto: e hora de engatar
        boolean ready = step.state() == MachineState.OPERATING || step.issue().kind() == MachineIssue.Kind.LOW_POWER;
        MachineWork.Job job = ready ? work.next().filter(j -> machine.refuse(j, work).isEmpty()).orElse(null) : null;
        load = job == null ? null : profile(job);
        return step;
    }

    private LoadProfile profile(MachineWork.Job job) {
        double hardness = Double.isInfinite(machine.spec().strengthPascals()) ? 0.0
                : job.strengthPascals() / machine.spec().strengthPascals();
        double torque = (MIN_LOAD + (1.0 - MIN_LOAD) * hardness) * machine.spec().ratedWatts() / ratedOmega;
        return new LoadProfile(DRY_FRACTION * torque, (1.0 - DRY_FRACTION) * torque / ratedOmega, 0.0);
    }
}
