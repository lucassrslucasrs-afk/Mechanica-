package com.mechanica.exoarmor.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O ultimo resultado da distribuicao, guardado no peitoral para o visor mostrar. So muda quando algo mudou de verdade, para nao
 * mandar o item pela rede a toa.
 *
 * @param mask cargas ligadas ({@link com.mechanica.exoarmor.energy.ExoLoad#bit})
 * @param watts consumo (W)
 * @param regen recuperacao media do ultimo passo (W)
 * @param charge carga da bateria (0 a 1)
 * @param shed cargas que ficaram desligadas por falta de energia, reserva ou perfil
 * @param modules watts que os modulos receberam
 */
public record ExoPowerState(int mask, float watts, float regen, float charge, int shed, float modules) {
    public static final ExoPowerState OFF = new ExoPowerState(0, 0.0F, 0.0F, 0.0F, 0, 0.0F);
    public static final Codec<ExoPowerState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("mask").forGetter(ExoPowerState::mask), Codec.FLOAT.fieldOf("watts").forGetter(ExoPowerState::watts),
            Codec.FLOAT.fieldOf("regen").forGetter(ExoPowerState::regen), Codec.FLOAT.fieldOf("charge").forGetter(ExoPowerState::charge),
            Codec.INT.fieldOf("shed").forGetter(ExoPowerState::shed), Codec.FLOAT.optionalFieldOf("modules", 0.0F).forGetter(ExoPowerState::modules)).apply(i, ExoPowerState::new));
    public static final StreamCodec<ByteBuf, ExoPowerState> STREAM = ByteBufCodecs.fromCodec(CODEC);

    /** Diferenca que vale mandar de novo: outra carga ligada, 1 W, 1% de carga. */
    public boolean differs(ExoPowerState o) {
        return o == null || mask != o.mask || shed != o.shed || Math.abs(watts - o.watts) >= 1.0F || Math.abs(regen - o.regen) >= 1.0F || Math.abs(charge - o.charge) >= 0.01F || Math.abs(modules - o.modules) >= 1.0F;
    }
}
