package com.mechanica.storage.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModBlocks;
import net.minecraft.core.dispenser.ShulkerBoxDispenseBehavior;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Liga a logistica aos eventos do jogo. Chamado uma vez, no construtor do mod. */
public final class StorageEvents {
    private StorageEvents() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(StorageEvents::onCapabilities);
        modEventBus.addListener(StorageEvents::onSetup);
        modEventBus.addListener(ProductionNetwork::register);
    }

    /** Um dispenser coloca contêineres, caixas e reservatorios com o conteudo, como faz com a caixa de shulker. */
    private static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> ModBlocks.STORAGES.values()
                .forEach(block -> DispenserBlock.registerBehavior(block, new ShulkerBoxDispenseBehavior())));
    }

    private static void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.TRANSPORT.get(),
                (belt, side) -> side == null ? null : new BeltInput(belt, ItemHandoff.side(belt.facing(), side)));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CONTAINER.get(), (container, side) -> container.items());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STORAGE_BIN.get(), (bin, side) -> bin.automation());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.WAREHOUSE.get(), (warehouse, side) -> warehouse.automation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.STORAGE_TANK.get(), (tank, side) -> tank.automation());
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.STORAGE_TANK.get(), (tank, side) -> tank);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.TRANSPORT.get(), (belt, side) -> belt);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.LOADER.get(), (loader, side) -> loader);
        event.registerBlockEntity(MechanicaCapabilities.MEASURABLE, ModBlockEntities.DISPATCHER.get(), (dispatcher, side) -> dispatcher);
    }
}
