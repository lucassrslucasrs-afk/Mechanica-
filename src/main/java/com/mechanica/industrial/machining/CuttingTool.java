package com.mechanica.industrial.machining;

import com.mechanica.materials.SourceRef;
import java.util.ArrayList;
import java.util.List;

/**
 * Ferramenta de corte (datapack: data/&lt;ns&gt;/mechanica/cutting_tool/).
 *
 * @param hardness escala de Mohs; so corta o que for pelo menos um ponto mais mole
 * @param finish multiplica a tolerancia da maquina: abaixo de 1 deixa o acabamento melhor
 */
public record CuttingTool(String item, double hardness, double finish) {
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (SourceRef.parse(item).filter(r -> !r.tag()).isEmpty()) {
            errors.add("item invalido: '" + item + "'");
        }
        if (!(hardness > 0.0 && hardness <= 10.0)) {
            errors.add("hardness fora de (0, 10]");
        }
        if (!(finish > 0.0) || !Double.isFinite(finish)) {
            errors.add("finish deve ser > 0");
        }
        return errors;
    }
}
