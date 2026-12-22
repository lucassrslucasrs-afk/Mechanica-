package com.mechanica.registry;

import com.mechanica.api.component.ComponentType;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.materials.component.ComponentKind;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro dos tipos de componentes: um por {@link ComponentKind} (mesma instancia de {@code kind.componentType()}). */
public final class ModComponentTypes {
    private ModComponentTypes() {}

    public static final DeferredRegister<ComponentType> REGISTER =
            DeferredRegister.create(MechanicaRegistries.COMPONENT_TYPE_KEY, MechanicaConstants.MOD_ID);

    private static final Map<ComponentKind, DeferredHolder<ComponentType, ComponentType>> HOLDERS =
            new EnumMap<>(ComponentKind.class);

    static {
        for (ComponentKind kind : ComponentKind.values()) {
            HOLDERS.put(kind, REGISTER.register(kind.id(), kind::componentType));
        }
    }

    public static DeferredHolder<ComponentType, ComponentType> holder(ComponentKind kind) {
        return HOLDERS.get(kind);
    }
}
