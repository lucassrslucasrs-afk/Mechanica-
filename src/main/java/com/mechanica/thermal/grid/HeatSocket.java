package com.mechanica.thermal.grid;

import com.mechanica.api.network.Face;

/** Bloco que troca calor com condutores encostados. */
public interface HeatSocket {
    /** Nulo se nesta face, ou agora, nao ha o que esquentar. */
    HeatPort heatPort(Face side);
}
