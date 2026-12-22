package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.api.instrument.InstrumentType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de instrumentos. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModInstruments {
    private ModInstruments() {}

    public static final DeferredRegister<InstrumentType> REGISTER =
            DeferredRegister.create(MechanicaRegistries.INSTRUMENT_TYPE_KEY, MechanicaConstants.MOD_ID);
}
