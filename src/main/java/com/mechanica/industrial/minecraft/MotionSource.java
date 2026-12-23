package com.mechanica.industrial.minecraft;

import java.util.List;
import net.minecraft.core.BlockPos;

/** Bloco com partes que se mexem. Os valores vem da simulacao: maquina parada responde zero. */
public interface MotionSource {
    /** Rotacao do eixo (rad/s), em torno do sentido positivo do eixo do mundo. */
    double shaftRate();

    /** Rotacao da ferramenta (rad/s) ou, nos transportadores, velocidade (m/s); zero quando nao esta trabalhando. */
    double workRate();

    /** Blocos ligados pelo eixo, que devem girar alinhados com este. */
    default List<BlockPos> linked() {
        return List.of();
    }
}
