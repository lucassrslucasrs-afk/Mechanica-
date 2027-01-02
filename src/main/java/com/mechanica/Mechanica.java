package com.mechanica;

import com.mechanica.automation.minecraft.AutomationEvents;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.core.system.Environment;
import com.mechanica.core.system.InitReport;
import com.mechanica.core.system.SystemRegistry;
import com.mechanica.electrical.minecraft.ElectricEvents;
import com.mechanica.fluid.minecraft.FluidEvents;
import com.mechanica.industrial.minecraft.IndustrialEvents;
import com.mechanica.integration.IntegrationManager;
import com.mechanica.registry.MechanicaRegistration;
import com.mechanica.storage.minecraft.StorageEvents;
import com.mechanica.structures.minecraft.StructureEvents;
import com.mechanica.thermal.minecraft.HeatEvents;
import com.mechanica.world.access.AccessControl;
import com.mechanica.world.delivery.DeliveryEvents;
import com.mechanica.world.village.VillageEvents;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Ponto de entrada COMUM (cliente e servidor). Nao referencia classes exclusivas do cliente.
 * O ponto de entrada do cliente e {@link com.mechanica.client.MechanicaClient}.
 */
@Mod(MechanicaConstants.MOD_ID)
public final class Mechanica {
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final SystemRegistry SYSTEMS = new SystemRegistry();
    private static final IntegrationManager INTEGRATIONS = new IntegrationManager();

    public Mechanica(IEventBus modEventBus, ModContainer modContainer) {
        // Sistemas serao registrados aqui pelos modulos seguintes (um register(...) por sistema).
        // DeferredRegisters de conteudo (Modulo 02) tambem sao ligados ao modEventBus neste construtor.
        MechanicaConfig.register(modEventBus, modContainer);
        MechanicaRegistration.register(modEventBus);
        StructureEvents.register(modEventBus);
        IndustrialEvents.register(modEventBus);
        FluidEvents.register(modEventBus);
        ElectricEvents.register(modEventBus);
        HeatEvents.register(modEventBus);
        AutomationEvents.register(modEventBus);
        StorageEvents.register(modEventBus);
        VillageEvents.register();
        DeliveryEvents.register(modEventBus);
        AccessControl.register();
        com.mechanica.exoarmor.equipment.ExoEvents.register();
        com.mechanica.backpack.minecraft.BackpackPower.register();
        modEventBus.addListener(com.mechanica.exoarmor.equipment.ExoNetwork::register);
        modEventBus.addListener(com.mechanica.backpack.minecraft.BackpackNetwork::register);
        modEventBus.addListener(this::commonSetup);
        LOGGER.info("[{}] Construtor comum executado ({} sistema(s) registrado(s))",
                MechanicaConstants.MOD_ID, SYSTEMS.size());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Environment env = FMLEnvironment.dist.isClient() ? Environment.CLIENT : Environment.DEDICATED_SERVER;
            InitReport report = SYSTEMS.initialize(env);
            report.entries().forEach(e -> {
                if (e.status() == InitReport.Status.FAILED || e.status() == InitReport.Status.SKIPPED_DEPENDENCY_FAILED) {
                    LOGGER.error("[{}] Sistema {}: {} ({})", MechanicaConstants.MOD_ID, e.systemId(), e.status(), e.detail());
                } else {
                    LOGGER.info("[{}] Sistema {}: {}", MechanicaConstants.MOD_ID, e.systemId(), e.status());
                }
            });
            INTEGRATIONS.initializeAll(ModList.get()::isLoaded).forEach(r ->
                    LOGGER.info("[{}] Integracao {}: {} {}", MechanicaConstants.MOD_ID, r.modId(), r.status(), r.detail()));
            LOGGER.info("[{}] Inicializacao concluida em {}: {} sistema(s) ativo(s), falhas={}",
                    MechanicaConstants.MOD_ID, env, report.count(InitReport.Status.INITIALIZED), report.hasFailures());
        });
    }
}
