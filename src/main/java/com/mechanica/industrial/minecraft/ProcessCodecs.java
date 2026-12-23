package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.processing.ProcessDefinition;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Codec de {@link ProcessDefinition}, com validacao ao carregar datapacks. */
public final class ProcessCodecs {
    static final Codec<ProcessDefinition.Ingredient> INGREDIENT = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("item").forGetter(ProcessDefinition.Ingredient::item),
            Codec.INT.optionalFieldOf("count", 1).forGetter(ProcessDefinition.Ingredient::count)
    ).apply(i, ProcessDefinition.Ingredient::new));

    static final Codec<ProcessDefinition.Product> PRODUCT = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("item").forGetter(ProcessDefinition.Product::item),
            Codec.INT.optionalFieldOf("count", 1).forGetter(ProcessDefinition.Product::count),
            Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter(ProcessDefinition.Product::chance)
    ).apply(i, ProcessDefinition.Product::new));

    private static final Codec<ProcessDefinition.Custom> CUSTOM = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("density").forGetter(ProcessDefinition.Custom::density),
            Codec.DOUBLE.fieldOf("hardness").forGetter(ProcessDefinition.Custom::hardness),
            Codec.DOUBLE.fieldOf("tensile_mpa").forGetter(ProcessDefinition.Custom::tensileMegapascals)
    ).apply(i, ProcessDefinition.Custom::new));

    public static final Codec<ProcessDefinition> CODEC = RecordCodecBuilder.<ProcessDefinition>create(i -> i.group(
            Codec.STRING.fieldOf("machine").forGetter(ProcessDefinition::machine),
            INGREDIENT.listOf().fieldOf("inputs").forGetter(ProcessDefinition::inputs),
            PRODUCT.listOf().fieldOf("outputs").forGetter(ProcessDefinition::outputs),
            Codec.STRING.optionalFieldOf("material", "").forGetter(ProcessDefinition::material),
            CUSTOM.optionalFieldOf("properties", ProcessDefinition.Custom.NONE).forGetter(ProcessDefinition::custom),
            Codec.DOUBLE.fieldOf("volume").forGetter(ProcessDefinition::volume),
            Codec.DOUBLE.optionalFieldOf("feed_mm", 0.0).forGetter(ProcessDefinition::feedMillimeters),
            Codec.DOUBLE.optionalFieldOf("product_mm", 0.0).forGetter(ProcessDefinition::productMillimeters),
            Codec.DOUBLE.optionalFieldOf("strain", 0.0).forGetter(ProcessDefinition::strain)
    ).apply(i, ProcessDefinition::new)).validate(d -> {
        List<String> errors = d.validate();
        return errors.isEmpty() ? DataResult.success(d) : DataResult.error(() -> "Processo invalido: " + String.join("; ", errors));
    });

    private ProcessCodecs() {}
}
