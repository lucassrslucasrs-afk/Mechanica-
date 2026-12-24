package com.mechanica.industrial.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.industrial.metallurgy.Alloy;
import com.mechanica.industrial.metallurgy.HeatTreatment;
import com.mechanica.industrial.metallurgy.MeltProperties;
import com.mechanica.industrial.metallurgy.MetalUnits;
import com.mechanica.materials.MaterialDefinition;
import com.mechanica.registry.MechanicaRegistries;
import com.mechanica.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Metalurgia do mundo atual, com itens e massas ja resolvidos. */
final class MetallurgyBook {
    record Charge(String material, double kilograms) {}

    record Casting(double kilograms, ItemStack product) {}

    record Treatment(HeatTreatment recipe, double kilograms, double specificHeat, ItemStack product) {}

    /** @param name chave de traducao */
    private record Metal(MeltProperties melt, double density, String name) {}

    private static final Map<RegistryAccess, MetallurgyBook> BOOKS = Collections.synchronizedMap(new WeakHashMap<>());

    private final Map<String, Metal> metals = new HashMap<>();
    private final Map<Item, Charge> charges = new HashMap<>();
    private final List<Alloy> alloys = new ArrayList<>();
    private final Map<Item, Map<String, Casting>> castings = new HashMap<>();
    private final Map<Item, Treatment> treatments = new HashMap<>();

    private MetallurgyBook(RegistryAccess access) {
        Registry<MaterialDefinition> materials = MechanicaRegistries.materials(access);
        for (MaterialDefinition m : materials) {
            String id = String.valueOf(materials.getKey(m));
            MeltProperties.of(m).ifPresent(p -> metals.put(id, new Metal(p, m.physical().orElseThrow().density(), m.translationKey())));
        }
        each(access, MechanicaRegistries.CHARGE_KEY, d -> charges.put(ItemRefs.item(d.item()), new Charge(d.material(), mass(d.material(), d.ingots()))));
        each(access, MechanicaRegistries.ALLOY_KEY, d -> {
            metal(d.result());
            d.parts().keySet().forEach(this::metal);
            alloys.add(d.toAlloy());
        });
        each(access, MechanicaRegistries.CASTING_KEY, d -> castings.computeIfAbsent(ItemRefs.item(d.mold()), k -> new HashMap<>())
                .put(d.material(), new Casting(mass(d.material(), d.ingots()), new ItemStack(ItemRefs.item(d.output()), d.count()))));
        each(access, MechanicaRegistries.TREATMENT_KEY, d -> treatments.put(ItemRefs.item(d.input()), new Treatment(d.toTreatment(),
                mass(d.material(), d.ingots()), metal(d.material()).melt().specificHeat(), new ItemStack(ItemRefs.item(d.output()), 1))));
    }

    /** Acrescenta como a metalurgia faz ou usa um item. */
    void describe(ItemStack wanted, List<Component> made, Set<Item> uses) {
        castings.forEach((mold, byMaterial) -> byMaterial.forEach((material, casting) -> {
            if (casting.product().is(wanted.getItem())) {
                MutableComponent in = Component.empty().append(RecipeCommand.molten(Component.translatable(metal(material).name()))).append(" + ")
                        .append(new ItemStack(mold, 1).getHoverName());
                made.add(RecipeCommand.line(ModBlocks.CASTING_TABLE.get().getName(), in, casting.product().getHoverName()));
            }
            if (wanted.is(mold)) {
                uses.add(casting.product().getItem());
            }
        }));
        treatments.forEach((input, t) -> {
            if (t.product().is(wanted.getItem())) {
                made.add(RecipeCommand.line(ModBlocks.HEAT_TREATER.get().getName(), new ItemStack(input, 1).getHoverName(), t.product().getHoverName()));
            }
            if (wanted.is(input)) {
                uses.add(t.product().getItem());
            }
        });
    }

    /** Tudo o que sai de um molde ou do forno de tratamento. */
    void each(java.util.function.Consumer<MachineRecipes.Shown> casting, java.util.function.Consumer<MachineRecipes.Shown> treatment) {
        castings.forEach((mold, byMaterial) -> byMaterial.forEach((material, c) -> casting.accept(new MachineRecipes.Shown(List.of(List.of(new ItemStack(mold, 1))),
                List.of(c.product()), List.of(1.0), RecipeCommand.molten(Component.translatable(metal(material).name()))))));
        treatments.forEach((input, t) -> treatment.accept(new MachineRecipes.Shown(List.of(List.of(new ItemStack(input, 1))), List.of(t.product()), List.of(1.0), null)));
    }

    static MetallurgyBook of(RegistryAccess access) {
        return BOOKS.computeIfAbsent(access, MetallurgyBook::new);
    }

    /** Uma definicao ruim e ignorada com aviso, sem derrubar as outras. */
    private static <T> void each(RegistryAccess access, ResourceKey<Registry<T>> key, Consumer<T> reader) {
        Registry<T> registry = access.registryOrThrow(key);
        for (T d : registry) {
            try {
                reader.accept(d);
            } catch (IllegalArgumentException e) {
                Mechanica.LOGGER.error("[mechanica] Metalurgia {} ignorada: {}", registry.getKey(d), e.getMessage());
            }
        }
    }

    private Metal metal(String id) {
        Metal m = metals.get(id);
        if (m == null) {
            throw new IllegalArgumentException("material desconhecido " + id);
        }
        return m;
    }

    private double mass(String material, double ingots) {
        return MetalUnits.kilograms(ingots, metal(material).density());
    }

    /** Nulo se o material nao existe. */
    MeltProperties melt(String material) {
        Metal m = metals.get(material);
        return m == null ? null : m.melt();
    }

    String name(String material) {
        Metal m = metals.get(material);
        return m == null ? material : m.name();
    }

    /** Nulo se o item nao pode ir ao cadinho. */
    Charge charge(ItemStack stack) {
        return stack.isEmpty() ? null : charges.get(stack.getItem());
    }

    List<Alloy> alloys() {
        return alloys;
    }

    boolean isMold(ItemStack stack) {
        return !stack.isEmpty() && castings.containsKey(stack.getItem());
    }

    /** Nulo se este molde nao serve para o metal. */
    Casting casting(ItemStack mold, String material) {
        return mold.isEmpty() ? null : castings.getOrDefault(mold.getItem(), Map.of()).get(material);
    }

    Treatment treatment(ItemStack stack) {
        return stack.isEmpty() ? null : treatments.get(stack.getItem());
    }
}
