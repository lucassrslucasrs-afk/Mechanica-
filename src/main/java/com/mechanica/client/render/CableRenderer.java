package com.mechanica.client.render;

import com.mechanica.api.network.Face;
import com.mechanica.electrical.grid.CableFlow;
import com.mechanica.electrical.minecraft.ElectricCableBlock;
import com.mechanica.electrical.minecraft.ElectricCableBlockEntity;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O que se mexe num cabo: os pulsos de energia, que andam no sentido da corrente, e as pontas que se ligam e se soltam. Cabo parado
 * nao desenha nada aqui: o modelo dele ja esta no mundo.
 */
public final class CableRenderer implements BlockEntityRenderer<ElectricCableBlockEntity> {
    /** Modelos feitos para o lado norte. */
    static final String PULSE = "cable_pulse";
    static final String RING = "cable_ring";
    static final String STUB = "cable_stub";
    private static final int VIEW_DISTANCE = 40;
    private static final double TICKS = 7.0;
    private static final double HALF = 0.5;
    /** Quanto a garra chega aberta antes de apertar. */
    private static final float OPEN = 0.45F;
    /** De onde a garra parte, do centro do bloco. */
    private static final double RING_START = 0.12;
    /** Por faixa de corrente: blocos por segundo, pulsos por bloco e cor. */
    private static final double[] SPEED = {0.0, 1.0, 1.8, 3.0, 5.0};
    private static final int[] PULSES = {0, 1, 1, 2, 2};
    private static final float[][] COLOR = {{}, {0.95F, 0.70F, 0.25F}, {1.0F, 0.84F, 0.35F}, {1.0F, 0.95F, 0.62F}, {1.0F, 0.28F, 0.14F}};

    public CableRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public boolean shouldRender(ElectricCableBlockEntity cable, Vec3 camera) {
        return (cable.flow() != CableFlow.NONE || moving(cable)) && BlockEntityRenderer.super.shouldRender(cable, camera);
    }

    /** Os plugues passam um pouco do bloco. */
    @Override
    public AABB getRenderBoundingBox(ElectricCableBlockEntity cable) {
        return new AABB(cable.getBlockPos()).inflate(0.25);
    }

    private static boolean moving(ElectricCableBlockEntity cable) {
        long now = cable.getLevel().getGameTime();
        for (Direction d : Direction.values()) {
            if (now - Math.max(cable.pluggedAt(d), cable.unpluggedAt(d)) <= TICKS) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void render(ElectricCableBlockEntity cable, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        double time = cable.getLevel().getGameTime() + (double) partialTick;
        for (Direction side : Direction.values()) {
            poses.pushPose();
            PartDrawer.turn(poses, side);
            if (ElectricCableBlock.linked(cable.getBlockState(), side)) {
                pulses(cable.flow(), LevelStructureView.toFace(side), time, poses, buffers, overlay);
                double done = (time - cable.pluggedAt(side)) / TICKS;
                if (done >= 0.0 && done < 1.0) {
                    ring(done, poses, buffers, light, overlay);
                }
            } else {
                double done = (time - cable.unpluggedAt(side)) / TICKS;
                if (done >= 0.0 && done < 1.0) { // o braco solto encolhe ate a caixa
                    poses.translate(0.0, 0.0, HALF);
                    poses.scale(1.0F, 1.0F, (float) (1.0 - done * done));
                    poses.translate(0.0, 0.0, -HALF);
                    PartDrawer.model(STUB, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
                }
            }
            poses.popPose();
        }
    }

    /** Todos os cabos usam o mesmo relogio: o pulso que sai de um bloco entra no seguinte sem salto. */
    private static void pulses(int flow, Face side, double time, PoseStack poses, MultiBufferSource buffers, int overlay) {
        int level = CableFlow.level(flow, side);
        for (int i = 0; i < PULSES[level]; i++) {
            double along = (time * SPEED[level] / 20.0 + (double) i / PULSES[level]) % 1.0; // 0 = entrou no bloco, 1 = saiu
            boolean out = CableFlow.outward(flow, side);
            if (out != along >= HALF) {
                continue;
            }
            poses.pushPose();
            poses.translate(0.0, 0.0, -Math.abs(along - HALF));
            PartDrawer.model(PULSE, poses, buffers, COLOR[level][0], COLOR[level][1], COLOR[level][2], LightTexture.FULL_BRIGHT, overlay);
            poses.popPose();
        }
    }

    /** A garra corre ate a ponta, aberta, e aperta no fim. */
    private static void ring(double done, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        double slide = Math.min(1.0, done / 0.7);
        float size = 1.0F + OPEN * (float) (1.0 - Math.max(0.0, (done - 0.7) / 0.3));
        poses.pushPose();
        poses.translate(HALF, HALF, -(RING_START + (HALF - RING_START) * slide * (2.0 - slide)));
        poses.scale(size, size, 1.0F);
        poses.translate(-HALF, -HALF, 0.0);
        PartDrawer.model(RING, poses, buffers, 1.0F, 1.0F, 1.0F, light, overlay);
        poses.popPose();
    }
}
