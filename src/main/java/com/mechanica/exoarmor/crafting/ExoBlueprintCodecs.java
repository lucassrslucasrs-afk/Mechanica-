package com.mechanica.exoarmor.crafting;

import com.mechanica.exoarmor.core.ExoPiece;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;

/** Como as fabricacoes da estacao sao lidas dos arquivos (data/mechanica/mechanica/exo_station). */
public final class ExoBlueprintCodecs {
    private ExoBlueprintCodecs() {}

    private static final Codec<ExoPiece> PIECE = Codec.STRING.xmap(s -> ExoPiece.valueOf(s.toUpperCase(Locale.ROOT)), p -> p.name().toLowerCase(Locale.ROOT));
    private static final Codec<ExoBlueprint.Ingredient> INGREDIENT = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("item").forGetter(ExoBlueprint.Ingredient::item),
            Codec.INT.fieldOf("count").forGetter(ExoBlueprint.Ingredient::count)).apply(i, ExoBlueprint.Ingredient::new));
    private static final Codec<ExoBlueprint.Stage> STAGE = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(ExoBlueprint.Stage::name),
            INGREDIENT.listOf().fieldOf("inputs").forGetter(ExoBlueprint.Stage::inputs),
            Codec.DOUBLE.fieldOf("energy_j").forGetter(ExoBlueprint.Stage::energyJoules)).apply(i, ExoBlueprint.Stage::new));
    public static final Codec<ExoBlueprint> CODEC = RecordCodecBuilder.<ExoBlueprint>create(i -> i.group(
            PIECE.fieldOf("piece").forGetter(ExoBlueprint::piece),
            Codec.INT.fieldOf("from").forGetter(ExoBlueprint::from),
            Codec.INT.fieldOf("to").forGetter(ExoBlueprint::to),
            STAGE.listOf().fieldOf("stages").forGetter(ExoBlueprint::stages)).apply(i, ExoBlueprint::new))
            .validate(b -> b.validate().isEmpty() ? DataResult.success(b) : DataResult.error(() -> String.join("; ", b.validate())));
}
