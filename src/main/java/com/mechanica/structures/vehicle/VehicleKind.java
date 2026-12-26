package com.mechanica.structures.vehicle;

/** Como os comandos sao interpretados. Sai das pecas: ninguem escolhe. */
public enum VehicleKind {
    /** Frente/tras: nariz. Lados: inclina. Subir/descer: aceleracao, que fica onde parou. */
    AIRPLANE,
    /** Frente/tras: helices. Lados: vira. Subir/descer: altitude, que se mantem ao soltar. */
    AIRSHIP,
    /** Frente/tras: inclina e anda. Lados: vira. Subir/descer: altitude, que se mantem ao soltar. */
    HELICOPTER,
    /** Frente/tras: acelera e da re. Lados: volante. Subir: freio. */
    GROUND,
    /** Sem motor, asa nem roda. */
    INERT,
    /** Frente/tras: helices na agua, e rodas se houver. Lados: leme. Subir: freia com a helice. */
    BOAT,
    /** Como um barco; subir/descer: lastro, que segura a profundidade ao soltar. */
    SUBMARINE,
    /** Nave. Frente/tras: anda e para ao soltar. Lados: vira. Subir/descer: altitude, que se mantem ao soltar. */
    CRAFT;

    static VehicleKind of(VehicleParts p) {
        if (p.thrusters().stream().anyMatch(t -> t.axis().y() > 0.5)) {
            return CRAFT;
        }
        if (p.aerostat() != null) {
            return AIRSHIP;
        }
        if (p.engines().stream().anyMatch(e -> e.duty() == Engine.Duty.LIFT)) {
            return HELICOPTER;
        }
        if (!p.ballast().isEmpty()) {
            return SUBMARINE;
        }
        if (!p.screws().isEmpty()) {
            return BOAT;
        }
        if (p.controls() != null) {
            return AIRPLANE;
        }
        return p.wheels().isEmpty() ? INERT : GROUND;
    }

    /** Verdadeiro se acelera e vira como um carro. */
    public boolean drives() {
        return this == GROUND || floats();
    }

    /** Verdadeiro se e feito para a agua. */
    public boolean floats() {
        return this == BOAT || this == SUBMARINE;
    }

    boolean holdsAltitude() {
        return this == AIRSHIP || this == HELICOPTER;
    }
}
