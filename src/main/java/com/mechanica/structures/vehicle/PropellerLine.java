package com.mechanica.structures.vehicle;

import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.Map;

/**
 * Caminho da forca de um ou mais motores ate as helices. O cubo da helice tem a propria reducao, por isso a relacao das engrenagens nao
 * muda o empuxo: so a perda de cada encaixe conta.
 *
 * @param share parte da potencia maxima de cada helice que os motores conseguem dar, de 0 a 1
 * @param jammed as engrenagens se contradizem: nada gira
 * @param ratios rotacao de cada bloco em relacao ao primeiro motor
 */
record PropellerLine(List<GridPos> propellers, double share, boolean jammed, Map<GridPos, Double> ratios) {
    PropellerLine {
        propellers = List.copyOf(propellers);
        ratios = Map.copyOf(ratios);
    }
}
