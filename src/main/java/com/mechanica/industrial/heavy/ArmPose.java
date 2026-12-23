package com.mechanica.industrial.heavy;

/**
 * Onde esta a ponta de um braco, em volta do eixo em que ele gira.
 *
 * @param turn giro em torno de "cima" (rad); 0 = eixo +Z, crescendo para +X
 * @param reach distancia horizontal do eixo (m)
 * @param height altura em relacao ao bloco da maquina (m)
 * @param grip cacamba ou gancho: 0 = aberto, 1 = fechado
 */
public record ArmPose(double turn, double reach, double height, double grip) {
    public static final int VALUES = 4;

    public ArmPose {
        if (!Double.isFinite(turn + reach + height + grip)) {
            throw new IllegalArgumentException("Pose nao finita");
        }
    }

    /** Pose de um ponto. */
    public static ArmPose at(double x, double height, double z, double grip) {
        return new ArmPose(Math.atan2(x, z), Math.hypot(x, z), height, grip);
    }

    public ArmPose withHeight(double h) {
        return new ArmPose(turn, reach, h, grip);
    }

    public ArmPose withGrip(double g) {
        return new ArmPose(turn, reach, height, g);
    }

    /** Pose entre esta e a outra, girando pelo lado mais curto. */
    public ArmPose mix(ArmPose to, double fraction) {
        return new ArmPose(turn + Math.IEEEremainder(to.turn - turn, 2.0 * Math.PI) * fraction, reach + (to.reach - reach) * fraction,
                height + (to.height - height) * fraction, grip + (to.grip - grip) * fraction);
    }

    /** Caminho ate a outra pose (m): o maior dos movimentos, porque o braco os faz juntos. */
    public double distance(ArmPose to) {
        double arc = Math.abs(Math.IEEEremainder(to.turn - turn, 2.0 * Math.PI)) * Math.max(reach, to.reach);
        return Math.max(arc, Math.max(Math.abs(to.reach - reach), Math.abs(to.height - height)));
    }

    public float[] toArray() {
        return new float[] {(float) turn, (float) reach, (float) height, (float) grip};
    }

    public static ArmPose of(float[] v) {
        if (v.length != VALUES) {
            throw new IllegalArgumentException("Pose com " + v.length + " valores");
        }
        return new ArmPose(v[0], v[1], v[2], v[3]);
    }
}
