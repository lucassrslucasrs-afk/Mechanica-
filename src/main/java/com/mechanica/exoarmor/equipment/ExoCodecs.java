package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Como o estado das pecas e salvo e enviado. */
public final class ExoCodecs {
    private ExoCodecs() {}

    public static final Codec<ExoCondition> CONDITION = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("integrity").forGetter(ExoCondition::integrity),
            Codec.DOUBLE.fieldOf("mechanism").forGetter(ExoCondition::mechanism)).apply(i, ExoCondition::new));

    public static final StreamCodec<ByteBuf, ExoCondition> CONDITION_STREAM = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, ExoCondition::integrity, ByteBufCodecs.DOUBLE, ExoCondition::mechanism, ExoCondition::new);
}
