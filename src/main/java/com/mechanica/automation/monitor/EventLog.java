package com.mechanica.automation.monitor;

import com.mechanica.api.machine.MachineState;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Ultimos problemas de uma maquina. Um que vai e volta em pouco tempo conta como um so, com repeticoes. */
public final class EventLog {
    public static final int CAPACITY = 6;
    /** Ticks em que a volta do mesmo problema soma ao registro anterior. */
    private static final long MERGE_TICKS = 600L;
    private static final Set<MachineState> PROBLEMS =
            EnumSet.of(MachineState.OVERLOADED, MachineState.OVERHEATED, MachineState.BLOCKED, MachineState.DAMAGED);

    /**
     * @param tick hora do mundo na ultima vez
     * @param count vezes seguidas
     */
    public record Event(MachineState state, long tick, int count) {
        public Event {
            if (state == null || count < 1) {
                throw new IllegalArgumentException("Evento invalido: " + state + ", " + count);
            }
        }
    }

    private final Deque<Event> events = new ArrayDeque<>();
    private MachineState current;

    public static boolean isProblem(MachineState state) {
        return PROBLEMS.contains(state);
    }

    /** Estado atual da maquina; retorna verdadeiro se registrou algo. */
    public boolean observe(MachineState state, long tick) {
        boolean started = state != current && isProblem(state);
        current = state;
        if (!started) {
            return false;
        }
        Event newest = events.peekFirst();
        if (newest != null && newest.state() == state && tick - newest.tick() < MERGE_TICKS) {
            events.removeFirst();
            events.addFirst(new Event(state, tick, newest.count() + 1));
        } else {
            events.addFirst(new Event(state, tick, 1));
            if (events.size() > CAPACITY) {
                events.removeLast();
            }
        }
        return true;
    }

    /** Do mais novo ao mais antigo. */
    public List<Event> events() {
        return List.copyOf(events);
    }

    /** @param stored do mais novo ao mais antigo; o que passar da capacidade e descartado */
    public void restore(List<Event> stored) {
        events.clear();
        stored.stream().limit(CAPACITY).forEach(events::addLast);
    }

    public void clear() {
        events.clear();
    }
}
