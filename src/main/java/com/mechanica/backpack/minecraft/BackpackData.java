package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.energy.BackpackSettings;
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
public record BackpackData(int generation, ItemContainerContents contents, BackpackSettings settings) {
    public static final BackpackData NEW = new BackpackData(1, ItemContainerContents.EMPTY, BackpackSettings.DEFAULT);

    public BackpackData(int generation, ItemContainerContents contents) {
        this(generation, contents, BackpackSettings.DEFAULT);
    }

    public static final Codec<BackpackData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("generation").forGetter(BackpackData::generation),
            ItemContainerContents.CODEC.optionalFieldOf("items", ItemContainerContents.EMPTY).forGetter(BackpackData::contents),
            BackpackCodecs.SETTINGS.optionalFieldOf("settings", BackpackSettings.DEFAULT).forGetter(BackpackData::settings)).apply(i, BackpackData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackData::generation,
            ItemContainerContents.STREAM_CODEC, BackpackData::contents,
            BackpackCodecs.SETTINGS_STREAM, BackpackData::settings, BackpackData::new);

    public BackpackGeneration gen() {
        return BackpackGeneration.of(generation);
    }

    public BackpackData withGeneration(int level) {
        return new BackpackData(level, contents, settings);
    }

    /** Os 55 espacos, copiados. */
    public NonNullList<ItemStack> items() {
        NonNullList<ItemStack> out = NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
        contents.copyInto(out);
        return out;
    }

    public BackpackData withItems(NonNullList<ItemStack> items) {
        return new BackpackData(generation, ItemContainerContents.fromItems(items), settings);
    }

    public BackpackData withSettings(BackpackSettings s) {
        return new BackpackData(generation, contents, s);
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
        double cells = 0.0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.getItem() instanceof BackpackBatteryItem b) {
                cells += b.cell().massKg(); // bateria pesa o que pesa, nao como pilha
                continue;
            }
            if (s.getItem() instanceof BackpackPropulsionItem m) {
                cells += m.massKg(s); // modulo com a agua e o combustivel
                continue;
            }
            counts[i] = s.getCount();
            max[i] = s.getMaxStackSize();
        }
        return gen().frameKg() + cells + BackpackLayout.contentKg(counts, max);
    }
}
