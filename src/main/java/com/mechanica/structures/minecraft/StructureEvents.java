package com.mechanica.structures.minecraft;

import com.mechanica.structures.entity.CarriedEntities;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.entity.StructureTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Liga as estruturas aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class StructureEvents {
    private StructureEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(StructureNetwork::register);
        modEventBus.addListener(GlueNetwork::register);
        modEventBus.addListener(TetherNetwork::register);
        modEventBus.addListener(WorkshopNetwork::register);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new ChassisLibrary()));
        modEventBus.addListener(RiderNetwork::register);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onCommands);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onLevelTick);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onLevelSave);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onStartTracking);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onEntityTick);
        NeoForge.EVENT_BUS.addListener(StructureEvents::onPlayerTick);
    }

    private static void onCommands(RegisterCommandsEvent event) {
        StructureCommands.register(event.getDispatcher());
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            StructureManager.get(level).tick();
        }
    }

    private static void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel level) {
            StructureManager.existing(level).ifPresent(StructureManager::onLevelSaved);
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            StructureManager.forget(level);
        }
    }

    private static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            StructureManager.existing(level).ifPresent(m -> m.onBlockChanged(event.getPos()));
        }
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof StructureEntity entity && event.getEntity() instanceof ServerPlayer player
                && player.level() instanceof ServerLevel level) {
            StructureManager.get(level).record(entity.structureId()).ifPresent(r -> StructureNetwork.sendAll(player, entity, r));
        }
    }

    /** Criaturas e itens: o servidor manda no movimento. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide) {
            CarriedEntities.hold(event.getEntity());
        } else if (!(event.getEntity() instanceof Player)) {
            StructureTracker.collide(event.getEntity());
            RiderNetwork.tellClients(event.getEntity());
        }
    }

    /** O proprio jogador: o cliente dele manda no movimento. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().isClientSide && event.getEntity().isLocalPlayer()) {
            StructureTracker.collide(event.getEntity());
            RiderNetwork.tellServer(event.getEntity());
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            GlueNetwork.update(player);
        }
    }
}
