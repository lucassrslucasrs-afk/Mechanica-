package com.mechanica.automation.program;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Programa em execucao. Uma varredura por tick: tudo o que o programa comanda comeca em zero, as regras do estado e
 * depois as de {@code sempre} escrevem por cima, e a troca de estado vale na varredura seguinte. Parado, ou com alguma
 * porta faltando, toda saida fica em zero.
 */
public final class ProgramRun {
    private static final double TICKS_PER_SECOND = 20.0;
    private static final int MAX_TICKS = Integer.MAX_VALUE - 1;

    /** Ligacao com o mundo. */
    public interface Ports {
        /** Leitura na unidade do jogador; {@code NaN} se nao ha o que ler. */
        double read(InputPort port);

        boolean exists(OutputPort port);
    }

    private final Program program;
    private boolean running;
    private int state;
    private int ticks;
    private final Set<String> alarms;
    /** Porta que falta: {@link InputPort}, {@link OutputPort} ou nulo. */
    private Record missing;

    private ProgramRun(Program program, boolean running, int state, int ticks, Set<String> alarms) {
        this.program = program;
        this.running = running;
        this.state = state;
        this.ticks = ticks;
        this.alarms = new LinkedHashSet<>(alarms);
    }

    public static ProgramRun start(Program program) {
        return new ProgramRun(program, true, 0, 0, Set.of());
    }

    public static ProgramRun fromStored(Program program, boolean running, String state, int ticks, List<String> alarms) throws DataCorruptionException {
        int index = program.indexOf(state);
        if (index < 0) {
            throw new DataCorruptionException("Estado desconhecido no programa: " + state);
        }
        Validate.inRange(ticks, 0, MAX_TICKS, "ticks");
        Validate.inRange(alarms.size(), 0, ProgramParser.MAX_CHARACTERS, "alarms");
        return new ProgramRun(program, running, index, ticks, new LinkedHashSet<>(alarms));
    }

    public Program program() {
        return program;
    }

    public boolean isRunning() {
        return running;
    }

    /** Parar volta ao estado inicial: ao religar, a sequencia recomeca do comeco. */
    public void setRunning(boolean value) {
        if (running != value) {
            running = value;
            enter(0);
        }
    }

    public String state() {
        return program.states().get(state).name();
    }

    public int ticks() {
        return ticks;
    }

    public double stateSeconds() {
        return ticks / TICKS_PER_SECOND;
    }

    /** Alarmes ativos, do mais antigo ao mais novo. */
    public List<String> alarms() {
        return List.copyOf(alarms);
    }

    public void acknowledge() {
        alarms.clear();
    }

    /** Porta que impediu a ultima varredura, ou nulo. */
    public Record missing() {
        return missing;
    }

    private void enter(int newState) {
        state = newState;
        ticks = 0;
    }

    /** Uma varredura; retorna o valor de cada saida do programa. */
    public Map<OutputPort, Double> tick(Ports ports) {
        Map<OutputPort, Double> out = new HashMap<>();
        program.outputs().forEach(p -> out.put(p, 0.0));
        missing = null;
        if (!running) {
            return out;
        }
        Map<InputPort, Double> read = new HashMap<>();
        for (InputPort p : program.inputs()) {
            double value = ports.read(p);
            if (!Double.isFinite(value)) {
                missing = p;
                return out;
            }
            read.put(p, value);
        }
        for (OutputPort p : program.outputs()) {
            if (!ports.exists(p)) {
                missing = p;
                return out;
            }
        }
        Scan scan = new Scan(read, stateSeconds(), out);
        scan.apply(program.states().get(state).rules());
        scan.apply(program.always());
        alarms.addAll(scan.raised);
        if (scan.next >= 0 && scan.next != state) {
            enter(scan.next);
        } else {
            ticks = Math.min(ticks + 1, MAX_TICKS);
        }
        return out;
    }

    /** Uma passada pelas regras, com as leituras congeladas. */
    private final class Scan implements Expression.Context {
        private final Map<InputPort, Double> read;
        private final double seconds;
        private final Map<OutputPort, Double> out;
        private final List<String> raised = new ArrayList<>();
        private int next = -1;

        private Scan(Map<InputPort, Double> read, double seconds, Map<OutputPort, Double> out) {
            this.read = read;
            this.seconds = seconds;
            this.out = out;
        }

        private void apply(List<Program.Rule> rules) {
            for (Program.Rule rule : rules) {
                if (rule.condition() == null || rule.condition().holds(this)) {
                    rule.actions().forEach(this::perform);
                }
            }
        }

        private void perform(Action action) {
            switch (action) {
                case Action.Assign a -> out.put(a.port(), a.value().value(this));
                case Action.Go g -> next = g.state();
                case Action.Alarm a -> raised.add(a.name());
            }
        }

        @Override
        public double read(InputPort port) {
            return read.get(port);
        }

        @Override
        public double stateSeconds() {
            return seconds;
        }

        @Override
        public boolean anyAlarm() {
            return !alarms.isEmpty() || !raised.isEmpty();
        }
    }
}
