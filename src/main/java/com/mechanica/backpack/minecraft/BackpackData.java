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
public record BackpackData(int generation, ItemContainerContents contents, BackpackSettings settings, ItemContainerContents bays) {
    public static final BackpackData NEW = new BackpackData(1, ItemContainerContents.EMPTY, BackpackSettings.DEFAULT, ItemContainerContents.EMPTY);

    public BackpackData(int generation, ItemContainerContents contents) {
        this(generation, contents, BackpackSettings.DEFAULT, ItemContainerContents.EMPTY);
    }

    public BackpackData(int generation, ItemContainerContents contents, BackpackSettings settings) {
        this(generation, contents, settings, ItemContainerContents.EMPTY);
    }

    /** As 10 baias de expansao (cada uma com um modulo shulker ou vazia). */
    public NonNullList<ItemStack> bayItems() {
        NonNullList<ItemStack> out = NonNullList.withSize(BackpackLayout.BAYS, ItemStack.EMPTY);
        bays.copyInto(out);
        return out;
    }

    public BackpackData withBays(NonNullList<ItemStack> b) {
        return new BackpackData(generation, contents, settings, ItemContainerContents.fromItems(b));
    }

    /** Modulos shulker instalados. */
    public int modules() {
        return (int) bays.nonEmptyStream().count();
    }

    public static final Codec<BackpackData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("generation").forGetter(BackpackData::generation),
            ItemContainerContents.CODEC.optionalFieldOf("items", ItemContainerContents.EMPTY).forGetter(BackpackData::contents),
            BackpackCodecs.SETTINGS.optionalFieldOf("settings", BackpackSettings.DEFAULT).forGetter(BackpackData::settings),
            ItemContainerContents.CODEC.optionalFieldOf("bays", ItemContainerContents.EMPTY).forGetter(BackpackData::bays)).apply(i, BackpackData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackpackData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackData::generation,
            ItemContainerContents.STREAM_CODEC, BackpackData::contents,
            BackpackCodecs.SETTINGS_STREAM, BackpackData::settings,
            ItemContainerContents.STREAM_CODEC, BackpackData::bays, BackpackData::new);

    public BackpackGeneration gen() {
        return BackpackGeneration.of(generation);
    }

    public BackpackData withGeneration(int level) {
        return new BackpackData(level, contents, settings, bays);
    }

    /** Os 55 espacos, copiados. */
    public NonNullList<ItemStack> items() {
        NonNullList<ItemStack> out = NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
        contents.copyInto(out);
        return out;
    }

    public BackpackData withItems(NonNullList<ItemStack> items) {
        return new BackpackData(generation, ItemContainerContents.fromItems(items), settings, bays);
    }

    public BackpackData withSettings(BackpackSettings s) {
        return new BackpackData(generation, contents, s, bays);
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
        double modules = 0.0;
        for (ItemStack m : bayItems()) {
            if (m.getItem() instanceof ShulkerModuleItem) {
                modules += ShulkerModuleItem.massKg(m);
            }
        }
        return gen().frameKg() + cells + modules + BackpackLayout.contentKg(counts, max);
    }
}
