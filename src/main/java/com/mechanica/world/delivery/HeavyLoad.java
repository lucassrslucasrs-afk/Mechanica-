package com.mechanica.world.delivery;

import com.mechanica.registry.Ids;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Carga que uma pessoa mal consegue carregar: da para ir da pilha ate o veiculo, e nao ate a vila. Quem a leva anda devagar, nao voa com
 * elitro e nao monta em nada, nem num veiculo do mod: la ela vai como bloco, com o peso dela.
 */
public final class HeavyLoad {
    /** Item pesado. */
    public static class HeavyItem extends BlockItem {
        public HeavyItem(Block block, Item.Properties properties) {
            super(block, properties.stacksTo(1));
        }

        @Override
        public boolean canFitInsideContainerItems() {
            return false;
        }
    }

    private static final int INTERVAL = 5;
    private static final double SLOWNESS = -0.65;
    private static final double LOW_JUMP = -0.25;
    private static final AttributeModifier SLOW = new AttributeModifier(Ids.id("heavy_load_speed"), SLOWNESS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final AttributeModifier HEAVY = new AttributeModifier(Ids.id("heavy_load_jump"), LOW_JUMP, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private HeavyLoad() {}

    static boolean isHeavy(ItemStack stack) {
        return stack.getItem() instanceof HeavyItem;
    }

    public static boolean carries(Player player) {
        return player.getInventory().contains(HeavyLoad::isHeavy) || isHeavy(player.containerMenu.getCarried());
    }

    /** No modo criativo nada pesa. */
    public static void tick(ServerPlayer player) {
        if (player.tickCount % INTERVAL != 0) {
            return;
        }
        boolean loaded = !player.isCreative() && !player.isSpectator() && carries(player);
        boolean before = player.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(SLOW.id());
        set(player, Attributes.MOVEMENT_SPEED, SLOW, loaded);
        set(player, Attributes.JUMP_STRENGTH, HEAVY, loaded);
        if (!loaded) {
            return;
        }
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.isPassenger()) {
            player.stopRiding();
            player.displayClientMessage(Component.translatable("delivery.mechanica.no_riding"), true);
        } else if (!before) {
            player.displayClientMessage(Component.translatable("delivery.mechanica.heavy"), true);
        }
    }

    private static void set(Player player, Holder<Attribute> attribute, AttributeModifier modifier, boolean on) {
        AttributeInstance value = player.getAttribute(attribute);
        if (value != null && on != value.hasModifier(modifier.id())) {
            if (on) {
                value.addTransientModifier(modifier);
            } else {
                value.removeModifier(modifier.id());
            }
        }
    }
}
