package com.mechanica.structures.vehicle;

/**
 * Pneu e suspensao de uma roda.
 *
 * @param suspension dureza da mola simples, que se ajusta sozinha ao peso; so conta sem {@code rig}
 * @param folds trem de pouso: perna um bloco mais comprida, que se recolhe
 * @param rig suspensao montada por pecas, ou nulo
 */
public record WheelSpec(Tire tire, Suspension suspension, boolean folds, Rig rig) implements PartSpec {
    public static final WheelSpec DEFAULT = new WheelSpec(Tire.PLAIN_SMALL, Suspension.NORMAL);

    public WheelSpec {
        if (tire == null || suspension == null) {
            throw new IllegalArgumentException("tire e suspension obrigatorios");
        }
    }

    public WheelSpec(Tire tire, Suspension suspension) {
        this(tire, suspension, false);
    }

    public WheelSpec(Tire tire, Suspension suspension, boolean folds) {
        this(tire, suspension, folds, null);
    }

    public WheelSpec(Tire tire, Rig rig) {
        this(tire, Suspension.NORMAL, false, rig);
    }

    /** Roda simples. */
    public WheelSpec(WheelSize size, Suspension suspension) {
        this(Tire.plain(size), suspension, false);
    }
}
