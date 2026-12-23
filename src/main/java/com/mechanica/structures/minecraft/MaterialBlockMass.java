package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.materials.MaterialDefinition;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.materials.SourceRef;
import com.mechanica.registry.MechanicaRegistries;
import com.mechanica.structures.body.BlockMass;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Massa dos blocos pela densidade dos materiais do Modulo 07; sem material, estimada pela dureza. Recriar quando os
 * datapacks forem recarregados. Usar so na thread do servidor.
 */
public final class MaterialBlockMass implements ToDoubleFunction<BlockState> {
    private final Map<Block, Double> byBlock = new HashMap<>();
    private final Map<TagKey<Block>, Double> byTag = new LinkedHashMap<>();
    private final Map<BlockState, Double> cache = new HashMap<>();

    public MaterialBlockMass(RegistryAccess access) {
        for (MaterialDefinition material : MechanicaRegistries.materials(access)) {
            material.physical().map(PhysicalProperties::density).ifPresent(density -> {
                for (String source : material.sources()) {
                    SourceRef.parse(source).ifPresent(ref -> addSource(ref, density));
                }
            });
        }
    }

    /**
     * Massa de um bloco que anda, com a reducao da configuracao. As pecas de veiculo ja tem a massa certa: a reducao e so para
     * blocos macicos.
     */
    public static ToDoubleFunction<BlockState> ofStructures(RegistryAccess access) {
        MaterialBlockMass solid = new MaterialBlockMass(access);
        return state -> state.getBlock() instanceof FixedMass part ? part.massKg(state)
                : solid.applyAsDouble(state) * MechanicaConfig.serverSettings().structureWeightPercent() / 100.0;
    }

    /** As fontes sao itens; vale quando existe um bloco ou tag de bloco de mesmo nome. */
    private void addSource(SourceRef ref, double density) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ref.namespace(), ref.path());
        if (ref.tag()) {
            byTag.put(TagKey.create(Registries.BLOCK, id), density);
        } else {
            BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> byBlock.put(block, density));
        }
    }

    @Override
    public double applyAsDouble(BlockState state) {
        return cache.computeIfAbsent(state, s -> BlockMass.of(density(s), volume(s)));
    }

    private double density(BlockState state) {
        Double exact = byBlock.get(state.getBlock());
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<TagKey<Block>, Double> e : byTag.entrySet()) {
            if (state.is(e.getKey())) {
                return e.getValue();
            }
        }
        return BlockMass.estimatedDensity(state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    private static double volume(BlockState state) {
        double sum = 0.0;
        for (AABB box : state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
            sum += box.getXsize() * box.getYsize() * box.getZsize();
        }
        return sum;
    }
}
