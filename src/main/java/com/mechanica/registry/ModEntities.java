package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.structures.entity.StructureEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de entidades. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModEntities {
    private ModEntities() {}

    public static final DeferredRegister<EntityType<?>> REGISTER =
            DeferredRegister.create(Registries.ENTITY_TYPE, MechanicaConstants.MOD_ID);

    /** Imagem de uma estrutura montada; nunca e salva no chunk (ver {@code StructureManager}). */
    public static final DeferredHolder<EntityType<?>, EntityType<StructureEntity>> STRUCTURE = REGISTER.register("structure",
            () -> EntityType.Builder.<StructureEntity>of(StructureEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build(MechanicaConstants.MOD_ID + ":structure"));
}
