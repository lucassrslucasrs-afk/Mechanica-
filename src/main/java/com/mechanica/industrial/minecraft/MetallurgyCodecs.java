package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.AlloyRecipe;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.Casting;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.Charge;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.Treatment;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Function;

/** Codecs da metalurgia, com validacao ao carregar datapacks. */
public final class MetallurgyCodecs {
    public static final Codec<Charge> CHARGE = checked(RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("item").forGetter(Charge::item),
            Codec.STRING.fieldOf("material").forGetter(Charge::material),
            Codec.DOUBLE.optionalFieldOf("ingots", 1.0).forGetter(Charge::ingots)
    ).apply(i, Charge::new)), Charge::validate);

    public static final Codec<AlloyRecipe> ALLOY = checked(RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("result").forGetter(AlloyRecipe::result),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("parts").forGetter(AlloyRecipe::parts),
            Codec.DOUBLE.fieldOf("min_kelvin").forGetter(AlloyRecipe::minKelvin),
            Codec.DOUBLE.optionalFieldOf("rate", 0.5).forGetter(AlloyRecipe::rateKgPerS)
    ).apply(i, AlloyRecipe::new)), AlloyRecipe::validate);

    public static final Codec<Casting> CASTING = checked(RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("material").forGetter(Casting::material),
            Codec.STRING.fieldOf("mold").forGetter(Casting::mold),
            Codec.DOUBLE.fieldOf("ingots").forGetter(Casting::ingots),
            Codec.STRING.fieldOf("output").forGetter(Casting::output),
            Codec.INT.optionalFieldOf("count", 1).forGetter(Casting::count)
    ).apply(i, Casting::new)), Casting::validate);

    public static final Codec<Treatment> TREATMENT = checked(RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("input").forGetter(Treatment::input),
            Codec.STRING.fieldOf("output").forGetter(Treatment::output),
            Codec.STRING.fieldOf("material").forGetter(Treatment::material),
            Codec.DOUBLE.fieldOf("ingots").forGetter(Treatment::ingots),
            Codec.DOUBLE.fieldOf("soak_kelvin").forGetter(Treatment::soakKelvin),
            Codec.DOUBLE.fieldOf("soak_seconds").forGetter(Treatment::soakSeconds),
            Codec.BOOL.optionalFieldOf("quench", false).forGetter(Treatment::quench)
    ).apply(i, Treatment::new)), Treatment::validate);

    private MetallurgyCodecs() {}

    private static <T> Codec<T> checked(Codec<T> codec, Function<T, List<String>> validator) {
        return codec.validate(d -> {
            List<String> errors = validator.apply(d);
            return errors.isEmpty() ? DataResult.success(d) : DataResult.error(() -> "Metalurgia invalida: " + String.join("; ", errors));
        });
    }
}
