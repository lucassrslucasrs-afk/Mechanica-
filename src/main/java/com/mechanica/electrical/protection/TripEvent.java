package com.mechanica.electrical.protection;

/** Atuacao de um dispositivo: cabo (a, b), corrente no instante e se foi magnetica (curto) ou termica (sobrecarga). */
public record TripEvent(int nodeA, int nodeB, double currentAmperes, boolean instantaneous) {}
