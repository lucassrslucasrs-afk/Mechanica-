package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.registry.ModBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** As receitas das maquinas, para quem quer mostra-las, como o JEI. Serve no cliente: os datapacks sao enviados a ele. */
public final class MachineRecipes {
    /**
     * @param inputs por entrada, os itens que servem
     * @param chances de cada saida, de 0 a 1
     * @param note o que mais e preciso, ou nulo
     */
    public record Shown(List<List<ItemStack>> inputs, List<ItemStack> outputs, List<Double> chances, Component note) {}

    private MachineRecipes() {}

    /** Por maquina, na ordem em que aparecem. */
    public static Map<Block, List<Shown>> of(RegistryAccess access) {
        Map<Block, List<Shown>> out = new LinkedHashMap<>();
        for (ProcessKind kind : ProcessKind.values()) {
            out.put(ModBlocks.PROCESSING.get(kind).get(), shown(ProcessBook.of(access).recipes(kind)));
        }
        for (MachineTool tool : MachineTool.values()) {
            out.put(ModBlocks.MACHINE_TOOLS.get(tool).get(), shown(MachiningBook.of(access).recipes(tool)));
        }
        List<Shown> castings = new ArrayList<>();
        List<Shown> treatments = new ArrayList<>();
        MetallurgyBook.of(access).each(castings::add, treatments::add);
        out.put(ModBlocks.CASTING_TABLE.get(), castings);
        out.put(ModBlocks.HEAT_TREATER.get(), treatments);
        return out;
    }

    private static List<Shown> shown(List<BatchMachineBlockEntity.Recipe> recipes) {
        return recipes.stream().map(r -> new Shown(r.inputs().stream().map(i -> stacks(i.item(), i.count())).toList(), r.products(), r.chances(), null)).toList();
    }

    private static List<ItemStack> stacks(String ref, int count) {
        if (!ref.startsWith("#")) {
            return List.of(new ItemStack(ItemRefs.item(ref), count));
        }
        TagKey<net.minecraft.world.item.Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(ref.substring(1)));
        List<ItemStack> out = new ArrayList<>();
        for (Holder<net.minecraft.world.item.Item> h : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            out.add(new ItemStack(h, count));
        }
        return out;
    }
}
