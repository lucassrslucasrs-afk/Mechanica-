package com.mechanica.automation.program;

import java.util.List;
import java.util.Set;

/**
 * Programa pronto para rodar.
 *
 * @param states ao menos um; o primeiro e o inicial
 * @param always regras que valem em todo estado, depois das do estado: em conflito, elas ganham
 * @param inputs tudo o que o programa le
 * @param outputs tudo o que o programa comanda
 */
public record Program(List<State> states, List<Rule> always, Set<InputPort> inputs, Set<OutputPort> outputs) {
    public Program {
        if (states.isEmpty()) {
            throw new IllegalArgumentException("Programa sem estado");
        }
        states = List.copyOf(states);
        always = List.copyOf(always);
        inputs = Set.copyOf(inputs);
        outputs = Set.copyOf(outputs);
    }

    /** @param name vazio no estado unico de um programa que nao declara nenhum */
    public record State(String name, List<Rule> rules) {
        public State {
            rules = List.copyOf(rules);
        }
    }

    /** @param condition nula = sempre */
    record Rule(Expression condition, List<Action> actions) {
        Rule {
            actions = List.copyOf(actions);
        }
    }

    int indexOf(String state) {
        for (int i = 0; i < states.size(); i++) {
            if (states.get(i).name().equals(state)) {
                return i;
            }
        }
        return -1;
    }
}
