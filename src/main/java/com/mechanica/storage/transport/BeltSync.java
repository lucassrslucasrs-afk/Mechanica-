package com.mechanica.storage.transport;

/**
 * Decide quando o servidor manda a esteira aos jogadores. Entre um envio e outro cada cliente move os pacotes sozinho, na
 * velocidade que recebeu; quem poe e tira e sempre o servidor.
 */
public final class BeltSync {
    /** Ticks entre envios, no minimo. */
    public static final int INTERVAL_TICKS = 4;
    /** Mudanca relativa de velocidade que vale avisar. */
    static final double SPEED_STEP = 0.05;

    private double shownSpeed;
    private boolean changed;

    /** Velocidade que os jogadores conhecem (m/s). */
    public double shownSpeed() {
        return shownSpeed;
    }

    public void restore(double speed) {
        shownSpeed = speed;
    }

    /** Entrou ou saiu alguma coisa. */
    public void contentsChanged() {
        changed = true;
    }

    /** Verdadeiro se e hora de mandar; a velocidade nova passa a ser a conhecida. */
    public boolean due(long tick, double speed, boolean empty) {
        if (tick % INTERVAL_TICKS != 0 || !changed && (empty || Math.abs(speed - shownSpeed) <= SPEED_STEP * Math.max(speed, shownSpeed))) {
            return false;
        }
        changed = false;
        shownSpeed = speed;
        return true;
    }
}
