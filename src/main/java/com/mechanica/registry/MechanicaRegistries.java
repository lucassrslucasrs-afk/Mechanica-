package com.mechanica.registry;

import com.mechanica.api.component.ComponentType;
import com.mechanica.api.energy.EnergyType;
import com.mechanica.api.instrument.InstrumentType;
import com.mechanica.api.machine.MachineCategory;
import com.mechanica.fluid.FluidCodecs;
import com.mechanica.fluid.FluidDefinition;
import com.mechanica.materials.MaterialCodecs;
import com.mechanica.materials.MaterialDefinition;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.RegistryAccess;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

/**
 * Registries PROPRIOS do Mechanica (extensiveis por addons). Registries de conteudo vanilla
 * (blocos, itens, etc.) ficam nas classes Mod*. Materiais serao um registry de datapack (Modulo 06).
 */
public final class MechanicaRegistries {
    private MechanicaRegistries() {}

    public static final ResourceKey<Registry<EnergyType>> ENERGY_TYPE_KEY =
            ResourceKey.createRegistryKey(Ids.id("energy_type"));
    public static final ResourceKey<Registry<MachineCategory>> MACHINE_CATEGORY_KEY =
            ResourceKey.createRegistryKey(Ids.id("machine_category"));
    public static final ResourceKey<Registry<ComponentType>> COMPONENT_TYPE_KEY =
            ResourceKey.createRegistryKey(Ids.id("component_type"));
    public static final ResourceKey<Registry<InstrumentType>> INSTRUMENT_TYPE_KEY =
            ResourceKey.createRegistryKey(Ids.id("instrument_type"));

    /** Materiais: registry de DATAPACK (JSON em data/<ns>/mechanica/material/). */
    public static final ResourceKey<Registry<MaterialDefinition>> MATERIAL_KEY =
            ResourceKey.createRegistryKey(Ids.id("material"));

    /** Fluidos: registry de DATAPACK (JSON em data/<ns>/mechanica/fluid/). */
    public static final ResourceKey<Registry<FluidDefinition>> FLUID_KEY =
            ResourceKey.createRegistryKey(Ids.id("fluid"));

    // sync(true): sincroniza ids inteiros com clientes (necessario para rede). Ver docs de RegistryBuilder.
    public static final Registry<EnergyType> ENERGY_TYPES =
            new RegistryBuilder<>(ENERGY_TYPE_KEY).sync(true).create();
    public static final Registry<MachineCategory> MACHINE_CATEGORIES =
            new RegistryBuilder<>(MACHINE_CATEGORY_KEY).sync(true).create();
    public static final Registry<ComponentType> COMPONENT_TYPES =
            new RegistryBuilder<>(COMPONENT_TYPE_KEY).sync(true).create();
    public static final Registry<InstrumentType> INSTRUMENT_TYPES =
            new RegistryBuilder<>(INSTRUMENT_TYPE_KEY).sync(true).create();

    /** Listener de NewRegistryEvent (barramento do mod). */
    public static void onNewRegistry(NewRegistryEvent event) {
        event.register(ENERGY_TYPES);
        event.register(MACHINE_CATEGORIES);
        event.register(COMPONENT_TYPES);
        event.register(INSTRUMENT_TYPES);
    }

    /** Listener de DataPackRegistryEvent.NewRegistry (barramento do mod). */
    public static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(MATERIAL_KEY, MaterialCodecs.CODEC, MaterialCodecs.CODEC);
        event.dataPackRegistry(FLUID_KEY, FluidCodecs.CODEC, FluidCodecs.CODEC);
    }

    /** Registry de materiais do mundo/servidor atual. */
    public static Registry<MaterialDefinition> materials(RegistryAccess access) {
        return access.registryOrThrow(MATERIAL_KEY);
    }

    /** Registry de fluidos do mundo/servidor atual. */
    public static Registry<FluidDefinition> fluids(RegistryAccess access) {
        return access.registryOrThrow(FLUID_KEY);
    }
}
