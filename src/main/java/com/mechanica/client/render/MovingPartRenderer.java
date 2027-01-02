package com.mechanica.client.render;

import com.mechanica.registry.ModBlocks;
import com.mechanica.industrial.minecraft.WaterWheelBlock;
import com.mechanica.structures.minecraft.PropellerBlock;
import com.mechanica.structures.minecraft.RotorHubBlock;
import com.mechanica.structures.minecraft.VehiclePartBlockEntity;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.vehicle.Wheel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Desenha as pecas moveis de qualquer bloco da tabela {@link MovingParts}. */
public final class MovingPartRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    /** Alem disto (blocos) um eixo e uma linha: some sem ninguem notar. */
    private static final int VIEW_DISTANCE = 96;

    public MovingPartRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    /** As pas passam muito do bloco: sem isto sumiriam com ele fora da tela. */
    @Override
    public AABB getRenderBoundingBox(T block) {
        AABB cube = new AABB(block.getBlockPos());
        BlockState state = block.getBlockState();
        return state.is(ModBlocks.TURBOFAN_ENGINE_BLOCK.get()) || state.is(ModBlocks.LARGE_PLASMA_THRUSTER.get()) ? cube.inflate(1.0) : state.getBlock() instanceof PropellerBlock ? cube.inflate(0.5 * PropellerBlock.size(state).diameter())
                : state.getBlock() instanceof RotorHubBlock ? cube.inflate(0.5 + RotorHubBlock.blade(state).length())
                : state.getBlock() instanceof WheelBlock ? cube.inflate(WheelBlock.spec(state).tire().radius() + (WheelBlock.folds(state) ? Wheel.LEG : 0.0)) :
                state.getBlock() instanceof WaterWheelBlock wheel ? cube.inflate(wheel.size().radius())
                : state.getBlock() instanceof com.mechanica.industrial.minecraft.WindmillBlock ? cube.inflate(4.0) : cube;
    }

    @Override
    public void render(T block, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        PartDrawer.draw(block.getBlockState(), block instanceof VehiclePartBlockEntity part ? part.brakes() : 0, block.getBlockPos(), partialTick, poses, buffers, light, overlay);
    }
}
