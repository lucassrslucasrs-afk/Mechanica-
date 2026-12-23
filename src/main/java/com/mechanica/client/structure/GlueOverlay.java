package com.mechanica.client.structure;

import com.mechanica.registry.ModItems;
import com.mechanica.structures.minecraft.GlueNetwork;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.StrongGlueItem;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridBox;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Com a cola na mao: contorna as juntas coladas e a caixa que esta sendo marcada. */
public final class GlueOverlay {
    /** Um fio para fora do bloco, para nao se misturar com ele. */
    private static final double GAP = 0.01;

    private GlueOverlay() {}

    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.player == null || !mc.player.isHolding(ModItems.STRONG_GLUE.get())) {
            return;
        }
        PoseStack poses = event.getPoseStack();
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        poses.pushPose();
        poses.translate(-eye.x, -eye.y, -eye.z);
        for (Bond b : GlueNetwork.shown().bonds()) {
            LevelRenderer.renderLineBox(poses, lines, seam(b), 0.55F, 0.95F, 0.35F, 0.9F);
        }
        GlueNetwork.shown().corner().ifPresent(corner -> {
            BlockPos end = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : corner;
            GridBox box = GridBox.between(LevelStructureView.toGridPos(corner), LevelStructureView.toGridPos(end));
            boolean fits = box.extent() <= StrongGlueItem.MAX_BOX;
            LevelRenderer.renderLineBox(poses, lines, AABB.encapsulatingFullBlocks(corner, end).inflate(2.0 * GAP), 1.0F, fits ? 0.85F : 0.2F, 0.2F, 1.0F);
        });
        poses.popPose();
        buffers.endBatch(RenderType.lines());
    }

    /** A face entre os dois blocos. */
    private static AABB seam(Bond b) {
        double x = b.pos().x();
        double y = b.pos().y();
        double z = b.pos().z();
        return (switch (b.face()) { // a cola guarda sempre um destes tres lados
            case EAST -> new AABB(x + 1.0, y, z, x + 1.0, y + 1.0, z + 1.0);
            case SOUTH -> new AABB(x, y, z + 1.0, x + 1.0, y + 1.0, z + 1.0);
            default -> new AABB(x, y + 1.0, z, x + 1.0, y + 1.0, z + 1.0);
        }).inflate(GAP);
    }
}
