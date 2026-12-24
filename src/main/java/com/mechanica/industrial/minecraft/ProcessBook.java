package com.mechanica.industrial.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.processing.ProcessDefinition;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.industrial.processing.ProcessMath;
import com.mechanica.materials.MaterialDefinition;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.registry.MechanicaRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;

/** Processos do mundo atual, ja com a energia calculada, separados por maquina. */
final class ProcessBook {
    private static final Map<RegistryAccess, ProcessBook> BOOKS = Collections.synchronizedMap(new WeakHashMap<>());

    private final Map<ProcessKind, List<BatchMachineBlockEntity.Recipe>> byKind = new EnumMap<>(ProcessKind.class);
    private final Map<String, MachineWork.Job> jobs = new HashMap<>();

    private ProcessBook(RegistryAccess access) {
        for (ProcessKind k : ProcessKind.values()) {
            byKind.put(k, new ArrayList<>());
        }
        Registry<ProcessDefinition> registry = access.registryOrThrow(MechanicaRegistries.PROCESS_KEY);
        for (ProcessDefinition d : registry) {
            String id = String.valueOf(registry.getKey(d));
            try {
                read(id, d, access);
            } catch (IllegalArgumentException e) {
                Mechanica.LOGGER.error("[mechanica] Processo {} ignorado: {}", id, e.getMessage());
            }
        }
        // ordem fixa: o que decide entre dois processos com a mesma entrada
        byKind.values().forEach(l -> l.sort((a, b) -> a.id().compareTo(b.id())));
    }

    static ProcessBook of(RegistryAccess access) {
        return BOOKS.computeIfAbsent(access, ProcessBook::new);
    }

    List<BatchMachineBlockEntity.Recipe> recipes(ProcessKind kind) {
        return byKind.get(kind);
    }

    MachineWork.Job job(String id) {
        return jobs.get(id);
    }

    private void read(String id, ProcessDefinition d, RegistryAccess access) {
        ProcessKind kind = ProcessKind.byId(d.machine()).orElseThrow();
        PhysicalProperties material = d.material().isEmpty() ? null : material(access, d.material());
        BatchMachineBlockEntity.Recipe recipe = new BatchMachineBlockEntity.Recipe(id, d.inputs(), ItemRefs.stacks(d.outputs()),
                d.outputs().stream().map(ProcessDefinition.Product::chance).toList());
        jobs.put(id, ProcessMath.job(id, kind, d, material));
        byKind.get(kind).add(recipe);
    }

    static PhysicalProperties material(RegistryAccess access, String id) {
        return MechanicaRegistries.materials(access).getOptional(ResourceLocation.parse(id)).flatMap(MaterialDefinition::physical)
                .orElseThrow(() -> new IllegalArgumentException("material desconhecido " + id));
    }
}
