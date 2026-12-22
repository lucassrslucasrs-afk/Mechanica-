package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.api.energy.EnergyType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de tipos de energia. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModEnergyTypes {
    private ModEnergyTypes() {}

    public static final DeferredRegister<EnergyType> REGISTER =
            DeferredRegister.create(MechanicaRegistries.ENERGY_TYPE_KEY, MechanicaConstants.MOD_ID);
}
