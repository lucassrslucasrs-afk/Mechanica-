package com.mechanica.industrial.minecraft;

import net.minecraft.world.entity.player.Player;

/** Controlador de motor montado que o painel industrial le e comanda. */
public interface IndustrialController {
    enum Command {
        ON, OFF,
        /** Inicializar: liga e limpa o que esta desarmado, se ja pode voltar. */
        START,
        /** Potencia ou carga maxima, de 0 a 1. */
        POWER,
        /** Giro, de 0 a 1, onde da para escolher. */
        SPEED,
        /** Prioridade na rede, de 0 a 3: as baixas saem primeiro quando a tensao cai. */
        PRIORITY,
        /** Liga ou desliga a protecao automatica (valor 1 ou 0). */
        PROTECT,
        /** Manutencao: zera o desgaste gastando uma barra de ferro do {@link Player}. */
        SERVICE
    }

    PanelView panel();

    void command(Command command, double value);
}
