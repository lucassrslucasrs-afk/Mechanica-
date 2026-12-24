package com.mechanica.world.delivery;

/** Tamanhos de caixote. O numero deles fica no bloco: a ordem nao pode mudar. */
public enum LoadSize {
    SMALL(300.0),
    MEDIUM(700.0),
    LARGE(1400.0),
    HUGE(2600.0);

    private final double massKg;

    LoadSize(double massKg) {
        this.massKg = massKg;
    }

    public double massKg() {
        return massKg;
    }
}
