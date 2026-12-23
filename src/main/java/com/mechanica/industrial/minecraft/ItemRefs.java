package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.processing.ProcessDefinition;
import com.mechanica.materials.SourceRef;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Itens citados por texto nos datapacks. */
final class ItemRefs {
    /** Um funil insistente pergunta o mesmo muitas vezes por segundo: o texto e lido uma vez so. */
    private static final Map<String, Predicate<ItemStack>> REFS = new ConcurrentHashMap<>();

    private ItemRefs() {}

    static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalArgumentException("item desconhecido " + id));
    }

    static List<ItemStack> stacks(List<ProcessDefinition.Product> products) {
        return products.stream().map(p -> new ItemStack(item(p.item()), p.count())).toList();
    }

    /** Verdadeiro se o item e o citado, direto ou por tag ("#ns:caminho"). */
    static boolean matches(ItemStack stack, String ref) {
        return !stack.isEmpty() && REFS.computeIfAbsent(ref, ItemRefs::compile).test(stack);
    }

    private static Predicate<ItemStack> compile(String ref) {
        SourceRef r = SourceRef.parse(ref).orElseThrow();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(r.namespace(), r.path());
        if (r.tag()) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, id);
            return stack -> stack.is(tag);
        }
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        return item == null ? stack -> false : stack -> stack.is(item);
    }
}
