package com.mechanica.structures.vehicle;

/**
 * Suspensao montada por pecas.
 *
 * @param spring nulo se falta, ou se e a ar ou a oleo
 * @param damper nulo se falta
 * @param setting ajuste do amortecedor, de 0 a 2
 */
public record Rig(SuspensionKind kind, Spring spring, Damper damper, int setting) {
    /** Curso de quem anda sem mola, no batente (m). */
    private static final double BARE_TRAVEL = 0.04;
    private static final double GRAVITY = 9.80665;

    public Rig {
        if (kind == null || setting < 0 || setting >= Damper.SETTINGS || spring != null && !kind.springs().contains(spring)) {
            throw new IllegalArgumentException("Suspensao invalida: " + kind + ", " + spring + ", " + setting);
        }
    }

    boolean air() {
        return kind == SuspensionKind.AIR;
    }

    boolean oil() {
        return kind == SuspensionKind.HYDRAULIC;
    }

    /** Falta a mola. */
    boolean bare() {
        return spring == null && !kind.pressed();
    }

    /** Quanto a roda ainda desce num buraco, alem do lugar dela parada (m). */
    double droop() {
        return kind.pressed() ? SuspensionKind.BAG_TRAVEL : bare() ? BARE_TRAVEL : spring.travel() * kind.travel();
    }

    /** Peso que ela segura sem ir ao batente (kg). @param wear da mola @param pressure do ar ou do oleo, de 0 a 1 */
    double holds(double wear, double pressure) {
        return kind.pressed() ? kind.pressedKg() * pressure : bare() ? 0.0 : spring.holds(wear) * kind.strength();
    }

    /** Dureza (N/m) com este peso parado em cima. */
    double stiffness(double restKg, double wear) {
        if (kind.pressed()) { // a pressao segue o peso: a dureza tambem
            return restKg * GRAVITY / SuspensionKind.BAG_TRAVEL;
        }
        return bare() ? restKg * GRAVITY / BARE_TRAVEL : spring.stiffness() * spring.holds(wear) / spring.holds(0.0) * spring.hardening(restKg / kind.strength()) * kind.strength() / kind.travel();
    }

    /** Amortecimento em relacao ao critico. */
    double damping(double restKg, double wear) {
        return kind.friction() + (damper == null ? 0.0 : damper.ratio(setting, restKg, wear));
    }
}
