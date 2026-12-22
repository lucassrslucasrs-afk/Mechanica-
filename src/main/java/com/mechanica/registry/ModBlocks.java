package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de blocos. */
public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(MechanicaConstants.MOD_ID);
}
