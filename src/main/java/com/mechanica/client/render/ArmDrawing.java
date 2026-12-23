package com.mechanica.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Quaternionf;

/** Pecas dos bracos grandes, desenhadas uma a uma ao longo do braco. Os modelos apontam para +Z e giram em volta do centro do bloco. */
record ArmDrawing(PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
    /** Origem no centro da base do bloco. A luz e a de cima: dentro do bloco e escuro. */
    static ArmDrawing start(BlockEntity block, PoseStack poses, MultiBufferSource buffers, int overlay) {
        poses.pushPose();
        poses.translate(0.5F, 0.0F, 0.5F);
        return new ArmDrawing(poses, buffers, LevelRenderer.getLightColor(block.getLevel(), block.getBlockPos().above()), overlay);
    }

    void end() {
        poses.popPose();
    }

    void move(double x, double y, double z) {
        poses.translate(x, y, z);
    }

    /** Em volta de "cima": 0 aponta para +Z, crescendo para +X. */
    void turn(double radians) {
        poses.mulPose(new Quaternionf().rotationY((float) radians));
    }

    /** Levanta (positivo) o que aponta para +Z. */
    void raise(double radians) {
        poses.mulPose(new Quaternionf().rotationX((float) -radians));
    }

    /** O centro do modelo (8, 8 pixels) na origem, comecando em z = 0 mais o deslocamento. */
    void beam(String model, int from, int to) {
        for (int i = from; i < to; i++) {
            part(model, -0.5, -0.5, i);
        }
    }

    void part(String model, double x, double y, double z) {
        poses.pushPose();
        poses.translate(x, y, z);
        PartDrawer.model(model, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        poses.popPose();
    }

    /** Modelo de um bloco de altura esticado para baixo a partir da origem. */
    void hanging(String model, double length) {
        poses.pushPose();
        poses.translate(-0.5F, (float) -length, -0.5F);
        poses.scale(1.0F, (float) length, 1.0F);
        PartDrawer.model(model, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        poses.popPose();
    }
}
