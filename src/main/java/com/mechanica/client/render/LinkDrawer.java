package com.mechanica.client.render;

import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.DriveJointBlock;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.mechanical.grid.DriveBar;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Desenha o que liga dois blocos distantes, no mundo, num veiculo ou no manual: correia, corrente ou barra de carda. */
public final class LinkDrawer {
    static final String YOKE = "bar_yoke";
    static final String TUBE = "bar_tube";
    private static final float HALF = 0.5F;
    /** Onde o tubo comeca, a partir de cada carda (blocos). */
    private static final double TUBE_START = 4.5 / 16.0;

    private LinkDrawer() {}

    /**
     * @param poses no canto do primeiro bloco
     * @param to do primeiro ate o segundo
     * @param angle giro do primeiro, pelo lado positivo do eixo dele (rad)
     */
    public static void draw(BeltKind kind, BlockState first, BlockState second, Vec3i to, double angle, PoseStack poses, MultiBufferSource buffers, int light, int farLight, int overlay) {
        if (!kind.bar()) {
            BeltDrawer.draw(kind, first.getValue(AxisPartBlock.AXIS), to, angle, poses, buffers, light, farLight, overlay);
            return;
        }
        Direction out = first.getValue(DriveJointBlock.FACING);
        Vector3f line = new Vector3f(to.getX(), to.getY(), to.getZ());
        double length = line.length();
        float turn = (float) (angle * DriveBar.sign(LevelStructureView.toFace(out)));
        float thick = switch (kind) {
            case REINFORCED_BAR -> 1.3F;
            case HEAVY_BAR -> 1.65F;
            default -> 1.0F;
        };
        poses.pushPose();
        poses.translate(HALF, HALF, HALF);
        // o giro passa inteiro pela dobra; depois disto, o norte do modelo aponta para o outro carda
        poses.mulPose(new Quaternionf().rotationTo(new Vector3f(out.getStepX(), out.getStepY(), out.getStepZ()), line.normalize()));
        poses.mulPose(PartDrawer.towards(out));
        poses.mulPose(new Quaternionf().rotationZ(-turn));
        piece(YOKE, poses, buffers, light, overlay);
        double end = length - TUBE_START;
        for (double at = TUBE_START; at < end; at++) { // pedacos de um bloco; o ultimo e o que falta
            double part = Math.min(1.0, end - at);
            poses.pushPose();
            poses.translate(0.0, 0.0, -at);
            poses.scale(thick, thick, (float) part);
            piece(TUBE, poses, buffers, at < 0.5 * length ? light : farLight, overlay);
            poses.popPose();
        }
        poses.translate(0.0, 0.0, -length);
        poses.mulPose(new Quaternionf().rotationY((float) Math.PI));
        piece(YOKE, poses, buffers, farLight, overlay);
        poses.popPose();
    }

    private static void piece(String model, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        poses.pushPose();
        poses.translate(-HALF, -HALF, -HALF);
        PartDrawer.model(model, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        poses.popPose();
    }
}
