package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.energy.ExoProfile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** O que o jogador escolheu no peitoral: perfil e se a visao noturna esta ligada. */
public record ExoSettings(ExoProfile profile, boolean nightVision) {
    public static final ExoSettings DEFAULT = new ExoSettings(ExoProfile.BALANCED, false);
    public static final Codec<ExoSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(ExoProfile::valueOf, ExoProfile::name).fieldOf("profile").forGetter(ExoSettings::profile),
            Codec.BOOL.fieldOf("night_vision").forGetter(ExoSettings::nightVision)).apply(i, ExoSettings::new));
    public static final StreamCodec<ByteBuf, ExoSettings> STREAM = ByteBufCodecs.fromCodec(CODEC);
}
