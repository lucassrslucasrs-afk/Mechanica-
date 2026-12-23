package com.mechanica.industrial.metallurgy;

import com.mechanica.materials.SourceRef;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Dados de datapack da metalurgia. Cada um lista os proprios erros; vazio = vale. */
public final class MetallurgyDefinitions {
    private static final int MAX_STACK = 64;

    private MetallurgyDefinitions() {}

    /** Quanto de um material ha num item. @param ingots em lingotes (bloco = 9) */
    public record Charge(String item, String material, double ingots) {
        public List<String> validate() {
            List<String> errors = new ArrayList<>();
            plainId(item, "item", errors);
            plainId(material, "material", errors);
            positive(ingots, "ingots", errors);
            return errors;
        }
    }

    /** @see Alloy */
    public record AlloyRecipe(String result, Map<String, Double> parts, double minKelvin, double rateKgPerS) {
        public List<String> validate() {
            try {
                toAlloy();
                return List.of();
            } catch (IllegalArgumentException e) {
                return List.of(e.getMessage());
            }
        }

        public Alloy toAlloy() {
            return new Alloy(result, parts, minKelvin, rateKgPerS);
        }
    }

    /** Peca moldada. @param mold item do molde, que nao se gasta */
    public record Casting(String material, String mold, double ingots, String output, int count) {
        public List<String> validate() {
            List<String> errors = new ArrayList<>();
            plainId(material, "material", errors);
            plainId(mold, "mold", errors);
            plainId(output, "output", errors);
            positive(ingots, "ingots", errors);
            if (count < 1 || count > MAX_STACK) {
                errors.add("count invalido: " + count);
            }
            return errors;
        }
    }

    /** Tratamento termico de um item. @see HeatTreatment */
    public record Treatment(String input, String output, String material, double ingots, double soakKelvin, double soakSeconds, boolean quench) {
        public List<String> validate() {
            List<String> errors = new ArrayList<>();
            plainId(input, "input", errors);
            plainId(output, "output", errors);
            plainId(material, "material", errors);
            positive(ingots, "ingots", errors);
            positive(soakKelvin, "soak_kelvin", errors);
            positive(soakSeconds, "soak_seconds", errors);
            return errors;
        }

        public HeatTreatment toTreatment() {
            return new HeatTreatment(soakKelvin, soakSeconds, quench);
        }
    }

    private static void plainId(String id, String field, List<String> errors) {
        if (SourceRef.parse(id).filter(r -> !r.tag()).isEmpty()) {
            errors.add(field + " invalido: '" + id + "'");
        }
    }

    private static void positive(double v, String field, List<String> errors) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            errors.add(field + " deve ser > 0");
        }
    }
}
