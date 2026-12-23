package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.api.instrument.InstrumentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de instrumentos. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModInstruments {
    private ModInstruments() {}

    public static final DeferredRegister<InstrumentType> REGISTER =
            DeferredRegister.create(MechanicaRegistries.INSTRUMENT_TYPE_KEY, MechanicaConstants.MOD_ID);

    public static final DeferredHolder<InstrumentType, InstrumentType> AIRSPEED = instrument("airspeed");
    public static final DeferredHolder<InstrumentType, InstrumentType> ALTIMETER = instrument("altimeter");
    public static final DeferredHolder<InstrumentType, InstrumentType> VARIOMETER = instrument("variometer");
    public static final DeferredHolder<InstrumentType, InstrumentType> COMPASS = instrument("compass");
    public static final DeferredHolder<InstrumentType, InstrumentType> HORIZON = instrument("horizon");
    public static final DeferredHolder<InstrumentType, InstrumentType> THROTTLE = instrument("throttle");
    public static final DeferredHolder<InstrumentType, InstrumentType> POWER = instrument("power");

    private static DeferredHolder<InstrumentType, InstrumentType> instrument(String name) {
        return REGISTER.register(name, () -> new InstrumentType("instrument.mechanica." + name));
    }
}
