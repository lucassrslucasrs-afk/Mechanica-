package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.mechanics.ExoThrusters;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** O capacitor e a temperatura dos propulsores, salvos no peitoral (e mandados ao cliente, que decide o salto com eles). */
public final class ExoThrustState {
    private ExoThrustState() {}

    public static final Codec<ExoThrusters.State> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("capacitor").forGetter(ExoThrusters.State::capacitor), Codec.DOUBLE.fieldOf("kelvin").forGetter(ExoThrusters.State::kelvin),
            Codec.DOUBLE.fieldOf("seconds").forGetter(ExoThrusters.State::seconds), Codec.BOOL.fieldOf("locked").forGetter(ExoThrusters.State::locked))
            .apply(i, ExoThrusters.State::new));
    public static final StreamCodec<ByteBuf, ExoThrusters.State> STREAM = ByteBufCodecs.fromCodec(CODEC);

    /** Mudanca que vale mandar: 200 J, 1 K, 1 s de uso ou a trava. */
    public static boolean differs(ExoThrusters.State a, ExoThrusters.State b) {
        return b == null || a.locked() != b.locked() || Math.abs(a.capacitor() - b.capacitor()) >= 200.0 || Math.abs(a.kelvin() - b.kelvin()) >= 1.0
                || Math.abs(a.seconds() - b.seconds()) >= 1.0;
    }
}
