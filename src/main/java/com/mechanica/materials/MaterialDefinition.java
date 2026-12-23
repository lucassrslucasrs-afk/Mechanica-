package com.mechanica.materials;

import com.mechanica.api.material.IMaterial;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Definicao de um material, carregada de datapacks (registry "mechanica:material").
 *
 * <p>Modulo 06: identidade, categoria, itens/tags vanilla que o representam e um conjunto generico de
 * propriedades numericas. As propriedades FISICAS padronizadas (densidade, dureza...) estao em {@link MaterialProperty}
 * (Modulo 07): se qualquer uma for usada, todas devem ser; demais chaves sao livres, em minusculas.
 *
 * @param properties chave (a-z, 0-9, _) -> valor finito
 */
public record MaterialDefinition(
        MaterialCategory category,
        String translationKey,
        List<String> sources,
        Map<String, Double> properties) implements IMaterial {

    private static final Pattern PROPERTY_KEY = Pattern.compile("[a-z0-9_]+");

    public MaterialDefinition {
        sources = sources == null ? List.of() : List.copyOf(sources);
        properties = properties == null ? Map.of() : Map.copyOf(properties);
    }

    /** Lista de erros de validacao; vazia se a definicao e valida. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (category == null) {
            errors.add("categoria ausente");
        }
        if (translationKey == null || translationKey.isBlank()) {
            errors.add("translation_key ausente");
        }
        Set<String> seen = new HashSet<>();
        for (String s : sources) {
            if (SourceRef.parse(s).isEmpty()) {
                errors.add("fonte invalida: '" + s + "'");
            } else if (!seen.add(s)) {
                errors.add("fonte duplicada: '" + s + "'");
            }
        }
        for (Map.Entry<String, Double> e : properties.entrySet()) {
            if (!PROPERTY_KEY.matcher(e.getKey()).matches()) {
                errors.add("chave de propriedade invalida: '" + e.getKey() + "'");
            }
            if (e.getValue() == null || !Double.isFinite(e.getValue())) {
                errors.add("valor nao finito na propriedade '" + e.getKey() + "'");
            }
        }
        errors.addAll(MaterialProperty.validate(properties));
        return errors;
    }

    /** Propriedades fisicas completas, se o material as define (e e valido). */
    public Optional<PhysicalProperties> physical() {
        return PhysicalProperties.fromMap(properties);
    }
}
