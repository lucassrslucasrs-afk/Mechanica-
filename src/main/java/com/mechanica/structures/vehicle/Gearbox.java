package com.mechanica.structures.vehicle;

import java.util.function.ToDoubleFunction;

/**
 * O que o piloto faz com a embreagem e as marchas. Comeca no automatico, que escolhe a marcha que mais empurra; subir ou descer passa
 * para o manual, e descer da primeira volta ao automatico.
 */
final class Gearbox {
    /** Tempo minimo entre duas trocas automaticas (s). */
    private static final double SETTLE_SECONDS = 1.0;
    /** O automatico so troca se a marcha de agora empurra menos que isto da melhor. */
    private static final double GOOD_ENOUGH = 0.9;
    /** Entre marchas que empurram quase o mesmo, fica a mais rapida. */
    private static final double SAME = 0.98;

    /** Com um acoplamento na linha, esta parte da forca continua durante a troca. */
    private static final double CUSHIONED = 0.5;

    private final DriveSet set;
    private int gear;
    private boolean automatic;
    private boolean released;
    private double shifting;
    private double settled;

    Gearbox(DriveSet set) {
        this.set = set;
        this.automatic = fitted() && !set.byHand();
    }

    private boolean fitted() {
        return set.gears().size() > 1;
    }

    DriveSet.State state() {
        return released ? set.released() : set.gears().get(gear);
    }

    /** Verdadeiro se este motor de helice esta solto. */
    boolean cuts(int engine) {
        return released && set.cut().contains(engine);
    }

    boolean released() {
        return released;
    }

    /** Verdadeiro enquanto a marcha entra. */
    boolean shifting() {
        return shifting > 0.0;
    }

    /** Parte da forca que ainda chega as rodas agora. */
    double passes() {
        return !shifting() ? 1.0 : set.cushioned() ? CUSHIONED : 0.0;
    }

    void toggleClutch() {
        released = !released && set.released() != null;
    }

    /** @param way 1 sobe, -1 desce */
    void shift(int way) {
        if (!fitted() || way == 0) {
            return;
        }
        if (way < 0 && gear == 0) {
            automatic = !set.byHand();
            return;
        }
        automatic = false;
        change(Math.clamp(gear + way, 0, set.gears().size() - 1));
    }

    private void change(int to) {
        if (to != gear) {
            gear = to;
            shifting = set.shiftSeconds();
            settled = 0.0;
        }
    }

    /** @param push forca (N) que cada marcha daria agora; nulo sem acelerar */
    void update(ToDoubleFunction<DriveSet.State> push, double seconds) {
        shifting = Math.max(0.0, shifting - seconds);
        settled += seconds;
        if (!automatic || released || push == null || settled < SETTLE_SECONDS) {
            return;
        }
        double best = set.gears().stream().mapToDouble(push).max().orElseThrow();
        if (push.applyAsDouble(set.gears().get(gear)) >= GOOD_ENOUGH * best) {
            return;
        }
        for (int i = set.gears().size() - 1; i >= 0; i--) {
            if (push.applyAsDouble(set.gears().get(i)) >= SAME * best) {
                change(i);
                return;
            }
        }
    }

    GearReading reading() {
        return new GearReading(fitted() ? gear + 1 : 0, automatic, released);
    }
}
