package com.mechanica.automation.program;

/** O que uma regra faz. */
sealed interface Action {
    record Assign(OutputPort port, Expression value) implements Action {}

    /** Vai para o estado de indice {@code state} no proximo tick. */
    record Go(int state) implements Action {}

    /** Dispara um alarme, que fica ativo ate alguem reconhecer. */
    record Alarm(String name) implements Action {}
}
