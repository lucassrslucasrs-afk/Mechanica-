package com.mechanica.client.storage;

import com.mechanica.client.ClientConfig;
import com.mechanica.client.render.MovingPartRenderer;
import com.mechanica.storage.minecraft.Cargo;
import com.mechanica.storage.minecraft.TransportBlockEntity;
import com.mechanica.storage.transport.Belt;
import com.mechanica.storage.transport.TransportKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;

/** Desenha a esteira andando e os itens em cima dela. */
public final class TransportRenderer implements BlockEntityRenderer<TransportBlockEntity> {
    private static final double BELT_HEIGHT = 0.44;
    private static final float ITEM_SCALE = 0.5F;

    private final ItemRenderer items;
    private final MovingPartRenderer<TransportBlockEntity> parts;

    public TransportRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
        this.parts = new MovingPartRenderer<>(context);
    }

    /** De mais longe um item de meio bloco quase nao se ve, e uma fabrica tem milhares. */
    @Override
    public int getViewDistance() {
        return ClientConfig.ANIMATION_DISTANCE.getAsInt();
    }

    @Override
    public void render(TransportBlockEntity belt, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        parts.render(belt, partialTick, poses, buffers, light, overlay);
        TransportKind kind = belt.kind();
        Direction facing = belt.facing();
        for (Belt.Parcel<Cargo> parcel : belt.parcels()) {
            double along = parcel.position(partialTick);
            poses.pushPose();
            if (kind.vertical()) {
                poses.translate(0.5, kind == TransportKind.CHUTE ? 1.0 - along : along, 0.5);
            } else {
                poses.translate(0.5 + facing.getStepX() * (along - 0.5), BELT_HEIGHT, 0.5 + facing.getStepZ() * (along - 0.5));
            }
            poses.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            items.renderStatic(parcel.item().stack(), ItemDisplayContext.FIXED, light, overlay, poses, buffers, belt.getLevel(), 0);
            poses.popPose();
        }
    }
}
