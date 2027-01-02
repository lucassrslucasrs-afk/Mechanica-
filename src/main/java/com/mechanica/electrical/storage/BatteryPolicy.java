package com.mechanica.electrical.storage;

/**
 * O que a central de baterias manda: se cada bateria pode carregar, se pode entregar, e ate onde pode descarregar.
 *
 * @param reserve parte da carga que nunca sai, de 0 a 0,9
 */
public record BatteryPolicy(Mode mode, double reserve) {
    public enum Mode {
        /** Carrega quando sobra, entrega quando falta. */
        AUTO,
        /** So guarda: nunca entrega. */
        CHARGE,
        /** So entrega: nunca puxa da rede (para esvaziar antes de trocar). */
        DISCHARGE,
        /** Fora da rede. */
        OFF
    }

    public static final BatteryPolicy FREE = new BatteryPolicy(Mode.AUTO, 0.0);
    public static final double MAX_RESERVE = 0.9;

    public BatteryPolicy {
        mode = mode == null ? Mode.AUTO : mode;
        reserve = Double.isFinite(reserve) ? Math.clamp(reserve, 0.0, MAX_RESERVE) : 0.0;
    }

    public boolean mayCharge(double charge) {
        return (mode == Mode.AUTO || mode == Mode.CHARGE) && charge < 1.0;
    }

    public boolean mayDischarge(double charge) {
        return (mode == Mode.AUTO || mode == Mode.DISCHARGE) && charge > reserve;
    }

    public BatteryPolicy with(Mode m) {
        return new BatteryPolicy(m, reserve);
    }

    public BatteryPolicy withReserve(double r) {
        return new BatteryPolicy(mode, r);
    }
}
