package com.mechanica.fluid.grid;

import com.mechanica.api.network.Face;

/** Bloco que oferece uma ponta propria para canos, com pressao. */
public interface PipeSocket {
    /** Nulo se nesta face nao ha encaixe. */
    PipePort pipePort(Face side);
}
