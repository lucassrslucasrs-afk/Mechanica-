package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Tudo o que a mochila e: a geracao e os 55 espacos. Fica no item da mochila quando ela esta solta e no peitoral quando esta
 * montada; montar e desmontar so muda de lugar este registro, entao nada se perde nem se copia.
 */
public record BackpackData(int generation, ItemContainerContents contents) {
    public static final BackpackData NEW = new BackpackData(1, ItemContainerContents.EMPTY);

    public static final Codec<BackpackData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("generation").forGetter(BackpackData::generation),
            ItemContainerContents.CODEC.optionalFieldOf("items", ItemContainerContents.EMPTY).forGetter(BackpackData::contents)).apply(i, BackpackData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackData::generation,
            ItemContainerContents.STREAM_CODEC, BackpackData::contents, BackpackData::new);

    public BackpackGeneration gen() {
        return BackpackGeneration.of(generation);
    }

    public BackpackData withGeneration(int level) {
        return new BackpackData(level, contents);
    }

    /** Os 55 espacos, copiados. */
    public NonNullList<ItemStack> items() {
        NonNullList<ItemStack> out = NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
        contents.copyInto(out);
        return out;
    }

    public BackpackData withItems(NonNullList<ItemStack> items) {
        return new BackpackData(generation, ItemContainerContents.fromItems(items));
    }

    public boolean isEmpty() {
        return contents.nonEmptyStream().findAny().isEmpty();
    }

    /** Quantas pilhas ocupadas. */
    public int used() {
        return (int) contents.nonEmptyStream().count();
    }

    /** Estrutura mais conteudo (kg). */
    public double massKg() {
        NonNullList<ItemStack> items = items();
        int[] counts = new int[items.size()];
        int[] max = new int[items.size()];
        for (int i = 0; i < items.size(); i++) {
            counts[i] = items.get(i).getCount();
            max[i] = items.get(i).getMaxStackSize();
        }
        return gen().frameKg() + BackpackLayout.contentKg(counts, max);
    }
}
