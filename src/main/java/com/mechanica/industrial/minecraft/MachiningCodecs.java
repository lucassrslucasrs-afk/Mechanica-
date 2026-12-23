package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.machining.CuttingTool;
import com.mechanica.industrial.machining.MachiningDefinition;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Codecs da fabricacao, com validacao ao carregar datapacks. */
public final class MachiningCodecs {
    public static final Codec<MachiningDefinition> OPERATION = RecordCodecBuilder.<MachiningDefinition>create(i -> i.group(
            Codec.STRING.fieldOf("machine").forGetter(MachiningDefinition::machine),
            ProcessCodecs.INGREDIENT.listOf().fieldOf("inputs").forGetter(MachiningDefinition::inputs),
            ProcessCodecs.PRODUCT.listOf().fieldOf("outputs").forGetter(MachiningDefinition::outputs),
            Codec.STRING.optionalFieldOf("material", "").forGetter(MachiningDefinition::material),
            Codec.DOUBLE.optionalFieldOf("removed_cm3", 0.0).forGetter(MachiningDefinition::removedCubicCentimeters),
            Codec.DOUBLE.optionalFieldOf("energy_j", 0.0).forGetter(MachiningDefinition::joules),
            Codec.DOUBLE.fieldOf("tolerance_mm").forGetter(MachiningDefinition::toleranceMillimeters)
    ).apply(i, MachiningDefinition::new)).validate(d -> result(d, d.validate()));

    public static final Codec<CuttingTool> TOOL = RecordCodecBuilder.<CuttingTool>create(i -> i.group(
            Codec.STRING.fieldOf("item").forGetter(CuttingTool::item),
            Codec.DOUBLE.fieldOf("hardness").forGetter(CuttingTool::hardness),
            Codec.DOUBLE.optionalFieldOf("finish", 1.0).forGetter(CuttingTool::finish)
    ).apply(i, CuttingTool::new)).validate(t -> result(t, t.validate()));

    private MachiningCodecs() {}

    private static <T> DataResult<T> result(T value, List<String> errors) {
        return errors.isEmpty() ? DataResult.success(value) : DataResult.error(() -> "Fabricacao invalida: " + String.join("; ", errors));
    }
}
