package com.mechanica.client;

import com.mechanica.Mechanica;
import com.mechanica.client.structure.StructureEntityRenderer;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Ponto de entrada EXCLUSIVO do cliente (nao e carregado em servidores dedicados). */
@Mod(value = MechanicaConstants.MOD_ID, dist = Dist.CLIENT)
public final class MechanicaClient {
    public MechanicaClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        // Tela de configuracao automatica em Mods > Mechanica > Config (padrao do MDK oficial).
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::registerRenderers);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.STRUCTURE.get(), StructureEntityRenderer::new);
    }

    private void clientSetup(FMLClientSetupEvent event) {
        Mechanica.LOGGER.info("[{}] Client setup", MechanicaConstants.MOD_ID);
    }
}
