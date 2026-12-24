package com.mechanica.industrial.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.industrial.machining.CuttingTool;
import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.machining.MachiningDefinition;
import com.mechanica.industrial.processing.ProcessDefinition;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Operacoes de fabricacao e ferramentas do mundo atual. */
final class MachiningBook {
    /** @param material nulo na montadora */
    record Entry(MachiningDefinition definition, PhysicalProperties material) {}

    private static final Map<RegistryAccess, MachiningBook> BOOKS = Collections.synchronizedMap(new WeakHashMap<>());

    private final Map<MachineTool, List<BatchMachineBlockEntity.Recipe>> byMachine = new EnumMap<>(MachineTool.class);
    private final Map<String, Entry> entries = new HashMap<>();
    private final Map<Item, CuttingTool> tools = new HashMap<>();

    private MachiningBook(RegistryAccess access) {
        for (MachineTool t : MachineTool.values()) {
            byMachine.put(t, new ArrayList<>());
        }
        Registry<MachiningDefinition> registry = access.registryOrThrow(MechanicaRegistries.MACHINING_KEY);
        for (MachiningDefinition d : registry) {
            String id = String.valueOf(registry.getKey(d));
            try {
                Entry entry = new Entry(d, d.material().isEmpty() ? null : ProcessBook.material(access, d.material()));
                BatchMachineBlockEntity.Recipe recipe = new BatchMachineBlockEntity.Recipe(id, d.inputs(), ItemRefs.stacks(d.outputs()),
                        d.outputs().stream().map(ProcessDefinition.Product::chance).toList());
                entries.put(id, entry);
                byMachine.get(MachineTool.byId(d.machine()).orElseThrow()).add(recipe);
            } catch (IllegalArgumentException e) {
                Mechanica.LOGGER.error("[mechanica] Fabricacao {} ignorada: {}", id, e.getMessage());
            }
        }
        byMachine.values().forEach(l -> l.sort((a, b) -> a.id().compareTo(b.id())));
        for (CuttingTool t : access.registryOrThrow(MechanicaRegistries.CUTTING_TOOL_KEY)) {
            try {
                tools.put(ItemRefs.item(t.item()), t);
            } catch (IllegalArgumentException e) {
                Mechanica.LOGGER.error("[mechanica] Ferramenta ignorada: {}", e.getMessage());
            }
        }
    }

    static MachiningBook of(RegistryAccess access) {
        return BOOKS.computeIfAbsent(access, MachiningBook::new);
    }

    List<BatchMachineBlockEntity.Recipe> recipes(MachineTool machine) {
        return byMachine.get(machine);
    }

    Entry entry(String id) {
        return entries.get(id);
    }

    /** Nulo se o item nao e ferramenta de corte. */
    CuttingTool tool(ItemStack stack) {
        return stack.isEmpty() ? null : tools.get(stack.getItem());
    }
}
