package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;

/**
 * Bloco com funcao num veiculo.
 *
 * @param facing para onde aponta; so a helice de lado e o jato precisam dele, o resto segue a frente do veiculo
 * @param upright asa em pe: deriva ou leme
 * @param spec medidas de uma helice, roda ou motor; nulo nas outras pecas
 */
public record VehicleBlock(Kind kind, Face facing, boolean upright, PartSpec spec) {
    public enum Kind {
        ENGINE,
        PROPELLER,
        WING,
        CONTROL_SURFACE,
        WHEEL,
        ENVELOPE,
        COCKPIT,
        /** Leva o volante ate as rodas. */
        STEERING_ROD,
        /** Caixa de direcao: passa os comandos como uma barra e faz as rodas virarem mais. */
        STEERING_BOX,
        /** Eixo de direcao: so liga pelas pontas, e aponta para {@code facing}. */
        STEERING_SHAFT,
        /** Terminal de direcao: a roda de dentro da curva vira mais que a de fora. */
        TIE_ROD,
        /** Leme de barco. */
        RUDDER,
        /** Tanque de lastro de submarino. */
        BALLAST,
        /** Giroscopio: gira a nave sem empurrar nada. */
        GYRO,
        /** Estrutura de sustentacao de esteira: as rodas encostadas nela aguentam mais. */
        TRACK_FRAME,
        /** Articulacao: o que esta na frente dela se mexe. */
        JOINT,
        /** Peca de um circuito de oleo. */
        HYDRAULIC,
        /** Enche as bolsas da suspensao a ar. */
        COMPRESSOR;

        /** Verdadeiro se tem uma peca que se mexe enquanto o veiculo anda. */
        public boolean moves() {
            return this == PROPELLER || this == CONTROL_SURFACE || this == WHEEL || this == ENGINE || this == RUDDER || this == GYRO || this == COMPRESSOR;
        }

        /** Verdadeiro se acompanha o volante. */
        public boolean steers() {
            return this == WHEEL || this == COCKPIT;
        }

        /** Verdadeiro se nao pega vento como um bloco inteiro: a conta da peca ja inclui, ou, na barra, e quase nada. */
        public boolean hasOwnDrag() {
            return this == PROPELLER || this == WING || this == CONTROL_SURFACE || this == RUDDER || linksSteering();
        }

        /** Leva os comandos do painel adiante. */
        public boolean linksSteering() {
            return this == STEERING_ROD || this == STEERING_BOX || this == STEERING_SHAFT || this == TIE_ROD;
        }
    }

    public VehicleBlock {
        boolean measured = kind == Kind.PROPELLER ? (spec instanceof PropellerSize || spec instanceof RotorSpec) && facing != null
                : kind == Kind.WHEEL ? spec instanceof WheelSpec : kind == Kind.ENGINE ? spec instanceof EngineSize size && (size.thrust() == 0.0 || facing != null) : kind == Kind.JOINT ? spec instanceof JointSpec && facing != null : kind == Kind.HYDRAULIC ? spec instanceof HydraulicSpec : (kind == Kind.WING || kind == Kind.CONTROL_SURFACE) && spec != null ? spec instanceof WingSpec w && (w.tiltRad() == 0.0 || facing != null && !upright) : spec == null && (kind != Kind.STEERING_SHAFT || facing != null);
        if (kind == null || !measured) {
            throw new IllegalArgumentException("Peca invalida: " + kind + ", " + facing + ", " + spec);
        }
    }

    /** Rodas e motores saem na medida comum. */
    public static VehicleBlock of(Kind kind) {
        return new VehicleBlock(kind, null, false, kind == Kind.WHEEL ? WheelSpec.DEFAULT : kind == Kind.ENGINE ? EngineSize.STANDARD : null);
    }

    public static VehicleBlock wheel(WheelSpec spec) {
        return new VehicleBlock(Kind.WHEEL, null, false, spec);
    }

    public static VehicleBlock engine(EngineSize size) {
        return new VehicleBlock(Kind.ENGINE, null, false, size);
    }

    /** @param facing para onde a entrada de ar aponta */
    public static VehicleBlock jet(EngineSize size, Face facing) {
        return new VehicleBlock(Kind.ENGINE, facing, false, size);
    }

    /** @param push para onde empurra */
    public static VehicleBlock thruster(EngineSize size, Face push) {
        return new VehicleBlock(Kind.ENGINE, push, false, size);
    }

    /** @param along uma das pontas */
    public static VehicleBlock steeringShaft(Face along) {
        return new VehicleBlock(Kind.STEERING_SHAFT, along, false, null);
    }

    /** @param facing para onde fica a parte que se mexe */
    public static VehicleBlock joint(JointSpec spec, Face facing) {
        return new VehicleBlock(Kind.JOINT, facing, false, spec);
    }

    /** Leva os comandos do painel adiante. */
    boolean links() {
        return kind.linksSteering() || spec instanceof JointSpec j && j.kind().passes() || spec instanceof HydraulicSpec h && h.part().steers();
    }

    public static VehicleBlock hydraulic(HydraulicSpec spec) {
        return new VehicleBlock(Kind.HYDRAULIC, null, false, spec);
    }

    /** So para helices. */
    Rotor propeller() {
        return (Rotor) spec;
    }

    /** So para rodas. */
    public WheelSpec wheel() {
        return (WheelSpec) spec;
    }

    /** Potencia (W); zero se nao e um motor. */
    double watts() {
        return spec instanceof EngineSize e ? e.watts() : 0.0;
    }

    /** Forca do motor na arrancada, em relacao a um comum. */
    double grip() {
        return spec instanceof EngineSize e ? e.grip() : 0.0;
    }

    public static VehicleBlock propeller(Face facing, PropellerSize size) {
        return new VehicleBlock(Kind.PROPELLER, facing, false, size);
    }

    /** Cubo com pas avulsas. */
    public static VehicleBlock rotor(Face facing, RotorSpec spec) {
        return new VehicleBlock(Kind.PROPELLER, facing, false, spec);
    }

    public static VehicleBlock wing(Kind kind, boolean upright) {
        return new VehicleBlock(kind, null, upright, null);
    }

    /** Asa inclinada: diedro, cauda em V. @param facing para onde aponta o bordo de ataque */
    public static VehicleBlock wing(Kind kind, Face facing, double tiltRad) {
        return new VehicleBlock(kind, facing, false, tiltRad == 0.0 ? null : new WingSpec(tiltRad));
    }

    /** Qualquer asa, estragada ou nao. */
    public static VehicleBlock wing(Kind kind, boolean upright, Face facing, double tiltRad, boolean torn) {
        double tilt = upright ? 0.0 : tiltRad;
        return tilt == 0.0 && !torn ? new VehicleBlock(kind, null, upright, null) : new VehicleBlock(kind, facing, upright, new WingSpec(tilt, torn));
    }

    /** Asa rasgada ou torta. */
    public boolean torn() {
        return spec instanceof WingSpec w && w.torn();
    }

    /** Inclinacao da asa (rad), zero se reta ou em pe. */
    public double tilt() {
        return spec instanceof WingSpec w ? w.tiltRad() : 0.0;
    }
}
