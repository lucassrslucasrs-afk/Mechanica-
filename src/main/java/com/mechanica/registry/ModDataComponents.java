package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.world.delivery.PackedCrate;
import com.mechanica.world.delivery.Waybill;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Dados que os itens do mod carregam. */
public final class ModDataComponents {
    private ModDataComponents() {}

    public static final DeferredRegister<DataComponentType<?>> REGISTER =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MechanicaConstants.MOD_ID);

    /** Conteudo de um bloco de armazenamento retirado do mundo. So existe se ele nao estava vazio. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> STORED = REGISTER.register("stored",
            () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

    /** Carga de uma bateria retirada do mundo. So existe se ela ja foi usada. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PackedBattery>> BATTERY = REGISTER.register("battery",
            () -> DataComponentType.<PackedBattery>builder().persistent(PackedBattery.CODEC).networkSynchronized(PackedBattery.STREAM_CODEC).build());

    /** Desgaste de um motor montado por pecas retirado do mundo, de 0 a 1. So existe se ele ja trabalhou. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> ENGINE_WEAR = REGISTER.register("engine_wear",
            () -> DataComponentType.<Double>builder().persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE).build());

    /** Integridade e mecanismo de uma peca da exoarmadura. So existe depois que ela levou dano ou trabalhou. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.core.ExoCondition>> EXO_CONDITION = REGISTER.register("exo_condition",
            () -> DataComponentType.<com.mechanica.exoarmor.core.ExoCondition>builder().persistent(com.mechanica.exoarmor.equipment.ExoCodecs.CONDITION)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoCodecs.CONDITION_STREAM).build());

    /** Bracadeiras montadas num peitoral da exoarmadura, com o estado delas. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.core.ExoCondition>> EXO_ARMS = REGISTER.register("exo_arms",
            () -> DataComponentType.<com.mechanica.exoarmor.core.ExoCondition>builder().persistent(com.mechanica.exoarmor.equipment.ExoCodecs.CONDITION)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoCodecs.CONDITION_STREAM).build());

    /** Bateria do mod montada no peitoral da exoarmadura. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.equipment.ExoCell>> EXO_CELL = REGISTER.register("exo_cell",
            () -> DataComponentType.<com.mechanica.exoarmor.equipment.ExoCell>builder().persistent(com.mechanica.exoarmor.equipment.ExoCell.CODEC)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoCell.STREAM).build());

    /** Perfil e interruptores escolhidos no peitoral. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.equipment.ExoSettings>> EXO_SETTINGS = REGISTER.register("exo_settings",
            () -> DataComponentType.<com.mechanica.exoarmor.equipment.ExoSettings>builder().persistent(com.mechanica.exoarmor.equipment.ExoSettings.CODEC)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoSettings.STREAM).build());

    /** Ultima distribuicao de energia, para o visor. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.equipment.ExoPowerState>> EXO_POWER = REGISTER.register("exo_power",
            () -> DataComponentType.<com.mechanica.exoarmor.equipment.ExoPowerState>builder().persistent(com.mechanica.exoarmor.equipment.ExoPowerState.CODEC)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoPowerState.STREAM).build());

    /** Volante, temperatura dos motores e ultimo resultado dos atuadores da exoarmadura. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.equipment.ExoMechState>> EXO_MECH = REGISTER.register("exo_mech",
            () -> DataComponentType.<com.mechanica.exoarmor.equipment.ExoMechState>builder().persistent(com.mechanica.exoarmor.equipment.ExoMechState.CODEC)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoMechState.STREAM).build());

    /** Modulos e componentes instalados numa peca da exoarmadura. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.modules.ExoParts>> EXO_PARTS = REGISTER.register("exo_parts",
            () -> DataComponentType.<com.mechanica.exoarmor.modules.ExoParts>builder().persistent(com.mechanica.exoarmor.equipment.ExoCodecs.PARTS)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoCodecs.PARTS_STREAM).build());

    /** Modulos e componentes das bracadeiras montadas num peitoral. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.modules.ExoParts>> EXO_ARMS_PARTS = REGISTER.register("exo_arms_parts",
            () -> DataComponentType.<com.mechanica.exoarmor.modules.ExoParts>builder().persistent(com.mechanica.exoarmor.equipment.ExoCodecs.PARTS)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoCodecs.PARTS_STREAM).build());

    /** Energia nas baterias auxiliares do peitoral (J). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> EXO_AUX = REGISTER.register("exo_aux",
            () -> DataComponentType.<Double>builder().persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE).build());

    /** Capacitor e temperatura dos propulsores da exoarmadura. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.exoarmor.mechanics.ExoThrusters.State>> EXO_THRUST = REGISTER.register("exo_thrust",
            () -> DataComponentType.<com.mechanica.exoarmor.mechanics.ExoThrusters.State>builder().persistent(com.mechanica.exoarmor.equipment.ExoThrustState.CODEC)
                    .networkSynchronized(com.mechanica.exoarmor.equipment.ExoThrustState.STREAM).build());

    /** Geracao de uma peca da exoarmadura (2 a 4; sem o componente, MK-I). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> EXO_GEN = REGISTER.register("exo_gen",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 4)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Geracao das bracadeiras montadas num peitoral. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> EXO_ARMS_GEN = REGISTER.register("exo_arms_gen",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 4)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Pedido escrito numa guia de transporte. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Waybill>> WAYBILL = REGISTER.register("waybill",
            () -> DataComponentType.<Waybill>builder().persistent(Waybill.CODEC).networkSynchronized(Waybill.STREAM_CODEC).build());

    /** De que pedido e um caixote de carga. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PackedCrate>> CRATE = REGISTER.register("crate",
            () -> DataComponentType.<PackedCrate>builder().persistent(PackedCrate.CODEC).networkSynchronized(PackedCrate.STREAM_CODEC).build());

    /** A Mochila Mecanica (geracao e os 55 espacos): no item solto ou no peitoral onde esta montada. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.backpack.minecraft.BackpackData>> BACKPACK = REGISTER.register("backpack",
            () -> DataComponentType.<com.mechanica.backpack.minecraft.BackpackData>builder().persistent(com.mechanica.backpack.minecraft.BackpackData.CODEC)
                    .networkSynchronized(com.mechanica.backpack.minecraft.BackpackData.STREAM_CODEC).cacheEncoding().build());

    /** Carga e numero de serie de uma bateria da mochila. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.backpack.minecraft.BackpackCodecs.Cell>> BACKPACK_CELL = REGISTER.register("backpack_cell",
            () -> DataComponentType.<com.mechanica.backpack.minecraft.BackpackCodecs.Cell>builder().persistent(com.mechanica.backpack.minecraft.BackpackCodecs.CELL)
                    .networkSynchronized(com.mechanica.backpack.minecraft.BackpackCodecs.CELL_STREAM).build());

    /** O ultimo passo do controlador eletrico da mochila montada (no peitoral). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.backpack.minecraft.BackpackCodecs.Status>> BACKPACK_STATUS = REGISTER.register("backpack_status",
            () -> DataComponentType.<com.mechanica.backpack.minecraft.BackpackCodecs.Status>builder().persistent(com.mechanica.backpack.minecraft.BackpackCodecs.STATUS)
                    .networkSynchronized(com.mechanica.backpack.minecraft.BackpackCodecs.STATUS_STREAM).build());

    /** Estado e escolhas de um modulo de propulsao da mochila. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mechanica.backpack.minecraft.BackpackModuleData>> BACKPACK_MODULE = REGISTER.register("backpack_module",
            () -> DataComponentType.<com.mechanica.backpack.minecraft.BackpackModuleData>builder().persistent(com.mechanica.backpack.minecraft.BackpackModuleData.CODEC)
                    .networkSynchronized(com.mechanica.backpack.minecraft.BackpackModuleData.STREAM_CODEC).build());
}
