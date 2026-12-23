package com.mechanica.registry;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.core.MechanicaConstants;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de categorias de maquinas. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModMachineCategories {
    private ModMachineCategories() {}

    public static final DeferredRegister<MachineCategory> REGISTER =
            DeferredRegister.create(MechanicaRegistries.MACHINE_CATEGORY_KEY, MechanicaConstants.MOD_ID);

    public static final DeferredHolder<MachineCategory, MachineCategory> ENGINE =
            REGISTER.register("engine", () -> new MachineCategory("machine_category.mechanica.engine"));
    public static final DeferredHolder<MachineCategory, MachineCategory> MECHANICAL_PROCESSING =
            REGISTER.register("mechanical_processing", () -> new MachineCategory("machine_category.mechanica.mechanical_processing"));
    public static final DeferredHolder<MachineCategory, MachineCategory> METALLURGY =
            REGISTER.register("metallurgy", () -> new MachineCategory("machine_category.mechanica.metallurgy"));
    public static final DeferredHolder<MachineCategory, MachineCategory> HEAVY =
            REGISTER.register("heavy", () -> new MachineCategory("machine_category.mechanica.heavy"));
    public static final DeferredHolder<MachineCategory, MachineCategory> FABRICATION =
            REGISTER.register("fabrication", () -> new MachineCategory("machine_category.mechanica.fabrication"));
}
