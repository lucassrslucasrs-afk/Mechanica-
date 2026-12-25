package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.storage.BatterySpec;
import com.mechanica.electrical.storage.BatteryState;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Carga e desgaste de uma bateria na mochila. A temperatura fica de fora: no caminho, ela se iguala a do lugar.
 *
 * @param joules energia guardada
 * @param health capacidade que resta, de 0 a 1
 * @param moved energia que ja passou por ela na vida toda
 */
public record PackedBattery(double joules, double health, double moved) {
    private static final double MAX_JOULES = 1.0e15;
    private static final double MIN_HEALTH = 1.0e-9;

    public static final Codec<PackedBattery> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.doubleRange(0.0, MAX_JOULES).fieldOf("joules").forGetter(PackedBattery::joules),
            Codec.doubleRange(MIN_HEALTH, 1.0).optionalFieldOf("health", 1.0).forGetter(PackedBattery::health),
            Codec.doubleRange(0.0, MAX_JOULES).optionalFieldOf("moved", 0.0).forGetter(PackedBattery::moved)).apply(i, PackedBattery::new));
    public static final StreamCodec<ByteBuf, PackedBattery> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** Nulo se nunca foi usada: assim ela se empilha com as novas. */
    static PackedBattery of(BatteryState state) {
        return state.storedJoules() == 0.0 && state.health() == 1.0 ? null
                : new PackedBattery(state.storedJoules(), state.health(), Math.min(MAX_JOULES, state.throughputJoules()));
    }

    /** Um item feito por comando pode dizer mais do que cabe. */
    double joulesIn(BatterySpec spec) {
        return Math.min(joules, spec.capacityJoules() * health);
    }

    /** De 0 a 1, do que ela ainda aguenta. */
    double charge(BatterySpec spec) {
        return joulesIn(spec) / (spec.capacityJoules() * health);
    }

    BatteryState unpack(BatterySpec spec, double kelvin) {
        return new BatteryState(joulesIn(spec), kelvin, health, moved);
    }
}
