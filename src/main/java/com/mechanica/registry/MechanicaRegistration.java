package com.mechanica.registry;

import net.neoforged.bus.api.IEventBus;

/**
 * Ponto unico que liga TODOS os registries ao barramento do mod. Deve ser chamado uma vez, no
 * construtor de {@link com.mechanica.Mechanica}.
 *
 * <p>Para adicionar um novo DeferredRegister: crie-o numa classe Mod* e inclua UMA linha aqui.
 */
public final class MechanicaRegistration {
    private MechanicaRegistration() {}

    public static void register(IEventBus modEventBus) {
        // Registries proprios devem ser anunciados antes do conteudo que os usa.
        modEventBus.addListener(MechanicaRegistries::onNewRegistry);
        modEventBus.addListener(MechanicaRegistries::onNewDataPackRegistry);

        // Conteudo vanilla-registry
        ModDataComponents.REGISTER.register(modEventBus);
        ModBlocks.REGISTER.register(modEventBus);
        com.mechanica.exoarmor.equipment.ExoArmorMaterials.REGISTER.register(modEventBus);
        ModItems.REGISTER.register(modEventBus);
        ModBlockEntities.REGISTER.register(modEventBus);
        ModEntities.REGISTER.register(modEventBus);
        ModSounds.REGISTER.register(modEventBus);
        ModParticles.REGISTER.register(modEventBus);
        ModMenus.REGISTER.register(modEventBus);
        ModRecipeTypes.REGISTER.register(modEventBus);
        ModRecipeSerializers.REGISTER.register(modEventBus);
        ModCreativeTabs.REGISTER.register(modEventBus);

        // Conteudo dos registries proprios
        ModEnergyTypes.REGISTER.register(modEventBus);
        ModMachineCategories.REGISTER.register(modEventBus);
        ModComponentTypes.REGISTER.register(modEventBus);
        ModInstruments.REGISTER.register(modEventBus);
    }
}
