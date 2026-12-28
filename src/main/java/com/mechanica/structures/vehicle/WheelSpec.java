package com.mechanica.structures.vehicle;

/**
 * Pneu e suspensao de uma roda.
 *
 * @param suspension dureza da mola simples, que se ajusta sozinha ao peso; so conta sem {@code rig}
 * @param folds trem de pouso: perna um bloco mais comprida, que se recolhe
 * @param rig suspensao montada por pecas, ou nulo
 * @param brake freio encaixado, ou nulo se so ha o do cubo
 * @param parking tem freio de estacionamento
 * @param role peca de esteira que ela e, ou nulo; sem esteira encaixada, {@code tire} e uma roda simples
 */
public record WheelSpec(Tire tire, Suspension suspension, boolean folds, Rig rig, Brake brake, boolean parking, TrackRole role) implements PartSpec {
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
        this(tire, suspension, folds, null, null, false, null);
    }

    public WheelSpec(Tire tire, Rig rig) {
        this(tire, Suspension.NORMAL, false, rig, null, false, null);
    }

    /** Peca de esteira. @param belt a esteira encaixada, ou nulo */
    public WheelSpec(TrackRole role, Tire belt) {
        this(belt == null ? Tire.PLAIN_SMALL : belt, role.suspension(), false, null, null, false, role);
    }

    /** Peca de esteira sem a esteira. */
    boolean bare() {
        return role != null && !tire.track();
    }

    /** A mesma roda com estes freios. */
    public WheelSpec with(Brake service, boolean park) {
        return new WheelSpec(tire, suspension, folds, rig, service, park, role);
    }

    /** Roda simples. */
    public WheelSpec(WheelSize size, Suspension suspension) {
        this(Tire.plain(size), suspension, false);
    }
}
