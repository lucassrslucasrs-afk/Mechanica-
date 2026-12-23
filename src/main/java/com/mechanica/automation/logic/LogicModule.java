package com.mechanica.automation.logic;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/** Modulo logico: uma funcao, um ajuste e a memoria dela. Avanca um passo por tick do jogo. */
public final class LogicModule {
    public static final int MAX_SIGNAL = 15;
    public static final int TICKS_PER_SECOND = 20;
    private static final int DEFAULT_ADJUSTMENT = 8;
    /** Tempo de cada ajuste, de 1 a 15 (ticks): de meio segundo a dez minutos. */
    private static final int[] TIMES = {10, 20, 40, 60, 100, 200, 300, 400, 600, 900, 1200, 2400, 3600, 6000, 12_000};

    /**
     * O que muda durante o uso.
     *
     * @param active saida ligada (tempo e trava) ou bloqueio disparado (intertravamento)
     * @param count ticks contados, ou nivel da sequencia
     * @param before a entrada A estava ligada no passo anterior
     */
    public record Memory(boolean active, int count, boolean before) {
        static final Memory EMPTY = new Memory(false, 0, false);
    }

    private final LogicFunction function;
    private final int adjustment;
    private Memory memory;

    private LogicModule(LogicFunction function, int adjustment, Memory memory) {
        this.function = function;
        this.adjustment = adjustment;
        this.memory = memory;
    }

    public static LogicModule of(LogicFunction function) {
        return new LogicModule(function, DEFAULT_ADJUSTMENT, Memory.EMPTY);
    }

    public static LogicModule fromStored(String function, int adjustment, Memory memory) throws DataCorruptionException {
        for (LogicFunction f : LogicFunction.values()) {
            if (f.name().equals(function)) {
                Validate.inRange(adjustment, 1, MAX_SIGNAL, "adjustment");
                Validate.inRange(memory.count(), 0, f.setting() == LogicFunction.Setting.TIME ? TIMES[TIMES.length - 1] : MAX_SIGNAL, "count");
                return new LogicModule(f, adjustment, memory);
            }
        }
        throw new DataCorruptionException("Funcao logica desconhecida: " + function);
    }

    /** Outro ajuste, dando a volta entre 1 e 15. A memoria recomeca. */
    public LogicModule adjusted(int change) {
        return function.setting() == LogicFunction.Setting.NONE ? this
                : new LogicModule(function, Math.floorMod(adjustment - 1 + change, MAX_SIGNAL) + 1, Memory.EMPTY);
    }

    public LogicFunction function() {
        return function;
    }

    /** De 1 a 15. */
    public int adjustment() {
        return adjustment;
    }

    /** Tempo ajustado (s); so faz sentido nas funcoes de tempo. */
    public double seconds() {
        return (double) TIMES[adjustment - 1] / TICKS_PER_SECOND;
    }

    public Memory memory() {
        return memory;
    }

    /**
     * Um tick.
     *
     * @param a entrada principal, de 0 a 15
     * @param b entrada lateral, de 0 a 15
     * @return saida, de 0 a 15
     */
    public int tick(int a, int b) {
        int level = b > 0 ? b : adjustment;
        int out = switch (function) {
            case ALL -> full(a > 0 && b > 0);
            case ANY -> full(a > 0 || b > 0);
            case DIFFERENT -> full(a > 0 != b > 0);
            case ABOVE -> full(a >= level);
            case BELOW -> full(a < level);
            case LIMIT -> Math.min(a, level);
            case ON_DELAY, OFF_DELAY, PULSE -> full(b == 0 ? timer(a > 0) : reset());
            case LATCH -> full(remember(b == 0 && (a > 0 || memory.active), 0));
            case SEQUENCE -> sequence(a > 0, b > 0);
            case INTERLOCK -> remember(a > 0 && (b == 0 || memory.active), 0) ? 0 : a;
        };
        memory = new Memory(memory.active, memory.count, a > 0);
        return out;
    }

    private static int full(boolean on) {
        return on ? MAX_SIGNAL : 0;
    }

    private boolean remember(boolean active, int count) {
        memory = new Memory(active, count, memory.before);
        return active;
    }

    private boolean reset() {
        return remember(false, 0);
    }

    private boolean timer(boolean on) {
        int limit = TIMES[adjustment - 1];
        if (function == LogicFunction.ON_DELAY) {
            // conta a partir do primeiro tick ligado: esse vale zero
            int count = on && memory.before ? Math.min(memory.count + 1, limit) : 0;
            return remember(on && count >= limit, count);
        }
        boolean start = function == LogicFunction.OFF_DELAY ? on : on && !memory.before && !memory.active;
        if (start) {
            return remember(true, 0);
        }
        return memory.active && memory.count + 1 < limit ? remember(true, memory.count + 1) : reset();
    }

    private int sequence(boolean on, boolean clear) {
        int step = clear ? 0 : on && !memory.before ? (memory.count + 1) % (adjustment + 1) : memory.count;
        remember(false, step);
        return step;
    }
}
