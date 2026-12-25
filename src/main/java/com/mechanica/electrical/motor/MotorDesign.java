package com.mechanica.electrical.motor;

import com.mechanica.physics.power.TorqueSource;

/** Motor eletrico montado por pecas: a carcaca da o tamanho, e o rotor, o jeito dele. */
public record MotorDesign(Casing casing, Rotor rotor) {
    public enum Casing {
        COMPACT(30_000.0),
        INDUSTRIAL(120_000.0);

        private final double watts;

        Casing(double watts) {
            this.watts = watts;
        }

        /** Potencia maxima no eixo (W). */
        public double watts() {
            return watts;
        }
    }

    public enum Rotor {
        /** Barras de cobre: barato, perde mais em calor. */
        COPPER(0.88, 1.0),
        /** Imas: aproveita melhor e arranca com o dobro da forca. */
        MAGNET(0.95, 2.0);

        private final double efficiency;
        private final double grip;

        Rotor(double efficiency, double grip) {
            this.efficiency = efficiency;
            this.grip = grip;
        }

        /** Parte da eletricidade que vira giro. */
        public double efficiency() {
            return efficiency;
        }

        /** Forca de arranque, em relacao ao rotor de cobre. */
        public double grip() {
            return grip;
        }
    }

    private static final double NO_LOAD_OMEGA = 60.0;
    /** Rotacao de trabalho: a das outras maquinas (rad/s). */
    private static final double WORK_OMEGA = 30.0;
    private static final double START = 2.0;

    /** Potencia que ele pede da rede no maximo (W). */
    public double inputWatts() {
        return casing.watts() / rotor.efficiency();
    }

    /** Torque parado (N·m). */
    public double startTorque() {
        return START * rotor.grip() * casing.watts() / WORK_OMEGA;
    }

    public TorqueSource torque() {
        return new TorqueSource(startTorque(), NO_LOAD_OMEGA, 0.5 * startTorque(), rotor.efficiency(), inputWatts());
    }
}
