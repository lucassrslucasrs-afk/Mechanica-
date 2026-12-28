package com.mechanica.structures.vehicle;

import org.joml.Vector3d;

/** O que muda numa roda enquanto o veiculo existe. */
final class WheelState {
    /** Velocidade desta parte do veiculo em relacao ao resto, no mundo (m/s). */
    final Vector3d carried = new Vector3d();
    /** Desgaste do pneu, da mola e do amortecedor, de 0 a 1. */
    double tire;
    double spring;
    double damper;
    double brake;
    /** Freio: graus acima do ar, a forca que ele faz agora (N) e a que fez no ultimo passo. */
    double heat;
    double stop = Double.POSITIVE_INFINITY;
    double braked;
    /** Forca que a roda segura no chao antes de patinar (N); sem limite antes do primeiro passo. */
    double hold = Double.POSITIVE_INFINITY;
    /** Quanto a borracha raspa por o eixo ser preso (m/s). */
    double scrub;
    /** Parte da aderencia que segura de lado: uma esteira virando arrasta os elos pelo chao. */
    double lateral = 1.0;
    /** Quantas vezes mais ela se gasta. */
    double harsh = 1.0;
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
