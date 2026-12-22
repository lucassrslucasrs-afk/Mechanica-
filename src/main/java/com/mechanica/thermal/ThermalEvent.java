package com.mechanica.thermal;

/** Cruzamento de um limiar de temperatura por um corpo, no instante {@code timeSeconds}. */
public record ThermalEvent(int bodyId, double thresholdKelvin, boolean rising, double timeSeconds) {}
