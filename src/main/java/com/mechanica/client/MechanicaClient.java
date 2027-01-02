package com.mechanica.client;

import com.mechanica.Mechanica;
import com.mechanica.automation.minecraft.MonitorNetwork;
import com.mechanica.client.automation.MonitorScreen;
import com.mechanica.client.automation.ProductionScreen;
import com.mechanica.client.delivery.ContractScreen;
import com.mechanica.client.manual.ManualAccess;
import com.mechanica.client.materials.MaterialTooltips;
import com.mechanica.client.particle.Particles;
import com.mechanica.client.particle.VehicleTrail;
import com.mechanica.client.render.CableRenderer;
import com.mechanica.client.render.CastingTableRenderer;
import com.mechanica.client.render.ClientMotion;
import com.mechanica.client.render.LinkedShaftRenderer;
import com.mechanica.client.render.MovingPartRenderer;
import com.mechanica.client.render.PartDrawer;
import com.mechanica.client.render.ScrewPistonRenderer;
import com.mechanica.client.render.StrokeSounds;
import com.mechanica.client.sound.Soundscape;
import com.mechanica.client.storage.BinRenderer;
import com.mechanica.client.storage.TransportRenderer;
import com.mechanica.client.structure.GlueOverlay;
import com.mechanica.client.structure.HandInput;
import com.mechanica.client.structure.Headlights;
import com.mechanica.client.structure.SeaView;
import com.mechanica.client.structure.StructureEntityRenderer;
import com.mechanica.client.structure.VehicleInput;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.electrical.minecraft.BatteryItem;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModEntities;
import com.mechanica.storage.minecraft.ProductionNetwork;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.client.structure.WorkshopScreen;
import com.mechanica.structures.minecraft.BodyPanelBlock;
import com.mechanica.structures.minecraft.TrimBlock;
import com.mechanica.structures.minecraft.WorkshopNetwork;
import net.neoforged.neoforge.registries.DeferredBlock;
import com.mechanica.world.delivery.DeliveryNetwork;
import java.util.List;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Ponto de entrada EXCLUSIVO do cliente (nao e carregado em servidores dedicados). */
@Mod(value = MechanicaConstants.MOD_ID, dist = Dist.CLIENT)
public final class MechanicaClient {
    public MechanicaClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        // Tela de configuracao automatica em Mods > Mechanica > Config (padrao do MDK oficial).
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(PartDrawer::registerModels);
        com.mechanica.client.exoarmor.ExoArmorClient.register(modEventBus);
        com.mechanica.client.backpack.BackpackThrustClient.register(modEventBus);
        com.mechanica.client.exoarmor.ExoHud.register(modEventBus);
        modEventBus.addListener(Particles::register);
        ClientMotion.register();
        StrokeSounds.register();
        Soundscape.register();
        VehicleTrail.register();
        Headlights.register();
        SeaView.register();
        modEventBus.addListener(MechanicaClient::blockColors);
        modEventBus.addListener(MechanicaClient::itemColors);
        VehicleInput.register(modEventBus);
        HandInput.register();
        ManualAccess.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(GlueOverlay::onRender);
        NeoForge.EVENT_BUS.addListener(com.mechanica.client.structure.TetherRenderer::onRender);
        NeoForge.EVENT_BUS.addListener(com.mechanica.client.render.RenewableDrawer::spans);
        NeoForge.EVENT_BUS.addListener(MaterialTooltips::onTooltip);
        MonitorNetwork.setScreen(MonitorScreen::receive);
        com.mechanica.industrial.minecraft.IndustrialPanelNetwork.setScreen(com.mechanica.client.industrial.IndustrialPanelScreen::receive);
        com.mechanica.electrical.minecraft.BatteryBankNetwork.setScreen(com.mechanica.client.electrical.BatteryBankScreen::receive);
        ProductionNetwork.setScreen(ProductionScreen::receive);
        DeliveryNetwork.setScreen(ContractScreen::receive);
        WorkshopNetwork.setScreen(WorkshopScreen::receive);
    }

    private static Block[] painted() {
        return new Block[] {ModBlocks.CAR_BODY.get(), ModBlocks.CAR_SLOPE.get(), ModBlocks.WINDSHIELD.get(), ModBlocks.BOAT_HULL.get(), ModBlocks.BOAT_BOW.get(), ModBlocks.HULL_WINDOW.get()};
    }

    private static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, index) -> index == 0 ? BodyPanelBlock.tint(state) : -1, painted());
        event.register((state, level, pos, index) -> index == 0 ? TrimBlock.tint(state) : -1, ModBlocks.TRIMS.values().stream().map(DeferredBlock::get).toArray(Block[]::new));
    }

    private static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, index) -> index == 0 ? BodyPanelBlock.tint(stack) : -1, painted());
        event.register((stack, index) -> index == 0 ? BodyPanelBlock.tint(stack) : -1, ModBlocks.TRIMS.values().stream().map(DeferredBlock::get).toArray(Block[]::new));
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.STRUCTURE.get(), StructureEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TRANSPORT.get(), TransportRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STORAGE_BIN.get(), BinRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CASTING_TABLE.get(), CastingTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SHAFT.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HAND_CRANK.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WATER_WHEEL.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WINDMILL.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WIND_TURBINE.get(), com.mechanica.client.render.RenewableDrawer.Turbine::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SOLAR_PANEL.get(), com.mechanica.client.render.RenewableDrawer.Tracker::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ANEMOMETER.get(), com.mechanica.client.render.RenewableDrawer.Cups::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TRANSMISSION.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PULLEY.get(), LinkedShaftRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DRIVE_JOINT.get(), LinkedShaftRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FUEL_ENGINE.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PROCESSING.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MACHINE_TOOL.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ENGINE_CORE.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.COMBUSTION_ENGINE.get(), com.mechanica.client.render.AssemblyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BUILT_MOTOR.get(), com.mechanica.client.render.AssemblyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BUILT_TURBINE.get(), com.mechanica.client.render.AssemblyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ENERGY_CORE.get(), com.mechanica.client.render.AssemblyRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PROCESSOR_CORE.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ROTOR.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STEAM_TURBINE.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FLUID_PUMP.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ELECTRIC_CABLE.get(), CableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GENERATOR.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ELECTRIC_MOTOR.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ASSEMBLED_MOTOR.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.VEHICLE_PART.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.VEHICLE_ENGINE.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ASSEMBLED_ENGINE.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.COCKPIT.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SWIVEL_BEARING.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SCREW_PISTON.get(), ScrewPistonRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CLUTCH.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPEED_CONTROLLER.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LOADER.get(), MovingPartRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DISPATCHER.get(), MovingPartRenderer::new);
    }

    private void clientSetup(FMLClientSetupEvent event) {
        Mechanica.LOGGER.info("[{}] Client setup", MechanicaConstants.MOD_ID);
        event.enqueueWork(() -> List.of(ModBlocks.MOTOR_HOUSING, ModBlocks.INDUSTRIAL_MOTOR_HOUSING).forEach(block -> ItemProperties.register(block.asItem(), ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "parts"),
                (stack, level, holder, seed) -> AssembledMotorBlock.look(stack))));
        event.enqueueWork(() -> List.of(ModBlocks.ENGINE_BLOCK, ModBlocks.V_ENGINE_BLOCK, ModBlocks.INDUSTRIAL_ENGINE_BLOCK, ModBlocks.JET_ENGINE_BLOCK, ModBlocks.TURBOFAN_ENGINE_BLOCK).forEach(block -> ItemProperties.register(block.asItem(), ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "parts"),
                (stack, level, holder, seed) -> AssembledEngineBlock.parts(stack))));
        event.enqueueWork(() -> ModBlocks.BATTERIES.values().forEach(battery -> ItemProperties.register(battery.asItem(),
                ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "charge"), (stack, level, holder, seed) -> BatteryItem.bars(stack))));
    }
}
