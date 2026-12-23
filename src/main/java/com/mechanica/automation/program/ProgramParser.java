package com.mechanica.automation.program;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.program.ProgramException.Kind;
import com.mechanica.automation.program.Vocabulary.Word;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Le o texto de um programa, uma instrucao por linha:
 *
 * <pre>
 * estado NOME
 * se CONDICAO entao ACAO, ACAO
 * ACAO
 * sempre
 * </pre>
 *
 * Aceita so esta gramatica; qualquer outra coisa e recusada com a linha do erro.
 */
public final class ProgramParser {
    public static final int MAX_CHARACTERS = 4096;
    static final int MAX_RULES = 64;
    static final int MAX_NAME = 24;
    private static final int MAX_DEPTH = 16;

    private final Map<String, List<Program.Rule>> states = new LinkedHashMap<>();
    private final List<Program.Rule> always = new ArrayList<>();
    private final Map<String, Integer> stateIndex = new HashMap<>();
    private final Set<InputPort> inputs = new LinkedHashSet<>();
    private final Set<OutputPort> outputs = new LinkedHashSet<>();
    private int rules;

    private ProgramParser() {}

    public static Program parse(String text) throws ProgramException {
        if (text.length() > MAX_CHARACTERS) {
            throw new ProgramException(Kind.TOO_LONG, 1, String.valueOf(MAX_CHARACTERS));
        }
        return new ProgramParser().read(Vocabulary.normalize(text).split("\\R", -1));
    }

    private Program read(String[] lines) throws ProgramException {
        // primeiro os nomes: uma regra pode ir para um estado escrito mais abaixo
        for (int i = 0; i < lines.length; i++) {
            LineReader r = new LineReader(i + 1, lines[i]);
            if (r.accept(Word.STATE)) {
                String name = name(r);
                if (stateIndex.putIfAbsent(name, stateIndex.size()) != null) {
                    throw r.error(Kind.REPEATED_STATE, name);
                }
                states.put(name, new ArrayList<>());
                endHeader(r);
            }
        }
        List<Program.Rule> section = always;
        for (int i = 0; i < lines.length; i++) {
            LineReader r = new LineReader(i + 1, lines[i]);
            if (r.atEnd()) {
                continue;
            }
            if (r.accept(Word.STATE)) {
                section = states.get(r.take());
            } else if (r.accept(Word.ALWAYS)) {
                endHeader(r);
                section = always;
            } else {
                section.add(rule(r));
                if (++rules > MAX_RULES) {
                    throw r.error(Kind.TOO_LONG, String.valueOf(MAX_RULES));
                }
            }
        }
        if (rules == 0) {
            throw new ProgramException(Kind.EMPTY, 1, "");
        }
        List<Program.State> list = new ArrayList<>();
        states.forEach((name, body) -> list.add(new Program.State(name, body)));
        if (list.isEmpty()) {
            list.add(new Program.State("", List.of()));
        }
        return new Program(list, always, inputs, outputs);
    }

    private static void endHeader(LineReader r) throws ProgramException {
        r.accept(":");
        if (!r.atEnd()) {
            throw r.unexpected();
        }
    }

    private static String name(LineReader r) throws ProgramException {
        String name = r.peek();
        if (name.isEmpty() || !Character.isLetter(name.charAt(0)) || name.length() > MAX_NAME) {
            throw r.unexpected();
        }
        if (Vocabulary.word(name) != null || Vocabulary.face(name) != null) {
            throw r.error(Kind.RESERVED_NAME, name);
        }
        return r.take();
    }

    // ---------- regras ----------

    private Program.Rule rule(LineReader r) throws ProgramException {
        Expression condition = null;
        if (r.accept(Word.IF)) {
            condition = any(r, 0);
            if (!r.accept(Word.THEN)) {
                r.expect(":");
            }
        }
        List<Action> actions = new ArrayList<>();
        do {
            actions.add(action(r));
        } while (r.accept(","));
        if (!r.atEnd()) {
            throw r.unexpected();
        }
        return new Program.Rule(condition, actions);
    }

    private Action action(LineReader r) throws ProgramException {
        if (r.accept(Word.GO)) {
            Integer target = stateIndex.get(r.peek());
            if (target == null) {
                throw r.error(Kind.UNKNOWN_STATE, r.peek());
            }
            r.take();
            return new Action.Go(target);
        }
        if (r.accept(Word.ALARM)) {
            return new Action.Alarm(name(r));
        }
        String side = r.peek();
        Face face = face(r);
        boolean command = r.accept(".");
        if (command && !Vocabulary.isCommand(r.take())) {
            throw r.error(Kind.UNEXPECTED, "." + Vocabulary.COMMAND_PT + "?");
        }
        OutputPort port = new OutputPort(face, command);
        outputs.add(port);
        checkSide(r, face, side);
        r.expect("=");
        return new Action.Assign(port, operand(r));
    }

    // ---------- valores ----------

    private Expression any(LineReader r, int depth) throws ProgramException {
        List<Expression> parts = new ArrayList<>();
        do {
            parts.add(all(r, depth));
        } while (r.accept(Word.OR));
        return parts.size() == 1 ? parts.get(0) : new Expression.Any(List.copyOf(parts));
    }

    private Expression all(LineReader r, int depth) throws ProgramException {
        List<Expression> parts = new ArrayList<>();
        do {
            parts.add(single(r, depth));
        } while (r.accept(Word.AND));
        return parts.size() == 1 ? parts.get(0) : new Expression.All(List.copyOf(parts));
    }

    private Expression single(LineReader r, int depth) throws ProgramException {
        if (depth >= MAX_DEPTH) {
            throw r.error(Kind.TOO_DEEP, String.valueOf(MAX_DEPTH));
        }
        if (r.accept(Word.NOT)) {
            return new Expression.Not(single(r, depth + 1));
        }
        if (r.accept("(")) {
            Expression inside = any(r, depth + 1);
            r.expect(")");
            return inside;
        }
        Expression left = operand(r);
        for (Expression.Operator op : Expression.Operator.values()) {
            if (r.accept(op.symbol)) {
                return new Expression.Compare(op, left, operand(r));
            }
        }
        return left;
    }

    private Expression operand(LineReader r) throws ProgramException {
        String token = r.peek();
        if (!token.isEmpty() && Character.isDigit(token.charAt(token.length() - 1)) && Vocabulary.face(token) == null
                && !Character.isLetter(token.charAt(0)) && token.charAt(0) != '_') {
            return new Expression.Constant(Double.parseDouble(r.take().replace(',', '.')));
        }
        if (r.accept(Word.TIME)) {
            return new Expression.StateTime();
        }
        if (r.accept(Word.ALARM)) {
            return new Expression.AlarmActive();
        }
        String side = r.peek();
        Face face = face(r);
        Quantity quantity = null;
        if (r.accept(".")) {
            quantity = Vocabulary.reading(r.peek());
            if (quantity == null) {
                throw r.error(Kind.UNKNOWN_READING, r.peek());
            }
            r.take();
        }
        InputPort port = new InputPort(face, quantity);
        inputs.add(port);
        checkSide(r, face, side);
        return new Expression.Input(port);
    }

    private static Face face(LineReader r) throws ProgramException {
        Face face = Vocabulary.face(r.peek());
        if (face == null) {
            throw r.error(Kind.UNKNOWN_SIDE, r.peek());
        }
        r.take();
        return face;
    }

    /** O sinal que sai por um lado voltaria como entrada pelo mesmo fio. */
    private void checkSide(LineReader r, Face face, String word) throws ProgramException {
        if (inputs.contains(new InputPort(face, null)) && outputs.contains(new OutputPort(face, false))) {
            throw r.error(Kind.SIDE_IN_AND_OUT, word);
        }
    }
}
