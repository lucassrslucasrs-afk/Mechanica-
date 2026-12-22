package com.mechanica.materials;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;

/** Codec (JSON/NBT/rede) de {@link MaterialDefinition}, com validacao ao carregar datapacks. */
public final class MaterialCodecs {
    private MaterialCodecs() {}

    public static final Codec<MaterialCategory> CATEGORY = Codec.STRING.comapFlatMap(
            s -> MaterialCategory.byId(s)
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Categoria de material desconhecida: " + s)),
            MaterialCategory::id);

    public static final Codec<MaterialDefinition> CODEC = RecordCodecBuilder.<MaterialDefinition>create(instance ->
            instance.group(
                    CATEGORY.fieldOf("category").forGetter(MaterialDefinition::category),
                    Codec.STRING.fieldOf("translation_key").forGetter(MaterialDefinition::translationKey),
                    Codec.STRING.listOf().optionalFieldOf("sources", List.of()).forGetter(MaterialDefinition::sources),
                    Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("properties", Map.of())
                            .forGetter(MaterialDefinition::properties)
            ).apply(instance, MaterialDefinition::new))
            .validate(def -> {
                List<String> errors = def.validate();
                return errors.isEmpty()
                        ? DataResult.success(def)
                        : DataResult.error(() -> "Material invalido: " + String.join("; ", errors));
            });
}
