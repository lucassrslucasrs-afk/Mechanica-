package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.energy.ExoProfile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O que o jogador escolheu no peitoral: perfil, visao noturna, propulsores, reparador e o alcance do ima.
 *
 * @param magnetRange alcance do ima (blocos, 0 a 6; 0 desliga)
 */
public record ExoSettings(ExoProfile profile, boolean nightVision, boolean thrusters, boolean repair, int magnetRange) {
    public static final int MAX_MAGNET = 6;
    public static final ExoSettings DEFAULT = new ExoSettings(ExoProfile.BALANCED, false);
    public static final Codec<ExoSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(ExoProfile::valueOf, ExoProfile::name).fieldOf("profile").forGetter(ExoSettings::profile),
            Codec.BOOL.fieldOf("night_vision").forGetter(ExoSettings::nightVision),
            Codec.BOOL.optionalFieldOf("thrusters", true).forGetter(ExoSettings::thrusters),
            Codec.BOOL.optionalFieldOf("repair", true).forGetter(ExoSettings::repair),
            Codec.INT.optionalFieldOf("magnet", MAX_MAGNET).forGetter(ExoSettings::magnetRange)).apply(i, ExoSettings::new));
    public static final StreamCodec<ByteBuf, ExoSettings> STREAM = ByteBufCodecs.fromCodec(CODEC);

    public ExoSettings {
        magnetRange = Math.clamp(magnetRange, 0, MAX_MAGNET);
    }

    public ExoSettings(ExoProfile profile, boolean nightVision) {
        this(profile, nightVision, true, true, MAX_MAGNET);
    }

    public ExoSettings withProfile(ExoProfile p) {
        return new ExoSettings(p, nightVision, thrusters, repair, magnetRange);
    }

    public ExoSettings withNightVision(boolean on) {
        return new ExoSettings(profile, on, thrusters, repair, magnetRange);
    }

    public ExoSettings withThrusters(boolean on) {
        return new ExoSettings(profile, nightVision, on, repair, magnetRange);
    }

    public ExoSettings withRepair(boolean on) {
        return new ExoSettings(profile, nightVision, thrusters, on, magnetRange);
    }

    public ExoSettings withMagnet(int range) {
        return new ExoSettings(profile, nightVision, thrusters, repair, range);
    }
}
