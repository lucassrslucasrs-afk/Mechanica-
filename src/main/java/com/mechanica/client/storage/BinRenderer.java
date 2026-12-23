package com.mechanica.client.storage;

import com.mechanica.storage.minecraft.BinBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;

/** Mostra na frente da caixa a granel o item guardado nela. */
public final class BinRenderer implements BlockEntityRenderer<BinBlockEntity> {
    private static final double FROM_CENTER = 0.51;
    private static final float ITEM_SCALE = 0.5F;

    private final ItemRenderer items;

    public BinRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(BinBlockEntity bin, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (bin.sample().isEmpty()) {
            return;
        }
        Direction facing = bin.facing();
        int front = LevelRenderer.getLightColor(bin.getLevel(), bin.getBlockPos().relative(facing)); // dentro do bloco e escuro
        poses.pushPose();
        poses.translate(0.5 + FROM_CENTER * facing.getStepX(), 0.56, 0.5 + FROM_CENTER * facing.getStepZ());
        poses.mulPose(new Quaternionf().rotationY((float) Math.toRadians(180.0F - facing.toYRot())));
        poses.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
        items.renderStatic(bin.sample(), ItemDisplayContext.FIXED, front, overlay, poses, buffers, bin.getLevel(), 0);
        poses.popPose();
    }
}
