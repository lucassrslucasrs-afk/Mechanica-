package com.mechanica.structures.vehicle;

/** Tamanho e suspensao de uma roda. @param folds trem de pouso: perna um bloco mais comprida, que se recolhe */
public record WheelSpec(WheelSize size, Suspension suspension, boolean folds) implements PartSpec {
    public static final WheelSpec DEFAULT = new WheelSpec(WheelSize.SMALL, Suspension.NORMAL);

    public WheelSpec {
        if (size == null || suspension == null) {
            throw new IllegalArgumentException("size e suspension obrigatorios");
        }
    }

    public WheelSpec(WheelSize size, Suspension suspension) {
        this(size, suspension, false);
    }
}
