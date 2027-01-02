package com.mechanica.backpack.station;

import com.mechanica.exoarmor.crafting.ExoBlueprint;
import com.mechanica.exoarmor.crafting.ExoBlueprintCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * Uma montagem da Estacao de Montagem Mecanica, lida de {@code data/mechanica/mechanica/backpack_station}: de uma geracao a
 * outra ({@code from} 0 e montar a MK-I do zero), em etapas com material e energia do eixo, como as da estacao da exoarmadura.
 */
public record BackpackBlueprint(int from, int to, List<ExoBlueprint.Stage> stages) {
    public static final Codec<BackpackBlueprint> CODEC = RecordCodecBuilder.<BackpackBlueprint>create(i -> i.group(
            Codec.INT.fieldOf("from").forGetter(BackpackBlueprint::from),
            Codec.INT.fieldOf("to").forGetter(BackpackBlueprint::to),
            ExoBlueprintCodecs.STAGE.listOf().fieldOf("stages").forGetter(BackpackBlueprint::stages)).apply(i, BackpackBlueprint::new))
            .validate(b -> b.validate().isEmpty() ? DataResult.success(b) : DataResult.error(() -> String.join("; ", b.validate())));

    public BackpackBlueprint {
        stages = List.copyOf(stages);
    }

    public List<String> validate() {
        List<String> out = new ArrayList<>();
        if (to != from + 1 || from < 0 || to > 5) {
            out.add("geracao " + from + " -> " + to);
        }
        if (stages.isEmpty()) {
            out.add("sem etapas");
        }
        return out;
    }
}
