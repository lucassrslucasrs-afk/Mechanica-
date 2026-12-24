package com.mechanica.client.render;

import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.entity.StructureTracker;
import com.mechanica.structures.minecraft.MountBlock;
import com.mechanica.structures.minecraft.ScrewPistonBlock;
import com.mechanica.structures.minecraft.ScrewPistonBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/** Desenha a cabeca e a haste do pistao, que seguem a estrutura presa sem atraso. */
public final class ScrewPistonRenderer implements BlockEntityRenderer<ScrewPistonBlockEntity> {
    static final String HEAD = "screw_head";
    static final String ROD = "screw_rod";
    /** Onde a haste comeca com o pistao recolhido, atras da cabeca (blocos). */
    private static final float ROD_START = 3.0F / 16.0F;
    /** Giro da haste por bloco de avanco: uma volta a cada bloco, mais devagar que o eixo de verdade, como nas outras pecas. */
    private static final double TWIST = 2.0 * Math.PI;

    private final MovingPartRenderer<ScrewPistonBlockEntity> parts;

    public ScrewPistonRenderer(BlockEntityRendererProvider.Context context) {
        this.parts = new MovingPartRenderer<>(context);
    }

    @Override
    public int getViewDistance() {
        return parts.getViewDistance();
    }

    /** A haste pode estar a vista com o pistao fora da tela. */
    @Override
    public AABB getRenderBoundingBox(ScrewPistonBlockEntity piston) {
        Direction front = piston.getBlockState().getValue(MountBlock.FACING);
        return new AABB(piston.getBlockPos()).minmax(new AABB(piston.getBlockPos().relative(front, ScrewPistonBlock.MAX_EXTENSION)));
    }

    /** Quanto a haste esta para fora (blocos): onde a estrutura esta desenhada agora ou, sem ela, onde o bloco diz. */
    private static double extension(ScrewPistonBlockEntity piston, float partialTick) {
        BlockState state = piston.getBlockState();
        StructureEntity held = StructureTracker.heldBy(piston.getLevel(), piston.getBlockPos());
        if (held == null) {
            return state.getValue(ScrewPistonBlock.EXTENSION);
        }
        Direction front = state.getValue(MountBlock.FACING);
        BlockPos pos = piston.getBlockPos();
        // a estrutura nao gira: o bloco preso esta sempre a mesma distancia do centro de massa
        Vector3d from = new Vector3d(held.replica().rendered(partialTick).position()).sub(held.replica().mass().center()).sub(pos.getX(), pos.getY(), pos.getZ());
        return Math.clamp(from.dot(front.getStepX(), front.getStepY(), front.getStepZ()) - 1.0, 0.0, ScrewPistonBlock.MAX_EXTENSION);
    }

    @Override
    public void render(ScrewPistonBlockEntity piston, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        parts.render(piston, partialTick, poses, buffers, light, overlay);
        double out = extension(piston, partialTick);
        int outside = LevelRenderer.getLightColor(piston.getLevel(), piston.getBlockPos().relative(piston.getBlockState().getValue(MountBlock.FACING)));
        drawRod(piston.getBlockState(), out, poses, buffers, outside, overlay);
    }

    /** Cabeca e haste. @param out quanto estao para fora (blocos) */
    public static void drawRod(BlockState state, double out, PoseStack poses, MultiBufferSource buffers, int outside, int overlay) {
        poses.pushPose();
        PartDrawer.orient(poses, state);
        poses.pushPose();
        poses.translate(0.0, 0.0, -out);
        PartDrawer.model(HEAD, poses, buffers, 1.0F, 1.0F, 1.0F, outside, overlay);
        poses.popPose();
        for (double done = 0.0; done < out; done++) { // pedacos de um bloco, da cabeca para tras; o ultimo e o que falta
            poses.pushPose();
            poses.translate(0.5, 0.5, ROD_START - out + done);
            poses.mulPose(new Quaternionf().rotationZ((float) (out * TWIST % TWIST)));
            poses.scale(1.0F, 1.0F, (float) Math.min(1.0, out - done));
            poses.translate(-0.5, -0.5, 0.0);
            PartDrawer.model(ROD, poses, buffers, 1.0F, 1.0F, 1.0F, outside, overlay);
            poses.popPose();
        }
        poses.popPose();
    }
}
