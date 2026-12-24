package com.mechanica.progression.manual;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Abre o manual na ultima pagina vista. */
public final class ManualItem extends Item {
    /** Preenchido pelo cliente: este item tambem existe em servidores, que nao tem telas. */
    private static Runnable opener = () -> { };

    public ManualItem(Item.Properties properties) {
        super(properties);
    }

    public static void setOpener(Runnable open) {
        opener = open;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            opener.run();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
