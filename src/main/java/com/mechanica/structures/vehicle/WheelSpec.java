package com.mechanica.structures.vehicle;

/** Tamanho e suspensao de uma roda. */
public record WheelSpec(WheelSize size, Suspension suspension) implements PartSpec {
    public static final WheelSpec DEFAULT = new WheelSpec(WheelSize.SMALL, Suspension.NORMAL);

    public WheelSpec {
        if (size == null || suspension == null) {
            throw new IllegalArgumentException("size e suspension obrigatorios");
        }
    }
}
