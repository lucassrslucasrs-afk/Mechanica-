package com.mechanica.api.machine;

/** Maquina que aceita comandos de fora. Chamar um comando que ela nao tem lanca {@link UnsupportedOperationException}. */
public interface IControllable {
    boolean isOn();

    void switchOn(boolean on);

    /** Verdadeiro se o ritmo de trabalho pode ser ajustado. */
    boolean canThrottle();

    /** Ritmo pedido, de 0 a 1. */
    double throttle();

    void setThrottle(double fraction);
}
