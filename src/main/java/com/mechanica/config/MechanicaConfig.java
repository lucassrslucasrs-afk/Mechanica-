package com.mechanica.config;

import com.mechanica.Mechanica;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;

/**
 * Registro e acesso as configuracoes comum e de servidor. A config de CLIENTE e registrada por
 * {@link com.mechanica.client.MechanicaClient} (nao deve ser carregada em servidores dedicados).
 */
public final class MechanicaConfig {
    private static volatile ServerSettings serverSettings = ServerSettings.defaults();

    private MechanicaConfig() {}

    public static void register(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modEventBus.addListener(MechanicaConfig::onConfigEvent);
    }

    /** Configuracoes de servidor validadas. Antes do carregamento (ou apos descarregar) retorna os padroes. */
    public static ServerSettings serverSettings() {
        return serverSettings;
    }

    private static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() != ServerConfig.SPEC) {
            return;
        }
        try {
            serverSettings = ServerConfig.snapshot();
            if (CommonConfig.SPEC.isLoaded() && CommonConfig.DEBUG_LOGGING.getAsBoolean()) {
                Mechanica.LOGGER.info("[mechanica] Config de servidor aplicada: {}", serverSettings);
            }
        } catch (IllegalStateException e) {
            // Config descarregada/nao disponivel: volta aos padroes seguros.
            serverSettings = ServerSettings.defaults();
        }
    }
}
