package com.mechanica.fluid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Codec (JSON/NBT/rede) de {@link FluidDefinition}, com validacao ao carregar datapacks. */
public final class FluidCodecs {
    private FluidCodecs() {}

    public static final Codec<FluidDefinition> CODEC = RecordCodecBuilder.<FluidDefinition>create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("phase").forGetter(FluidDefinition::phase),
                    Codec.STRING.fieldOf("translation_key").forGetter(FluidDefinition::translationKey),
                    Codec.STRING.listOf().optionalFieldOf("fluids", List.of()).forGetter(FluidDefinition::fluids),
                    Codec.DOUBLE.optionalFieldOf("density", 0.0).forGetter(FluidDefinition::density),
                    Codec.DOUBLE.optionalFieldOf("molar_mass", 0.0).forGetter(FluidDefinition::molarMass),
                    Codec.DOUBLE.fieldOf("viscosity").forGetter(FluidDefinition::viscosity),
                    Codec.DOUBLE.fieldOf("specific_heat").forGetter(FluidDefinition::specificHeat),
                    Codec.DOUBLE.fieldOf("min_temperature").forGetter(FluidDefinition::minTemperature),
                    Codec.DOUBLE.fieldOf("max_temperature").forGetter(FluidDefinition::maxTemperature)
            ).apply(instance, FluidDefinition::new))
            .validate(def -> {
                List<String> errors = def.validate();
                return errors.isEmpty()
                        ? DataResult.success(def)
                        : DataResult.error(() -> "Fluido invalido: " + String.join("; ", errors));
            });
}
