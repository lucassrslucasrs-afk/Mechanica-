package com.mechanica.structures.vehicle;

/** Pneu e suspensao de uma roda. @param folds trem de pouso: perna um bloco mais comprida, que se recolhe */
public record WheelSpec(Tire tire, Suspension suspension, boolean folds) implements PartSpec {
    public static final WheelSpec DEFAULT = new WheelSpec(Tire.PLAIN_SMALL, Suspension.NORMAL);

    public WheelSpec {
        if (tire == null || suspension == null) {
            throw new IllegalArgumentException("tire e suspension obrigatorios");
        }
    }

    public WheelSpec(Tire tire, Suspension suspension) {
        this(tire, suspension, false);
    }

    /** Roda simples. */
    public WheelSpec(WheelSize size, Suspension suspension) {
        this(Tire.plain(size), suspension, false);
    }
}
