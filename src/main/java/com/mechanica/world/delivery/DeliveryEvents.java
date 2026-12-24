package com.mechanica.world.delivery;

import com.mechanica.registry.ModBlocks;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BellBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Aldeoes que pedem e recebem carga, o sino da vila e o peso nas costas. */
public final class DeliveryEvents {
    private static final String KEY = "delivery.mechanica.";
    private static final long TICKS_PER_DAY = 24_000L;
    /** Tempo para confirmar um pedido com o segundo clique (ticks). */
    private static final int CONFIRM = 200;

    private record Asked(UUID villager, long until) {}

    private static final Map<Player, Asked> ASKED = new WeakHashMap<>();

    private DeliveryEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(DeliveryNetwork::register);
        NeoForge.EVENT_BUS.addListener(DeliveryEvents::onVillager);
        NeoForge.EVENT_BUS.addListener(DeliveryEvents::onBell);
        NeoForge.EVENT_BUS.addListener(DeliveryEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> BoardCommand.register(event.getDispatcher()));
    }

    private static boolean isCrate(ItemStack stack) {
        return stack.is(ModBlocks.FREIGHT_CRATE.get().asItem());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeavyLoad.tick(player);
        }
    }

    /** Com um caixote na mao, entrega; agachado e de mao vazia, pergunta o que ele precisa. */
    private static void onVillager(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof Villager villager) || villager.isBaby()) {
            return;
        }
        Player player = event.getEntity();
        boolean delivering = isCrate(event.getItemStack());
        if (!delivering && !(player.isShiftKeyDown() && event.getItemStack().isEmpty())) {
            return;
        }
        if (player instanceof ServerPlayer server) {
            player.displayClientMessage(delivering ? Deliveries.handOver(server, event.getItemStack()) : ask(server, villager), true);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        event.setCanceled(true);
    }

    /** Numa vila sem ninguem, o sino serve. */
    private static void onBell(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !isCrate(event.getItemStack()) || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BellBlock)) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            player.displayClientMessage(Deliveries.handOver(player, event.getItemStack()), true);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    /** O primeiro clique mostra o pedido, o segundo aceita. */
    static Component ask(ServerPlayer player, Villager villager) {
        VillagerProfession profession = villager.getVillagerData().getProfession();
        if (profession == VillagerProfession.NONE || profession == VillagerProfession.NITWIT) {
            return Component.translatable(KEY + "villager.nothing");
        }
        long now = villager.level().getGameTime();
        Contract c = ContractMaker.village("aldeao:" + villager.getUUID(), now / TICKS_PER_DAY, Deliveries.level(player),
                BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession).getPath(), villager.level().dimension().location().toString(), villager.blockPosition().getX(), villager.blockPosition().getZ());
        // um pedido aceito muda de lugar se o aldeao andar, mas nao de identidade
        if (Deliveries.ledger(player).knows(c.id())) {
            return Component.translatable(KEY + "villager.tomorrow");
        }
        Asked asked = ASKED.remove(player);
        if (asked != null && asked.villager().equals(villager.getUUID()) && now <= asked.until()) {
            return Deliveries.accept(player, c);
        }
        ASKED.put(player, new Asked(villager.getUUID(), now + CONFIRM));
        return Component.translatable(KEY + "villager.asks", ContractText.cargo(c));
    }
}
