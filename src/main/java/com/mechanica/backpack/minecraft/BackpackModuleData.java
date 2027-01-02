package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.propulsion.PropulsionState;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O que um modulo de propulsao carrega: o estado fisico (agua, calor, tanque, temperatura, rotacao) e as escolhas do jogador
 * (ligado, intensidade de 25 a 100%, e na hibrida qual fonte vem primeiro). Fica no proprio modulo, entao trocar de modulo
 * nao mistura a agua de um com o combustivel do outro.
 */
public record BackpackModuleData(PropulsionState state, boolean enabled, int intensity, boolean electricFirst) {
    public static final BackpackModuleData NEW = new BackpackModuleData(PropulsionState.COLD, true, 100, false);

    public BackpackModuleData {
        intensity = Math.clamp(intensity, 25, 100);
    }

    public BackpackModuleData withState(PropulsionState s) {
        return new BackpackModuleData(s, enabled, intensity, electricFirst);
    }

    public BackpackModuleData toggle() {
        return new BackpackModuleData(state, !enabled, intensity, electricFirst);
    }

    /** 100 -> 25 -> 50 -> 75 -> 100. */
    public BackpackModuleData nextIntensity() {
        return new BackpackModuleData(state, enabled, intensity >= 100 ? 25 : intensity + 25, electricFirst);
    }

    public BackpackModuleData swapPrimary() {
        return new BackpackModuleData(state, enabled, intensity, !electricFirst);
    }

    private static final Codec<PropulsionState> STATE = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("water", 0.0).forGetter(PropulsionState::water),
            Codec.DOUBLE.optionalFieldOf("boiler_k", PropulsionState.AMBIENT).forGetter(PropulsionState::boilerK),
            Codec.DOUBLE.optionalFieldOf("burn_j", 0.0).forGetter(PropulsionState::burnJ),
            Codec.DOUBLE.optionalFieldOf("tank_kg", 0.0).forGetter(PropulsionState::tankKg),
            Codec.DOUBLE.optionalFieldOf("tank_lhv", 43.0e6).forGetter(PropulsionState::tankLhv),
            Codec.DOUBLE.optionalFieldOf("engine_k", PropulsionState.AMBIENT).forGetter(PropulsionState::engineK),
            Codec.DOUBLE.optionalFieldOf("spool", 0.0).forGetter(PropulsionState::spool)).apply(i, PropulsionState::new));

    public static final Codec<BackpackModuleData> CODEC = RecordCodecBuilder.create(i -> i.group(
            STATE.optionalFieldOf("state", PropulsionState.COLD).forGetter(BackpackModuleData::state),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(BackpackModuleData::enabled),
            Codec.INT.optionalFieldOf("intensity", 100).forGetter(BackpackModuleData::intensity),
            Codec.BOOL.optionalFieldOf("electric_first", false).forGetter(BackpackModuleData::electricFirst)).apply(i, BackpackModuleData::new));
    public static final StreamCodec<ByteBuf, BackpackModuleData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
