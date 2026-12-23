package com.mechanica.client.render;

import com.mechanica.industrial.heavy.ArmGeometry;
import com.mechanica.industrial.heavy.ArmPose;
import com.mechanica.industrial.heavy.ExcavatorSize;
import com.mechanica.industrial.minecraft.ExcavatorBlockEntity;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Cabine que gira, lanca, braco e cacamba. */
public final class ExcavatorRenderer implements BlockEntityRenderer<ExcavatorBlockEntity> {
    /** Quanto a cacamba fecha ao cavar (rad). */
    private static final double CURL = 1.5;

    private final MovingPartRenderer<ExcavatorBlockEntity> shaft;

    public ExcavatorRenderer(BlockEntityRendererProvider.Context context) {
        this.shaft = new MovingPartRenderer<>(context);
    }

    @Override
    public int getViewDistance() {
        return shaft.getViewDistance();
    }

    @Override
    public boolean shouldRenderOffScreen(ExcavatorBlockEntity machine) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(ExcavatorBlockEntity machine) {
        return new AABB(machine.getBlockPos()).inflate(machine.size().boom() + machine.size().stick());
    }

    @Override
    public void render(ExcavatorBlockEntity machine, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        shaft.render(machine, partialTick, poses, buffers, light, overlay);
        ArmPose pose = machine.shownPose(partialTick);
        ExcavatorSize size = machine.size();
        ArmGeometry.Angles a = ArmGeometry.solve(pose.reach(), pose.height(), size.boom(), size.stick());
        ArmDrawing d = ArmDrawing.start(machine, poses, buffers, overlay);
        d.turn(Math.toRadians(-machine.getBlockState().getValue(MachineBlock.FACING).toYRot()) + pose.turn());
        d.part("excavator_cab", -0.5, 1.0, -0.5);
        d.move(0.0, ArmGeometry.SHOULDER, 0.0);
        d.raise(a.boom());
        d.beam("boom_section", 0, size.boom());
        d.move(0.0, 0.0, size.boom());
        d.part("arm_joint", -0.5, -0.5, -0.5);
        d.raise(a.stick() - a.boom());
        d.beam("stick_section", 0, size.stick());
        d.move(0.0, 0.0, size.stick());
        d.raise(-a.stick() + CURL * (pose.grip() - 0.5));
        d.part("excavator_bucket", -0.5, -1.0, -0.5);
        d.end();
    }
}
