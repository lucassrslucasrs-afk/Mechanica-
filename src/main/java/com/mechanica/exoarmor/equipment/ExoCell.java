package com.mechanica.exoarmor.equipment;

import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.exoarmor.energy.ExoElectrics;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A bateria do mod dentro do peitoral: o tipo e a carga, como na bateria que sai do mundo. */
public record ExoCell(BatteryTier tier, PackedBattery charge) {
    public static final Codec<ExoCell> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(BatteryTier::valueOf, BatteryTier::name).fieldOf("tier").forGetter(ExoCell::tier),
            PackedBattery.CODEC.fieldOf("charge").forGetter(ExoCell::charge)).apply(i, ExoCell::new));
    public static final StreamCodec<ByteBuf, ExoCell> STREAM = ByteBufCodecs.fromCodec(CODEC);

    public BatteryState state() {
        double cap = tier.spec().capacityJoules() * charge.health();
        return new BatteryState(Math.min(charge.joules(), cap), ExoElectrics.BACK_KELVIN, charge.health(), charge.moved());
    }

    public ExoCell with(BatteryState s) {
        return new ExoCell(tier, new PackedBattery(s.storedJoules(), Math.max(1.0e-9, s.health()), Math.min(1.0e15, s.throughputJoules())));
    }

    /** Massa da bateria (kg), a mesma do bloco. */
    public double massKg() {
        return switch (tier) {
            case BASIC -> 40.0;
            case ADVANCED -> 110.0;
            case INDUSTRIAL -> 280.0;
            case CRYSTAL -> 300.0;
        };
    }
}
