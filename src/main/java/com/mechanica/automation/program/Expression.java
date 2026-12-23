package com.mechanica.automation.program;

import java.util.List;

/** Valor de um programa. Condicoes valem 1 ou 0, e qualquer valor acima de zero conta como verdadeiro. */
sealed interface Expression {
    /** O que uma expressao pode consultar. */
    interface Context {
        double read(InputPort port);

        /** Tempo no estado atual (s). */
        double stateSeconds();

        boolean anyAlarm();
    }

    double value(Context c);

    default boolean holds(Context c) {
        return value(c) > 0.0;
    }

    record Constant(double number) implements Expression {
        @Override
        public double value(Context c) {
            return number;
        }
    }

    record Input(InputPort port) implements Expression {
        @Override
        public double value(Context c) {
            return c.read(port);
        }
    }

    record StateTime() implements Expression {
        @Override
        public double value(Context c) {
            return c.stateSeconds();
        }
    }

    record AlarmActive() implements Expression {
        @Override
        public double value(Context c) {
            return truth(c.anyAlarm());
        }
    }

    record Compare(Operator operator, Expression left, Expression right) implements Expression {
        @Override
        public double value(Context c) {
            return truth(operator.test(left.value(c), right.value(c)));
        }
    }

    record All(List<Expression> parts) implements Expression {
        @Override
        public double value(Context c) {
            return truth(parts.stream().allMatch(p -> p.holds(c)));
        }
    }

    record Any(List<Expression> parts) implements Expression {
        @Override
        public double value(Context c) {
            return truth(parts.stream().anyMatch(p -> p.holds(c)));
        }
    }

    record Not(Expression part) implements Expression {
        @Override
        public double value(Context c) {
            return truth(!part.holds(c));
        }
    }

    enum Operator {
        GREATER(">"), GREATER_EQUAL(">="), LESS("<"), LESS_EQUAL("<="), EQUAL("="), DIFFERENT("!=");

        final String symbol;

        Operator(String symbol) {
            this.symbol = symbol;
        }

        boolean test(double a, double b) {
            return switch (this) {
                case GREATER -> a > b;
                case GREATER_EQUAL -> a >= b;
                case LESS -> a < b;
                case LESS_EQUAL -> a <= b;
                case EQUAL -> a == b;
                case DIFFERENT -> a != b;
            };
        }
    }

    private static double truth(boolean b) {
        return b ? 1.0 : 0.0;
    }
}
