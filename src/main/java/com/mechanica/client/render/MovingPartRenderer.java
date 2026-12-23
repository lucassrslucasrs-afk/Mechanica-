package com.mechanica.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Desenha as pecas moveis de qualquer bloco da tabela {@link MovingParts}. */
public final class MovingPartRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    /** Alem disto (blocos) um eixo e uma linha: some sem ninguem notar. */
    private static final int VIEW_DISTANCE = 96;

    public MovingPartRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void render(T block, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        PartDrawer.draw(block.getBlockState(), block.getBlockPos(), partialTick, poses, buffers, light, overlay);
    }
}
