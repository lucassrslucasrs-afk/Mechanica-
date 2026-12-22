package com.mechanica.mechanical;

import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.TorqueSource;

/**
 * Descricao de um no da rede (eixo, engrenagem, maquina). Um no pode ser passivo, fonte, carga ou ambos,
 * e pode ter inercia e atrito proprios.
 *
 * @param source fonte de torque ou {@code null}
 * @param inputPowerWatts potencia de entrada da fonte, vinda da rede de energia (>= 0)
 * @param driveSign +1 ou -1: sentido do eixo em que a fonte aplica torque positivo
 * @param load carga ou {@code null}
 * @param inertiaKgM2 momento de inercia do no em torno do seu eixo (kg·m², >= 0)
 * @param friction atrito do no ou {@code null}
 */
public record NodeSpec(TorqueSource source, double inputPowerWatts, int driveSign, LoadProfile load,
                       double inertiaKgM2, Friction friction) {
    public NodeSpec {
        if (!(inputPowerWatts >= 0.0) || !Double.isFinite(inputPowerWatts)) {
            throw new IllegalArgumentException("inputPowerWatts invalido: " + inputPowerWatts);
        }
        if (driveSign != 1 && driveSign != -1) {
            throw new IllegalArgumentException("driveSign deve ser +1 ou -1: " + driveSign);
        }
        if (!(inertiaKgM2 >= 0.0) || !Double.isFinite(inertiaKgM2)) {
            throw new IllegalArgumentException("inertiaKgM2 invalido: " + inertiaKgM2);
        }
    }

    public NodeSpec(TorqueSource source, double inputPowerWatts, int driveSign, LoadProfile load) {
        this(source, inputPowerWatts, driveSign, load, 0.0, null);
    }

    public static NodeSpec passive() {
        return new NodeSpec(null, 0.0, 1, null);
    }

    public static NodeSpec source(TorqueSource source, double inputPowerWatts, int driveSign) {
        if (source == null) {
            throw new IllegalArgumentException("source obrigatoria");
        }
        return new NodeSpec(source, inputPowerWatts, driveSign, null);
    }

    public static NodeSpec load(LoadProfile load) {
        if (load == null) {
            throw new IllegalArgumentException("load obrigatoria");
        }
        return new NodeSpec(null, 0.0, 1, load);
    }

    public NodeSpec withInputPower(double watts) {
        return new NodeSpec(source, watts, driveSign, load, inertiaKgM2, friction);
    }

    public NodeSpec withLoad(LoadProfile newLoad) {
        return new NodeSpec(source, inputPowerWatts, driveSign, newLoad, inertiaKgM2, friction);
    }

    public NodeSpec withInertia(double inertia) {
        return new NodeSpec(source, inputPowerWatts, driveSign, load, inertia, friction);
    }

    public NodeSpec withFriction(Friction newFriction) {
        return new NodeSpec(source, inputPowerWatts, driveSign, load, inertiaKgM2, newFriction);
    }

    /** Carga mais atrito, somados em um unico perfil resistente; {@code null} se nao ha nenhum. */
    LoadProfile effectiveLoad() {
        if (load == null && friction == null) {
            return null;
        }
        double stat = (load == null ? 0.0 : load.staticTorque()) + (friction == null ? 0.0 : friction.coulombTorque());
        double visc = (load == null ? 0.0 : load.viscous()) + (friction == null ? 0.0 : friction.viscousCoefficient());
        double quad = load == null ? 0.0 : load.quadratic();
        return new LoadProfile(stat, visc, quad);
    }
}
