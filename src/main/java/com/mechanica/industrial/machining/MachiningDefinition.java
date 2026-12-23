package com.mechanica.industrial.machining;

import com.mechanica.industrial.processing.ProcessDefinition.Ingredient;
import com.mechanica.industrial.processing.ProcessDefinition.Product;
import com.mechanica.materials.SourceRef;
import java.util.ArrayList;
import java.util.List;

/**
 * Uma operacao de fabricacao (datapack: data/&lt;ns&gt;/mechanica/machining/). Nas maquinas de corte a energia sai do
 * material e do volume retirado; na montadora ela e informada.
 *
 * @param machine {@link MachineTool#id}
 * @param material material cortado ("mechanica:steel"); vazio na montadora
 * @param removedCubicCentimeters volume que vira cavaco
 * @param joules energia de montagem
 * @param toleranceMillimeters maior erro aceito na peca
 */
public record MachiningDefinition(String machine, List<Ingredient> inputs, List<Product> outputs, String material,
                                  double removedCubicCentimeters, double joules, double toleranceMillimeters) {
    private static final int MAX_STACK = 64;

    public MachiningDefinition {
        inputs = List.copyOf(inputs);
        outputs = List.copyOf(outputs);
    }

    /** Erros, vazio se vale. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        MachineTool tool = MachineTool.byId(machine).orElse(null);
        if (tool == null) {
            errors.add("maquina desconhecida: '" + machine + "'");
        }
        if (inputs.isEmpty() || inputs.size() > MachineTool.INPUT_SLOTS) {
            errors.add("de 1 a " + MachineTool.INPUT_SLOTS + " entradas");
        }
        if (outputs.isEmpty() || outputs.size() > MachineTool.OUTPUT_SLOTS) {
            errors.add("de 1 a " + MachineTool.OUTPUT_SLOTS + " saidas");
        }
        for (Ingredient i : inputs) {
            if (SourceRef.parse(i.item()).isEmpty() || i.count() < 1 || i.count() > MAX_STACK) {
                errors.add("entrada invalida: " + i);
            }
        }
        for (Product p : outputs) {
            if (SourceRef.parse(p.item()).filter(r -> !r.tag()).isEmpty() || p.count() < 1 || p.count() > MAX_STACK
                    || !(p.chance() > 0.0 && p.chance() <= 1.0)) {
                errors.add("saida invalida: " + p);
            }
        }
        if (!(toleranceMillimeters > 0.0) || !Double.isFinite(toleranceMillimeters)) {
            errors.add("tolerance_mm deve ser > 0");
        }
        if (tool != null && tool.cuts() && (material.isEmpty() || !(removedCubicCentimeters > 0.0) || !Double.isFinite(removedCubicCentimeters))) {
            errors.add("corte precisa de material e removed_cm3");
        }
        if (tool != null && !tool.cuts() && !(joules > 0.0 && Double.isFinite(joules))) {
            errors.add("montagem precisa de energy_j");
        }
        return errors;
    }
}
