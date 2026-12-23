package com.mechanica.fluid.grid;

/** O que ha na ponta de um cano: reservatorio, caldeira, lago. Quantidades em mB. */
public interface PipePort {
    /** Fluido que pode sair daqui agora, ou nulo se nada sai. */
    String fluid();

    boolean accepts(String fluid);

    /** Quanto pode sair e quanto ainda cabe. */
    int available();

    int room();

    /** Tira ate esta quantidade; retorna quanto saiu. */
    int give(int amount);

    /** Poe ate esta quantidade; retorna quanto entrou. */
    int take(String fluid, int amount);

    /** Pressao absoluta (Pa) de um vaso fechado ou de um lago; NaN num reservatorio aberto, onde quem manda e o nivel. */
    default double pressurePa() {
        return Double.NaN;
    }

    /** Capacidade total de um reservatorio aberto. */
    default int capacity() {
        return available() + room();
    }
}
