package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.propulsion.PropulsionState;
import com.mechanica.backpack.propulsion.ThrustMode;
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
public record BackpackModuleData(PropulsionState state, boolean enabled, int intensity, boolean electricFirst, int mode, double wearA, double wearB) {
    public static final BackpackModuleData NEW = new BackpackModuleData(PropulsionState.COLD, true, 100, false, ThrustMode.ASCENT.ordinal(), 1.0, 1.0);

    public BackpackModuleData {
        intensity = Math.clamp(intensity, 25, 100);
        mode = Math.floorMod(mode, ThrustMode.values().length);
        wearA = Double.isFinite(wearA) ? Math.clamp(wearA, 0.0, 1.0) : 1.0;
        wearB = Double.isFinite(wearB) ? Math.clamp(wearB, 0.0, 1.0) : 1.0;
    }

    public BackpackModuleData(PropulsionState state, boolean enabled, int intensity, boolean electricFirst) {
        this(state, enabled, intensity, electricFirst, ThrustMode.ASCENT.ordinal(), 1.0, 1.0);
    }

    public ThrustMode thrustMode() {
        return ThrustMode.values()[mode];
    }

    /** Fracao do empuxo que as pecas gastas ainda dao. */
    public double health() {
        return com.mechanica.backpack.propulsion.PropulsionWear.health(wearA, wearB);
    }

    public BackpackModuleData withState(PropulsionState s) {
        return new BackpackModuleData(s, enabled, intensity, electricFirst, mode, wearA, wearB);
    }

    public BackpackModuleData withWear(double a, double b) {
        return new BackpackModuleData(state, enabled, intensity, electricFirst, mode, a, b);
    }

    /** As escolhas de outro registro (da tela), com o estado e o desgaste deste. */
    public BackpackModuleData withChoicesOf(BackpackModuleData o) {
        return new BackpackModuleData(state, o.enabled, o.intensity, o.electricFirst, o.mode, wearA, wearB);
    }

    public BackpackModuleData toggle() {
        return new BackpackModuleData(state, !enabled, intensity, electricFirst, mode, wearA, wearB);
    }

    /** 100 -> 25 -> 50 -> 75 -> 100. */
    public BackpackModuleData nextIntensity() {
        return new BackpackModuleData(state, enabled, intensity >= 100 ? 25 : intensity + 25, electricFirst, mode, wearA, wearB);
    }

    public BackpackModuleData swapPrimary() {
        return new BackpackModuleData(state, enabled, intensity, !electricFirst, mode, wearA, wearB);
    }

    public BackpackModuleData nextMode() {
        return new BackpackModuleData(state, enabled, intensity, electricFirst, mode + 1, wearA, wearB);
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
            Codec.BOOL.optionalFieldOf("electric_first", false).forGetter(BackpackModuleData::electricFirst),
            Codec.INT.optionalFieldOf("mode", ThrustMode.ASCENT.ordinal()).forGetter(BackpackModuleData::mode),
            Codec.DOUBLE.optionalFieldOf("wear_a", 1.0).forGetter(BackpackModuleData::wearA),
            Codec.DOUBLE.optionalFieldOf("wear_b", 1.0).forGetter(BackpackModuleData::wearB)).apply(i, BackpackModuleData::new));
    public static final StreamCodec<ByteBuf, BackpackModuleData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
