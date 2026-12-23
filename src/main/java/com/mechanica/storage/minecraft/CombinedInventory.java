package com.mechanica.storage.minecraft;

import com.mechanica.storage.bulk.StackPacking;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Varios inventarios vistos como um. O compartimento 0 e a entrada, que escolhe o lugar sozinha; os outros mostram o que
 * ha e so deixam tirar. Assim quem tenta um por um nao conta o mesmo espaco duas vezes.
 */
final class CombinedInventory implements IItemHandler {
    /** @param reserved itens que tem lugar proprio aqui; nulo se e um inventario comum */
    record Part(IItemHandler handler, Predicate<ItemStack> reserved) {}

    private final List<Part> parts;
    /** Primeiro compartimento de cada parte. */
    private final int[] starts;
    private final int slots;

    CombinedInventory(List<Part> parts) {
        this.parts = List.copyOf(parts);
        this.starts = new int[parts.size()];
        int next = 1;
        for (int i = 0; i < starts.length; i++) {
            starts[i] = next;
            next += parts.get(i).handler().getSlots();
        }
        this.slots = next;
    }

    // ---------- guardar ----------

    /** Primeiro onde ha lugar reservado, depois junto dos iguais, por fim em qualquer espaco comum. */
    ItemStack store(ItemStack stack, boolean simulate) {
        ItemStack rest = stack;
        for (Part p : parts) {
            if (!rest.isEmpty() && p.reserved() != null && p.reserved().test(rest)) {
                rest = p.handler().insertItem(0, rest, simulate);
            }
        }
        // cada passada olha compartimentos diferentes, para uma simulacao nao contar o mesmo espaco duas vezes
        List<int[]> empty = new ArrayList<>();
        for (int i = 0; i < parts.size() && !rest.isEmpty(); i++) {
            IItemHandler handler = parts.get(i).handler();
            for (int k = 0; parts.get(i).reserved() == null && k < handler.getSlots() && !rest.isEmpty(); k++) {
                ItemStack held = handler.getStackInSlot(k);
                if (held.isEmpty()) {
                    empty.add(new int[] {i, k});
                } else if (ItemStack.isSameItemSameComponents(held, rest)) {
                    rest = handler.insertItem(k, rest, simulate);
                }
            }
        }
        for (int[] place : empty) {
            if (rest.isEmpty()) {
                break;
            }
            rest = parts.get(place[0]).handler().insertItem(place[1], rest, simulate);
        }
        return rest;
    }

    // ---------- organizar ----------

    /**
     * Leva aos lugares reservados o que e deles, junta pilhas incompletas e ordena. So mexe no que qualquer parte
     * aceitaria: o resto fica onde esta.
     *
     * @param movable itens que podem ir para qualquer parte
     * @param order nome para ordenar
     * @return o que nao coube de volta; vazio, a menos que um inventario mude de regra no meio
     */
    List<ItemStack> organize(Predicate<ItemStack> movable, Function<ItemStack, String> order) {
        List<StackPacking.Lot<ItemStack>> lots = new ArrayList<>();
        for (Part p : parts) {
            for (int i = 0; p.reserved() == null && i < p.handler().getSlots(); i++) {
                ItemStack held = p.handler().getStackInSlot(i);
                if (!held.isEmpty() && movable.test(held)) {
                    ItemStack taken = p.handler().extractItem(i, held.getCount(), false);
                    if (!taken.isEmpty()) {
                        lots.add(new StackPacking.Lot<>(taken.copyWithCount(1), taken.getCount(), taken.getMaxStackSize()));
                    }
                }
            }
        }
        lots.sort(Comparator.comparing(lot -> order.apply(lot.key())));
        List<ItemStack> left = new ArrayList<>();
        for (StackPacking.Lot<ItemStack> lot : StackPacking.pack(lots, ItemStack::isSameItemSameComponents)) {
            ItemStack rest = store(lot.key().copyWithCount(lot.count()), false);
            if (!rest.isEmpty()) {
                left.add(rest);
            }
        }
        return left;
    }

    // ---------- leitura ----------

    int partCount() {
        return parts.size();
    }

    long itemCount() {
        long sum = 0L;
        for (int i = 1; i < slots; i++) {
            sum += getStackInSlot(i).getCount();
        }
        return sum;
    }

    /** Media de quanto cada compartimento esta cheio, de 0 a 1. */
    double fillFraction() {
        double sum = 0.0;
        for (Part p : parts) {
            double part = 0.0;
            for (int i = 0; i < p.handler().getSlots(); i++) {
                ItemStack held = p.handler().getStackInSlot(i);
                if (!held.isEmpty()) {
                    int limit = p.reserved() != null ? p.handler().getSlotLimit(i) : Math.min(p.handler().getSlotLimit(i), held.getMaxStackSize());
                    part += Math.min(1.0, (double) held.getCount() / limit);
                }
            }
            sum += part / Math.max(1, p.handler().getSlots());
        }
        return parts.isEmpty() ? 0.0 : sum / parts.size();
    }

    /** Parte de um compartimento, ou -1 se e a entrada ou nao existe. */
    private int part(int slot) {
        if (slot < 1 || slot >= slots) {
            return -1;
        }
        int i = Arrays.binarySearch(starts, slot);
        while (i >= 0 && i + 1 < starts.length && starts[i + 1] == slot) {
            i++; // partes sem compartimento dividem o mesmo comeco com a seguinte
        }
        return i >= 0 ? i : -i - 2;
    }

    @Override
    public int getSlots() {
        return slots;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        int p = part(slot);
        return p < 0 ? ItemStack.EMPTY : parts.get(p).handler().getStackInSlot(slot - starts[p]);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return slot != 0 || stack.isEmpty() ? stack : store(stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        int p = part(slot);
        return p < 0 ? ItemStack.EMPTY : parts.get(p).handler().extractItem(slot - starts[p], amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        int p = part(slot);
        return p < 0 ? ItemStack.EMPTY.getMaxStackSize() : parts.get(p).handler().getSlotLimit(slot - starts[p]);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0;
    }
}
