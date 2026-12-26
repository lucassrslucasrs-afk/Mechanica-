package com.mechanica.structures.vehicle;

/** O que muda numa roda enquanto o veiculo existe. */
final class WheelState {
    /** Desgaste do pneu, da mola e do amortecedor, de 0 a 1. */
    double tire;
    double spring;
    double damper;
    /** Do ultimo passo: peso sobre ela (N), quanto a borracha escorrega e com que velocidade a suspensao sobe ou desce (m/s). */
    double load;
    double skid;
    double stroke;
    /** Parte da aderencia que sobra com a roda inclinada pelo chao. */
    double upright = 1.0;
    /** Quantas vezes mais ela arrasta, por o chassi estar vergado. */
    double rub = 1.0;
    /** Pressao do ar, de 0 a 1, e quanto ele levanta o veiculo (m). */
    double pressure;
    double lift;
}
