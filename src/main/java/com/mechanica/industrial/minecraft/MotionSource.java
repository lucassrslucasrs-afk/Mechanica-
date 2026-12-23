package com.mechanica.industrial.minecraft;

import java.util.Map;
import net.minecraft.core.BlockPos;

/** Bloco com partes que se mexem. Os valores vem da simulacao: maquina parada responde zero. */
public interface MotionSource {
    /** Rotacao do eixo (rad/s), em torno do sentido positivo do eixo do mundo. */
    double shaftRate();

    /** Rotacao da ferramenta (rad/s) ou, nos transportadores, velocidade (m/s); zero quando nao esta trabalhando. */
    double workRate();

    /** Blocos que giram presos a este: a velocidade deste dividida pela de cada um. */
    default Map<BlockPos, Double> linked() {
        return Map.of();
    }
}
