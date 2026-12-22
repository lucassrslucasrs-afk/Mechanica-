package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.api.machine.MachineCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de categorias de maquinas. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModMachineCategories {
    private ModMachineCategories() {}

    public static final DeferredRegister<MachineCategory> REGISTER =
            DeferredRegister.create(MechanicaRegistries.MACHINE_CATEGORY_KEY, MechanicaConstants.MOD_ID);
}
