package com.mechanica.exoarmor.equipment;

import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.exoarmor.energy.ExoElectrics;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Bateria do mod no peitoral: com o peitoral vestido, clicar no ar com uma bateria na mao a encaixa nas costas; agachado com o
 * peitoral na mao, ela sai com a carga que tem. Clicar num bloco continua colocando a bateria no chao, como sempre.
 */
public final class ExoBatteries {
    private ExoBatteries() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ExoBatteries::onUse);
    }

    /** Tipo da bateria que o item e, ou nulo. */
    public static BatteryTier tier(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem block) {
            for (Map.Entry<BatteryTier, ?> e : ModBlocks.BATTERIES.entrySet()) {
                if (((net.neoforged.neoforge.registries.DeferredBlock<?>) e.getValue()).get() == block.getBlock()) {
                    return e.getKey();
                }
            }
        }
        return null;
    }

    private static PackedBattery packed(ItemStack battery) {
        PackedBattery charge = battery.get(ModDataComponents.BATTERY.get());
        return charge == null ? new PackedBattery(0.0, 1.0, 0.0) : charge;
    }

    public static ExoCell pack(ItemStack battery, BatteryTier tier) {
        PackedBattery charge = battery.get(ModDataComponents.BATTERY.get());
        return new ExoCell(tier, charge == null ? new PackedBattery(0.0, 1.0, 0.0) : charge);
    }

    public static ItemStack unpack(ExoCell cell) {
        ItemStack out = cell.quantum() ? new ItemStack(ExoItems.QUANTUM_CELL.get()) : new ItemStack(ModBlocks.BATTERIES.get(cell.tier()).get());
        PackedBattery c = cell.charge();
        if (c.joules() > 0.0 || c.health() < 1.0) {
            out.set(ModDataComponents.BATTERY.get(), c);
        }
        return out;
    }

    /** O que aconteceu ao tentar montar; nulo se o item nao e bateria. */
    public static Component mount(Player player, ItemStack battery) {
        boolean quantum = battery.is(ExoItems.QUANTUM_CELL.get());
        BatteryTier tier = quantum ? BatteryTier.INDUSTRIAL : tier(battery);
        if (tier == null) {
            return null;
        }
        ItemStack chest = ExoStacks.wornChest(player);
        if (chest.isEmpty()) {
            return Component.translatable("exoarmor.mechanica.need_chest_battery");
        }
        if (!quantum && !ExoElectrics.fits(tier)) {
            return Component.translatable("exoarmor.mechanica.battery_heavy");
        }
        // a avancada pede a estrutura e os cabos da MK-II; a quantica, o involucro de zenithium da MK-IV
        int needs = quantum ? 4 : tier == BatteryTier.ADVANCED ? 2 : 1;
        if (ExoStacks.gen(chest).level() < needs) {
            return Component.translatable("exoarmor.mechanica.battery_gen", com.mechanica.exoarmor.core.ExoGeneration.of(needs).label());
        }
        if (ExoStacks.cell(chest) != null) {
            return Component.translatable("exoarmor.mechanica.has_battery");
        }
        ExoStacks.setCell(chest, quantum ? ExoCell.quantum(packed(battery)) : pack(battery, tier));
        battery.shrink(1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
        return Component.translatable("exoarmor.mechanica.battery_in");
    }

    private static void onUse(PlayerInteractEvent.RightClickItem event) {
        if ((tier(event.getItemStack()) == null && !event.getItemStack().is(ExoItems.QUANTUM_CELL.get())) || ExoStacks.wornChest(event.getEntity()).isEmpty()) {
            return;
        }
        if (!event.getLevel().isClientSide) {
            Component message = mount(event.getEntity(), event.getItemStack());
            if (message != null) {
                event.getEntity().displayClientMessage(message, true);
            }
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }
}
