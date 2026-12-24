package com.mechanica.world.delivery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Pedido escrito numa guia de transporte. @param owner quem o aceitou: qualquer um pode levar a carga por ele */
public record Waybill(UUID owner, Contract contract) {
    private static final Codec<Contract.Kind> KIND = Codec.STRING.xmap(Contract.Kind::valueOf, Enum::name);
    static final Codec<LoadSize> SIZE = Codec.STRING.xmap(LoadSize::valueOf, Enum::name);

    static final Codec<Contract> CONTRACT_CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Contract::id),
            KIND.fieldOf("kind").forGetter(Contract::kind),
            Codec.STRING.fieldOf("item").forGetter(Contract::item),
            Codec.intRange(1, 99).fieldOf("per_crate").forGetter(Contract::perCrate),
            Codec.intRange(1, 999).fieldOf("crates").forGetter(Contract::crates),
            SIZE.fieldOf("size").forGetter(Contract::size),
            Codec.STRING.fieldOf("dimension").forGetter(Contract::dimension),
            Codec.INT.fieldOf("x").forGetter(Contract::x),
            Codec.INT.fieldOf("z").forGetter(Contract::z)).apply(i, Contract::new));

    static final StreamCodec<RegistryFriendlyByteBuf, Contract> CONTRACT_STREAM = ByteBufCodecs.fromCodecWithRegistries(CONTRACT_CODEC);

    public static final Codec<Waybill> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Waybill::owner),
            CONTRACT_CODEC.fieldOf("contract").forGetter(Waybill::contract)).apply(i, Waybill::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Waybill> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);
}
