package com.mechanica.structures.vehicle;

import com.mechanica.structures.selection.GridPos;
import com.mechanica.mechanical.grid.Differential;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Caminho da forca de um ou mais motores ate as rodas.
 *
 * @param watts potencia que chega as rodas
 * @param maxForce empurrao maximo na arrancada (N): menor quanto mais rapida a relacao das engrenagens
 * @param maxSpeed velocidade em que o motor chega ao limite de giros (m/s)
 * @param wheels rodas ligadas, pelo indice em {@link VehicleParts#wheels}
 * @param jammed as engrenagens se contradizem: nada gira
 * @param turns rotacao de cada bloco (rad/s) por m/s do veiculo
 * @param shares parte da forca de cada roda, na ordem de {@code wheels}
 * @param splits diferenciais no caminho
 * @param overload torque do motor na arrancada em relacao ao que a peca mais fraca do caminho aguenta; {@code maxForce} ja vem cortado
 */
public record DriveLine(double watts, double maxForce, double maxSpeed, List<Integer> wheels, boolean jammed, Map<GridPos, Double> turns, List<Double> shares,
                        List<Split> splits, double overload) {
    /**
     * Um diferencial.
     *
     * @param left rodas de um lado, pela posicao em {@link DriveLine#wheels}
     */
    public record Split(Differential kind, List<Integer> left, List<Integer> right) {
        public Split {
            left = List.copyOf(left);
            right = List.copyOf(right);
        }
    }

    /** Perto do limite de giros a forca some aos poucos, nesta parte final da velocidade. */
    private static final double FADE = 0.1;
    /** Abaixo disso (m/s) a potencia nao limita a forca. */
    private static final double CREEP = 1.0;

    public DriveLine {
        if (!(watts >= 0.0) || !(maxForce >= 0.0) || !(maxSpeed > 0.0) || wheels.isEmpty() || shares.size() != wheels.size()) {
            throw new IllegalArgumentException("Transmissao invalida: " + watts + " W, " + maxForce + " N, " + maxSpeed + " m/s");
        }
        wheels = List.copyOf(wheels);
        turns = Map.copyOf(turns);
        shares = List.copyOf(shares);
        splits = List.copyOf(splits);
    }

    /** Sem diferencial nem limite: todas as rodas recebem o mesmo. */
    DriveLine(double watts, double maxForce, double maxSpeed, List<Integer> wheels, boolean jammed, Map<GridPos, Double> turns) {
        this(watts, maxForce, maxSpeed, wheels, jammed, turns, Collections.nCopies(wheels.size(), 1.0 / Math.max(1, wheels.size())), List.of(), 0.0);
    }

    /** Tem um diferencial que uma tecla prende. */
    boolean lockable() {
        return splits.stream().anyMatch(s -> s.kind() == Differential.LOCKABLE);
    }

    /** Motor preso direto as rodas e sem limite de giros, para testes. */
    static DriveLine direct(double watts, List<Integer> wheels) {
        return new DriveLine(watts, Double.MAX_VALUE, Double.MAX_VALUE, wheels, false, Map.of());
    }

    /**
     * Forca para a frente (N); negativa em re.
     *
     * @param pedal de -1 a 1
     * @param share parte da potencia que a fonte consegue dar
     */
    double force(double pedal, double speed, double share) {
        if (jammed || pedal == 0.0) {
            return 0.0;
        }
        double power = watts * Math.abs(pedal) * share;
        double push = Math.min(maxForce * Math.abs(pedal) * share, power / Math.max(CREEP, Math.abs(speed)));
        if (pedal * speed > 0.0) {
            push *= Math.clamp((maxSpeed - Math.abs(speed)) / (FADE * maxSpeed), 0.0, 1.0);
        }
        return Math.signum(pedal) * push;
    }
}
