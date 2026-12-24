package com.mechanica.world.delivery;

import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.world.effect.Effects;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Aceitar, encaixotar e entregar. So no servidor. */
public final class Deliveries {
    private static final String KEY = "delivery.mechanica.";

    private Deliveries() {}

    public static Ledger ledger(ServerPlayer player) {
        return DeliveryData.get(player.server).of(player.getUUID());
    }

    /** Nivel de entregas: quanto maior, maiores os pedidos. */
    public static int level(ServerPlayer player) {
        return ledger(player).level();
    }

    private static String dimension(ServerPlayer player) {
        return player.level().dimension().location().toString();
    }

    /** Aceita e entrega a guia; o texto diz o que aconteceu. */
    public static Component accept(ServerPlayer player, Contract contract) {
        Ledger ledger = ledger(player);
        if (ledger.knows(contract.id())) {
            return Component.translatable(KEY + "known");
        }
        if (!ledger.accept(contract)) {
            return Component.translatable(KEY + "too_many", Ledger.MAX_ACTIVE);
        }
        DeliveryData.get(player.server).setDirty();
        ItemStack paper = new ItemStack(ModItems.WAYBILL.get());
        paper.set(ModDataComponents.WAYBILL.get(), new Waybill(player.getUUID(), contract));
        player.getInventory().placeItemBackInInventory(paper);
        return Component.translatable(KEY + "accepted", ContractText.cargo(contract));
    }

    static Component abandon(ServerPlayer player, UUID id) {
        boolean gone = ledger(player).abandon(id);
        DeliveryData.get(player.server).setDirty();
        removePapers(player, id);
        return Component.translatable(KEY + (gone ? "abandoned" : "closed"));
    }

    private static void removePapers(ServerPlayer player, UUID id) {
        player.getInventory().clearOrCountMatchingItems(s -> s.has(ModDataComponents.WAYBILL.get()) && s.get(ModDataComponents.WAYBILL.get()).contract().id().equals(id), -1, player.inventoryMenu.getCraftSlots());
    }

    // ---------- encaixotar ----------

    /** Junta os itens da mochila num caixote pesado. */
    public static Component pack(ServerPlayer player, Waybill waybill) {
        Contract c = waybill.contract();
        Ledger.Entry entry = DeliveryData.get(player.server).of(waybill.owner()).find(c.id());
        if (entry == null) {
            return Component.translatable(KEY + "closed");
        }
        if (c.kind() == Contract.Kind.LODE) {
            return Component.translatable(KEY + "bring_lodes", entry.left(), ContractText.item(c).getDescription(), ContractText.where(c, player.getX(), player.getZ()));
        }
        if (!c.farEnough(dimension(player), player.getX(), player.getZ())) {
            return Component.translatable(KEY + "too_close", Contract.MIN_HAUL);
        }
        if (HeavyLoad.carries(player)) {
            return Component.translatable(KEY + "hands_full");
        }
        Item item = ContractText.item(c);
        Inventory bag = player.getInventory();
        if (bag.countItem(item) < c.perCrate()) {
            return Component.translatable(KEY + "missing", c.perCrate(), item.getDescription(), bag.countItem(item));
        }
        bag.clearOrCountMatchingItems(s -> s.is(item), c.perCrate(), player.inventoryMenu.getCraftSlots());
        ItemStack crate = new ItemStack(ModBlocks.FREIGHT_CRATE.get());
        crate.set(ModDataComponents.CRATE.get(), new PackedCrate(waybill));
        bag.placeItemBackInInventory(crate);
        Effects.play(player.level(), player.position(), ModSounds.HOLD, 0.7F, 0.9F);
        return Component.translatable(KEY + "packed", Math.round(c.size().massKg()));
    }

    /** Desfaz o caixote na mao; os itens voltam. */
    static void unpack(ServerPlayer player, ItemStack crate) {
        PackedCrate packed = crate.get(ModDataComponents.CRATE.get());
        crate.shrink(1);
        if (packed != null) {
            Contract c = packed.waybill().contract();
            player.getInventory().placeItemBackInInventory(new ItemStack(ContractText.item(c), c.perCrate()));
        }
        Effects.play(player.level(), player.position(), ModSounds.HALT, 0.5F, 1.4F);
    }

    // ---------- entregar ----------

    /** Entrega o caixote da mao a quem o recebe neste lugar. */
    public static Component handOver(ServerPlayer player, ItemStack crate) {
        PackedCrate packed = crate.get(ModDataComponents.CRATE.get());
        if (packed == null) {
            return Component.translatable(KEY + "empty_crate");
        }
        Contract c = packed.waybill().contract();
        if (!c.arrived(dimension(player), player.getX(), player.getZ())) {
            return Component.translatable(KEY + "wrong_place", ContractText.where(c, player.getX(), player.getZ()));
        }
        return finish(player, packed.waybill().owner(), c, crate);
    }

    /** Um bloco de jazida chegou ao quadro; nulo se nenhum pedido dele e deste jogador. */
    public static Component handLode(ServerPlayer player, ItemStack lode, int x, int z) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(lode.getItem()).toString();
        for (Ledger.Entry e : ledger(player).active()) {
            Contract c = e.contract();
            if (c.kind() == Contract.Kind.LODE && c.item().equals(id) && c.x() == x && c.z() == z && c.dimension().equals(dimension(player))) {
                return finish(player, player.getUUID(), c, lode);
            }
        }
        return null;
    }

    private static Component finish(ServerPlayer player, UUID owner, Contract c, ItemStack cargo) {
        Ledger ledger = DeliveryData.get(player.server).of(owner);
        Ledger.Result result = ledger.deliver(c.id());
        if (result == Ledger.Result.UNKNOWN) {
            return Component.translatable(KEY + "closed");
        }
        DeliveryData.get(player.server).setDirty();
        cargo.shrink(1);
        Effects.play(player.level(), player.position(), ModSounds.HALT, 0.6F, 1.1F);
        if (result == Ledger.Result.PARTIAL) {
            return Component.translatable(KEY + "partial", ledger.find(c.id()).left());
        }
        removePapers(player, c.id());
        boolean grew = result == Ledger.Result.LEVEL_UP;
        player.playNotifySound(grew ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.0F);
        Component text = grew ? Component.translatable(KEY + "level_up", ledger.level()) : Component.translatable(KEY + "done", ledger.toNextLevel());
        player.sendSystemMessage(text.copy().withStyle(ChatFormatting.GOLD));
        return text;
    }
}
