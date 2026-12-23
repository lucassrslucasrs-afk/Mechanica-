package com.mechanica.api.sensor;

import java.util.Map;

/**
 * Bloco ou sistema que deixa medir o que simula. Os valores sao os da propria simulacao, na unidade padrao de cada
 * {@link Quantity}, e so aparecem as grandezas que existem ali.
 */
public interface IMeasurable {
    Map<Quantity, Double> measurements();
}
