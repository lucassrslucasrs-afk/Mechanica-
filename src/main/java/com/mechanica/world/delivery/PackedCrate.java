package com.mechanica.world.delivery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** O que ha num caixote de carga: sempre um caixote inteiro de um pedido. */
public record PackedCrate(Waybill waybill) {
    public static final Codec<PackedCrate> CODEC = RecordCodecBuilder.create(i -> i.group(Waybill.CODEC.fieldOf("waybill").forGetter(PackedCrate::waybill)).apply(i, PackedCrate::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PackedCrate> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);
}
