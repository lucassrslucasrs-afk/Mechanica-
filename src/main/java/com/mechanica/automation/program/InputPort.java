package com.mechanica.automation.program;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;

/** @param quantity grandeza lida do bloco vizinho; nulo = sinal de redstone */
public record InputPort(Face face, Quantity quantity) {}
