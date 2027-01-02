package com.mechanica.registry;

import com.mechanica.api.component.ComponentType;
import com.mechanica.api.energy.EnergyType;
import com.mechanica.api.instrument.InstrumentType;
import com.mechanica.api.machine.MachineCategory;
import com.mechanica.fluid.FluidCodecs;
import com.mechanica.fluid.FluidDefinition;
import com.mechanica.industrial.machining.CuttingTool;
import com.mechanica.industrial.machining.MachiningDefinition;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.AlloyRecipe;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.Casting;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.Charge;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.Treatment;
import com.mechanica.industrial.minecraft.MachiningCodecs;
import com.mechanica.industrial.minecraft.MetallurgyCodecs;
import com.mechanica.industrial.minecraft.ProcessCodecs;
import com.mechanica.industrial.processing.ProcessDefinition;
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

    /** Processos mecanicos: registry de DATAPACK (JSON em data/<ns>/mechanica/process/). */
    public static final ResourceKey<Registry<ProcessDefinition>> PROCESS_KEY =
            ResourceKey.createRegistryKey(Ids.id("process"));

    /** Metalurgia: registries de DATAPACK (data/<ns>/mechanica/charge, alloy, casting e heat_treatment). */
    public static final ResourceKey<Registry<Charge>> CHARGE_KEY = ResourceKey.createRegistryKey(Ids.id("charge"));
    public static final ResourceKey<Registry<AlloyRecipe>> ALLOY_KEY = ResourceKey.createRegistryKey(Ids.id("alloy"));
    public static final ResourceKey<Registry<Casting>> CASTING_KEY = ResourceKey.createRegistryKey(Ids.id("casting"));
    public static final ResourceKey<Registry<Treatment>> TREATMENT_KEY = ResourceKey.createRegistryKey(Ids.id("heat_treatment"));

    /** Fabricacao: registries de DATAPACK (data/<ns>/mechanica/machining e cutting_tool). */
    public static final ResourceKey<Registry<MachiningDefinition>> MACHINING_KEY = ResourceKey.createRegistryKey(Ids.id("machining"));
    public static final ResourceKey<Registry<CuttingTool>> CUTTING_TOOL_KEY = ResourceKey.createRegistryKey(Ids.id("cutting_tool"));

    /** Estacao de engenharia da exoarmadura: registry de DATAPACK (data/<ns>/mechanica/exo_station). */
    public static final ResourceKey<Registry<com.mechanica.exoarmor.crafting.ExoBlueprint>> EXO_STATION_KEY = ResourceKey.createRegistryKey(Ids.id("exo_station"));
    public static final ResourceKey<Registry<com.mechanica.backpack.station.BackpackBlueprint>> BACKPACK_STATION_KEY = ResourceKey.createRegistryKey(Ids.id("backpack_station"));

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
        event.dataPackRegistry(PROCESS_KEY, ProcessCodecs.CODEC, ProcessCodecs.CODEC);
        event.dataPackRegistry(MACHINING_KEY, MachiningCodecs.OPERATION, MachiningCodecs.OPERATION);
        event.dataPackRegistry(CUTTING_TOOL_KEY, MachiningCodecs.TOOL, MachiningCodecs.TOOL);
        event.dataPackRegistry(CHARGE_KEY, MetallurgyCodecs.CHARGE, MetallurgyCodecs.CHARGE);
        event.dataPackRegistry(ALLOY_KEY, MetallurgyCodecs.ALLOY, MetallurgyCodecs.ALLOY);
        event.dataPackRegistry(CASTING_KEY, MetallurgyCodecs.CASTING, MetallurgyCodecs.CASTING);
        event.dataPackRegistry(TREATMENT_KEY, MetallurgyCodecs.TREATMENT, MetallurgyCodecs.TREATMENT);
        event.dataPackRegistry(EXO_STATION_KEY, com.mechanica.exoarmor.crafting.ExoBlueprintCodecs.CODEC, com.mechanica.exoarmor.crafting.ExoBlueprintCodecs.CODEC);
        event.dataPackRegistry(BACKPACK_STATION_KEY, com.mechanica.backpack.station.BackpackBlueprint.CODEC, com.mechanica.backpack.station.BackpackBlueprint.CODEC);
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
