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
    BOAT;

    static VehicleKind of(VehicleParts p) {
        if (p.aerostat() != null) {
            return AIRSHIP;
        }
        if (p.engines().stream().anyMatch(e -> e.duty() == Engine.Duty.LIFT)) {
            return HELICOPTER;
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
        return this == GROUND || this == BOAT;
    }

    boolean holdsAltitude() {
        return this == AIRSHIP || this == HELICOPTER;
    }
}
