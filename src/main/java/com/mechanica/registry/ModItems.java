package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de itens. */
public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(MechanicaConstants.MOD_ID);
}
