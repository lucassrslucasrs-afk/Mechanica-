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

    private static final Codec<com.mechanica.exoarmor.modules.ExoModule> MODULE = Codec.STRING.xmap(com.mechanica.exoarmor.modules.ExoModule::valueOf, Enum::name);
    private static final Codec<com.mechanica.exoarmor.modules.ExoUpgrade> UPGRADE = Codec.STRING.xmap(com.mechanica.exoarmor.modules.ExoUpgrade::valueOf, Enum::name);

    /** Modulos e componentes instalados numa peca. */
    public static final Codec<com.mechanica.exoarmor.modules.ExoParts> PARTS = RecordCodecBuilder.create(i -> i.group(
            MODULE.listOf().optionalFieldOf("modules", java.util.List.of()).forGetter(com.mechanica.exoarmor.modules.ExoParts::modules),
            UPGRADE.listOf().optionalFieldOf("upgrades", java.util.List.of()).forGetter(p -> java.util.List.copyOf(p.upgrades())))
            .apply(i, (m, u) -> new com.mechanica.exoarmor.modules.ExoParts(m, java.util.Set.copyOf(u))));

    public static final StreamCodec<ByteBuf, com.mechanica.exoarmor.modules.ExoParts> PARTS_STREAM = ByteBufCodecs.fromCodec(PARTS);
}
