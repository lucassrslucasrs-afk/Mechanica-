package com.mechanica.client.render;

import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.PulleyBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Desenha a polia e, numa das duas pontas, a correia inteira. */
public final class PulleyRenderer implements BlockEntityRenderer<PulleyBlockEntity> {
    private final MovingPartRenderer<PulleyBlockEntity> parts;

    public PulleyRenderer(BlockEntityRendererProvider.Context context) {
        this.parts = new MovingPartRenderer<>(context);
    }

    @Override
    public int getViewDistance() {
        return parts.getViewDistance();
    }

    /** A correia pode estar a vista com a polia fora da tela. */
    @Override
    public boolean shouldRenderOffScreen(PulleyBlockEntity pulley) {
        return pulley.draws();
    }

    @Override
    public AABB getRenderBoundingBox(PulleyBlockEntity pulley) {
        PulleyBlockEntity other = pulley.draws() ? pulley.partner() : null;
        AABB own = new AABB(pulley.getBlockPos());
        return other == null ? own : own.minmax(new AABB(other.getBlockPos()));
    }

    @Override
    public void render(PulleyBlockEntity pulley, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        parts.render(pulley, partialTick, poses, buffers, light, overlay);
        PulleyBlockEntity other = pulley.draws() ? pulley.partner() : null;
        if (other == null) {
            return;
        }
        double angle = MovingParts.SLOW * ClientMotion.of(pulley.getBlockPos()).shaft().angleAt(ClientMotion.time(partialTick));
        BeltDrawer.draw(pulley.kind(), pulley.getBlockState().getValue(AxisPartBlock.AXIS), other.getBlockPos().subtract(pulley.getBlockPos()), angle, poses, buffers, light,
                LevelRenderer.getLightColor(pulley.getLevel(), other.getBlockPos()), overlay);
    }
}
