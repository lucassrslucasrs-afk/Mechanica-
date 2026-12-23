package com.mechanica.industrial.processing;

import com.mechanica.materials.SourceRef;
import java.util.ArrayList;
import java.util.List;

/**
 * Um processo, vindo de datapack (data/&lt;ns&gt;/mechanica/process/). Nao traz a energia: ela sai do material e da
 * transformacao, entao mudar o material muda o tempo e a maquina necessaria.
 *
 * @param machine {@link ProcessKind#id}
 * @param material material do Modulo 07 ("mechanica:stone"); vazio = usar {@code custom}
 * @param custom propriedades quando nao ha material cadastrado
 * @param volume m³ de material por lote
 * @param feedMillimeters tamanho dos pedacos que entram (britar, moer)
 * @param productMillimeters tamanho dos que saem
 * @param strain deformacao (prensar, compactar)
 */
public record ProcessDefinition(String machine, List<Ingredient> inputs, List<Product> outputs, String material, Custom custom,
                                double volume, double feedMillimeters, double productMillimeters, double strain) {
    /** Quantidade de um item ou tag ("#ns:caminho"). */
    public record Ingredient(String item, int count) {}

    /** @param chance de sair, de 0 a 1 */
    public record Product(String item, int count, double chance) {}

    /** @param density kg/m³ @param hardness escala de Mohs @param tensileMegapascals resistencia a tracao */
    public record Custom(double density, double hardness, double tensileMegapascals) {
        public static final Custom NONE = new Custom(0, 0, 0);
    }

    private static final int MAX_STACK = 64;

    public ProcessDefinition {
        inputs = List.copyOf(inputs);
        outputs = List.copyOf(outputs);
    }

    /** Erros, vazio se vale. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        ProcessKind kind = ProcessKind.byId(machine).orElse(null);
        if (kind == null) {
            errors.add("maquina desconhecida: '" + machine + "'");
        }
        if (inputs.isEmpty() || inputs.size() > ProcessKind.INPUT_SLOTS) {
            errors.add("de 1 a " + ProcessKind.INPUT_SLOTS + " entradas");
        }
        if (outputs.isEmpty() || outputs.size() > ProcessKind.OUTPUT_SLOTS) {
            errors.add("de 1 a " + ProcessKind.OUTPUT_SLOTS + " saidas");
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
        if (material.isEmpty() && !(custom.density() > 0.0 && custom.hardness() >= 0.0 && custom.tensileMegapascals() >= 0.0
                && Double.isFinite(custom.density() + custom.hardness() + custom.tensileMegapascals()))) {
            errors.add("sem material e sem propriedades proprias");
        }
        if (!(volume > 0.0) || !Double.isFinite(volume)) {
            errors.add("volume deve ser > 0");
        }
        if (kind != null) {
            if (kind.method() == ProcessKind.Method.CRUSH && !(feedMillimeters > productMillimeters && productMillimeters > 0.0
                    && Double.isFinite(feedMillimeters))) {
                errors.add("feed_mm deve ser maior que product_mm");
            }
            if (kind.method() == ProcessKind.Method.FORM && !(strain > 0.0 && strain <= 5.0)) {
                errors.add("strain deve estar em (0, 5]");
            }
        }
        return errors;
    }
}
