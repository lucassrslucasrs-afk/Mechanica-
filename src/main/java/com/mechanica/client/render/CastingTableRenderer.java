package com.mechanica.client.render;

import com.mechanica.industrial.minecraft.CastingTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/** Mostra o molde, o metal subindo e esfriando, e a peca pronta. */
public final class CastingTableRenderer implements BlockEntityRenderer<CastingTableBlockEntity> {
    /** Alturas, em blocos: o fundo da bacia e o metal com o molde cheio. */
    private static final float FLOOR = 10.2F / 16.0F;
    private static final float DEPTH = 1.9F / 16.0F;
    private static final float ITEM_HEIGHT = 10.5F / 16.0F;
    private static final float ITEM_SCALE = 0.6F;

    private final ItemRenderer items;

    public CastingTableRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(CastingTableBlockEntity table, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        ItemStack shown = table.shownItem();
        if (!shown.isEmpty()) {
            poses.pushPose();
            poses.translate(0.5F, ITEM_HEIGHT, 0.5F);
            poses.mulPose(new Quaternionf().rotationX((float) (Math.PI / 2.0)));
            poses.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            items.renderStatic(shown, ItemDisplayContext.FIXED, light, overlay, poses, buffers, table.getLevel(), 0);
            poses.popPose();
        }
        double fill = table.shownFill();
        if (fill > 0.0) {
            HeatColor color = HeatColor.of(table.shownKelvin());
            poses.pushPose();
            poses.translate(0.0F, FLOOR + DEPTH * (float) fill, 0.0F);
            PartDrawer.model(PartDrawer.CAST_METAL, poses, buffers, color.red(), color.green(), color.blue(),
                    table.shownKelvin() > HeatColor.GLOW_KELVIN ? LightTexture.FULL_BRIGHT : light, overlay);
            poses.popPose();
        }
    }
}
