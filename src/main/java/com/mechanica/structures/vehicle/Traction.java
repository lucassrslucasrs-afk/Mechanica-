package com.mechanica.structures.vehicle;

import com.mechanica.mechanical.grid.Differential;

import java.util.List;

/** Reparte a forca de uma linha entre as rodas dela, conforme os diferenciais e o que cada roda agarra. */
final class Traction {
    /** O que o diferencial aberto ainda passa a mais para o lado que agarra: o atrito das engrenagens dele. */
    private static final double OPEN_BIAS = 1.1;
    /** Aperto dos discos do industrial, mesmo com a outra roda no ar: parte do que o lado bom agarra. */
    private static final double PRELOAD = 0.25;

    private Traction() {}

    /**
     * @param force forca toda (N); o sinal passa para as rodas
     * @param grips forca que cada roda segura antes de patinar (N)
     * @param locked diferenciais que se bloqueiam estao presos
     * @param push onde somar a de cada roda
     */
    static void share(DriveLine line, double force, double[] grips, boolean locked, double[] push) {
        int n = line.wheels().size();
        double[] mine = new double[n];
        double size = Math.abs(force);
        for (int i = 0; i < n; i++) {
            mine[i] = size * line.shares().get(i);
        }
        // de fora para dentro: primeiro entre os eixos, depois entre as rodas de cada um
        double[] useful = useful(line, grips, locked);
        for (DriveLine.Split s : line.splits()) {
            if (!s.kind().axle()) {
                divide(s, line, useful, locked, mine);
            }
        }
        for (DriveLine.Split s : line.splits()) {
            if (s.kind().axle()) {
                divide(s, line, grips, locked, mine);
            }
        }
        for (int i = 0; i < n; i++) {
            push[line.wheels().get(i)] += Math.signum(force) * mine[i];
        }
    }

    /** O que cada roda aproveita: num diferencial solto, as duas so chegam a pouco mais que a pior. */
    private static double[] useful(DriveLine line, double[] grips, boolean locked) {
        double[] out = grips.clone();
        for (DriveLine.Split s : line.splits()) {
            if (s.kind() == Differential.OPEN || s.kind() == Differential.LOCKABLE && !locked) {
                double left = holds(s.left(), line, grips);
                double right = holds(s.right(), line, grips);
                double most = OPEN_BIAS * Math.min(left, right);
                s.left().forEach(i -> out[line.wheels().get(i)] = Math.min(grips[line.wheels().get(i)], most / s.left().size()));
                s.right().forEach(i -> out[line.wheels().get(i)] = Math.min(grips[line.wheels().get(i)], most / s.right().size()));
            }
        }
        return out;
    }

    private static void divide(DriveLine.Split s, DriveLine line, double[] grips, boolean locked, double[] mine) {
        double left = sum(s.left(), mine);
        double right = sum(s.right(), mine);
        double holdsLeft = holds(s.left(), line, grips);
        double holdsRight = holds(s.right(), line, grips);
        double total = left + right;
        double weak = Math.min(holdsLeft, holdsRight);
        double mostLeft;
        double mostRight;
        if (s.kind() == Differential.OPEN || s.kind() == Differential.LOCKABLE && !locked) {
            mostLeft = OPEN_BIAS * weak;
            mostRight = mostLeft;
        } else if (s.kind() == Differential.INDUSTRIAL) {
            mostLeft = Math.min(holdsLeft, Differential.BIAS * weak + PRELOAD * holdsLeft);
            mostRight = Math.min(holdsRight, Differential.BIAS * weak + PRELOAD * holdsRight);
        } else {
            mostLeft = holdsLeft;
            mostRight = holdsRight;
        }
        double newLeft = Math.min(left, mostLeft);
        double newRight = Math.min(right, mostRight);
        boolean moves = s.kind() != Differential.OPEN && (s.kind() != Differential.LOCKABLE || locked);
        if (moves) { // o que um lado nao usa vai para o outro
            newLeft = Math.min(mostLeft, Math.max(newLeft, total - newRight));
            newRight = Math.min(mostRight, Math.max(newRight, total - newLeft));
        }
        scale(s.left(), mine, left, newLeft);
        scale(s.right(), mine, right, newRight);
    }

    private static double sum(List<Integer> side, double[] mine) {
        return side.stream().mapToDouble(i -> mine[i]).sum();
    }

    /** Quanto um lado agarra. */
    private static double holds(List<Integer> side, DriveLine line, double[] grips) {
        return side.stream().mapToDouble(i -> grips[line.wheels().get(i)]).sum();
    }

    private static void scale(List<Integer> side, double[] mine, double before, double after) {
        for (int i : side) {
            mine[i] = before > 0.0 ? mine[i] * after / before : after / side.size();
        }
    }
}
