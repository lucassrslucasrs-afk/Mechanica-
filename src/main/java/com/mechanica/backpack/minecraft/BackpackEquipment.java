package com.mechanica.backpack.minecraft;

import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.equipment.ExoArmorItem;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Montar, desmontar e abrir a mochila. Ela encaixa no quadro das costas do peitoral vestido (clique com ela na mao) e sai com o
 * peitoral na mao, agachado. O registro {@link BackpackData} so muda de lugar: do item para o peitoral e de volta.
 */
public final class BackpackEquipment {
    private BackpackEquipment() {}

    /** O peitoral vestido, se for da exoarmadura. */
    static ItemStack chest(Player player) {
        ItemStack s = player.getItemBySlot(EquipmentSlot.CHEST);
        return s.getItem() instanceof ExoArmorItem a && a.piece() == ExoPiece.CHESTPLATE ? s : ItemStack.EMPTY;
    }

    /** O peitoral vestido com uma mochila montada, ou vazio. */
    public static ItemStack worn(Player player) {
        ItemStack s = chest(player);
        return s.has(ModDataComponents.BACKPACK.get()) ? s : ItemStack.EMPTY;
    }

    public static BackpackData data(ItemStack s) {
        return s.get(ModDataComponents.BACKPACK.get());
    }

    /** Por que nao da para montar, ou nulo se da. */
    public static String refusal(Player player, ItemStack backpack) {
        ItemStack chest = chest(player);
        if (chest.isEmpty()) {
            return "need_chest";
        }
        if (chest.has(ModDataComponents.BACKPACK.get())) {
            return "has_pack";
        }
        BackpackData d = backpack.getOrDefault(ModDataComponents.BACKPACK.get(), BackpackData.NEW);
        return d.gen().fits(ExoStacks.gen(chest).level()) ? null : "weak_chest";
    }

    /** Monta a mochila da mao no peitoral vestido. Verdadeiro se montou. So no servidor. */
    public static boolean mount(Player player, ItemStack backpack) {
        String why = refusal(player, backpack);
        if (why != null) {
            BackpackData d = backpack.getOrDefault(ModDataComponents.BACKPACK.get(), BackpackData.NEW);
            player.displayClientMessage(Component.translatable("backpack.mechanica." + why, "MK-" + d.gen().chestGeneration()), true);
            return false;
        }
        ItemStack chest = chest(player);
        chest.set(ModDataComponents.BACKPACK.get(), backpack.getOrDefault(ModDataComponents.BACKPACK.get(), BackpackData.NEW));
        backpack.shrink(1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    /** Tira a mochila do peitoral e devolve o item com tudo dentro; vazio se nao havia. */
    public static ItemStack unmount(ItemStack chest) {
        BackpackData d = data(chest);
        if (d == null) {
            return ItemStack.EMPTY;
        }
        chest.remove(ModDataComponents.BACKPACK.get());
        ItemStack out = new ItemStack(BackpackItems.BACKPACK.get());
        out.set(ModDataComponents.BACKPACK.get(), d);
        return out;
    }

    /** Abre a mochila montada. Verdadeiro se abriu. */
    public static boolean open(ServerPlayer player) {
        ItemStack holder = worn(player);
        if (holder.isEmpty()) {
            return false;
        }
        BackpackInventory inv = new BackpackInventory(player, holder);
        player.openMenu(new SimpleMenuProvider((id, pinv, p) -> new BackpackMenu(id, pinv, inv),
                Component.translatable("backpack.mechanica.title", inv.data().gen().label())));
        return true;
    }

    /** Peso da mochila montada neste peitoral (kg); zero sem mochila. */
    public static double massKg(ItemStack chest) {
        BackpackData d = chest.isEmpty() ? null : data(chest);
        return d == null ? 0.0 : d.massKg();
    }
}
