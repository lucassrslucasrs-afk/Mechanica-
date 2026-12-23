package com.mechanica.automation.program;

import com.mechanica.api.network.Face;

/** @param command verdadeiro = comando para o atuador vizinho; falso = sinal de redstone */
public record OutputPort(Face face, boolean command) {}
