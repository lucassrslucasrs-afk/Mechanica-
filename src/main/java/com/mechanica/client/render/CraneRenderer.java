package com.mechanica.client.render;

import com.mechanica.industrial.heavy.ArmPose;
import com.mechanica.industrial.heavy.CraneProgram;
import com.mechanica.industrial.minecraft.CraneBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Tudo que gira em cima do mastro, o cabo e a carga. O mastro sao blocos de verdade. */
public final class CraneRenderer implements BlockEntityRenderer<CraneBlockEntity> {
    private static final int COUNTER_JIB = 3;
    /** Altura do gancho acima da carga (m). */
    private static final double HOOK = 1.0;
    /** Do eixo da lanca ate onde o cabo sai do carrinho (m). */
    private static final double ROPE_START = 0.2;
    private static final double JIB_HEIGHT = 0.5;

    private final MovingPartRenderer<CraneBlockEntity> shaft;

    public CraneRenderer(BlockEntityRendererProvider.Context context) {
        this.shaft = new MovingPartRenderer<>(context);
    }

    @Override
    public int getViewDistance() {
        return shaft.getViewDistance();
    }

    @Override
    public boolean shouldRenderOffScreen(CraneBlockEntity crane) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(CraneBlockEntity crane) {
        int reach = CraneProgram.reach(crane.mast()) + 1;
        return new AABB(crane.getBlockPos()).inflate(reach, 0.0, reach).expandTowards(0.0, crane.mast() + 3.0, 0.0).expandTowards(0.0, -CraneProgram.MAX_DROP, 0.0);
    }

    @Override
    public void render(CraneBlockEntity crane, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        shaft.render(crane, partialTick, poses, buffers, light, overlay);
        if (crane.mast() < CraneProgram.MIN_MAST) {
            return; // ainda em obras
        }
        ArmPose pose = crane.shownPose(partialTick);
        ArmDrawing d = ArmDrawing.start(crane, poses, buffers, overlay);
        d.turn(pose.turn());
        d.move(0.0, crane.mast() + 1.0 + JIB_HEIGHT, 0.0);
        d.part("crane_head", -0.5, -0.5, -0.5);
        d.beam("jib_section", 0, CraneProgram.reach(crane.mast()) + 1);
        d.beam("jib_section", -COUNTER_JIB, 0);
        d.part("crane_weight", -0.5, -0.5, -COUNTER_JIB);
        d.move(0.0, 0.0, pose.reach());
        d.part("crane_trolley", -0.5, -0.5, -0.5);
        d.move(0.0, -ROPE_START, 0.0);
        double rope = Math.max(0.1, crane.mast() + 1.0 + JIB_HEIGHT - ROPE_START - pose.height() - HOOK);
        d.hanging("crane_rope", rope);
        d.move(0.0, -rope - HOOK, 0.0);
        d.part("crane_hook", -0.5, 0.0, -0.5);
        BlockState cargo = crane.cargoState();
        if (cargo != null) {
            d.turn(-pose.turn()); // a carga nao gira com a lanca: chega como vai ficar
            poses.translate(-0.5F, -1.0F, -0.5F);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(cargo, poses, buffers, d.light(), overlay);
            PartDrawer.drawAt(cargo, 0.0, poses, buffers, d.light(), overlay);
        }
        d.end();
    }
}
