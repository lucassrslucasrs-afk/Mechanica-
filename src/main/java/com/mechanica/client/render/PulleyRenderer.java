package com.mechanica.client.render;

import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.PulleyBlockEntity;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.registry.Ids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Desenha a polia e, numa das duas pontas, a correia inteira. */
public final class PulleyRenderer implements BlockEntityRenderer<PulleyBlockEntity> {
    /** Medidas em blocos. */
    private static final float RADIUS = 6.0F / 16.0F;
    private static final float THICKNESS = 0.7F / 16.0F;
    private static final float HALF_WIDTH = 2.5F / 16.0F;
    /** Faixa da textura que a correia ocupa. */
    private static final float U0 = 5.0F / 16.0F;
    private static final float U1 = 10.0F / 16.0F;
    private static final float EDGE = 1.0F / 16.0F;
    private static final RenderType BELT = RenderType.entityCutoutNoCull(Ids.id("textures/block/drive_belt.png"));
    private static final RenderType CHAIN = RenderType.entityCutoutNoCull(Ids.id("textures/block/drive_chain.png"));

    private final MovingPartRenderer<PulleyBlockEntity> parts;

    public PulleyRenderer(BlockEntityRendererProvider.Context context) {
        this.parts = new MovingPartRenderer<>(context);
    }

    @Override
    public int getViewDistance() {
        return parts.getViewDistance();
    }

    /** A correia pode estar a vista com a polia fora da tela. */
    @Override
    public boolean shouldRenderOffScreen(PulleyBlockEntity pulley) {
        return pulley.draws();
    }

    @Override
    public AABB getRenderBoundingBox(PulleyBlockEntity pulley) {
        PulleyBlockEntity other = pulley.draws() ? pulley.partner() : null;
        AABB own = new AABB(pulley.getBlockPos());
        return other == null ? own : own.minmax(new AABB(other.getBlockPos()));
    }

    @Override
    public void render(PulleyBlockEntity pulley, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        parts.render(pulley, partialTick, poses, buffers, light, overlay);
        PulleyBlockEntity other = pulley.draws() ? pulley.partner() : null;
        if (other == null) {
            return;
        }
        Direction.Axis axis = pulley.getBlockState().getValue(AxisPartBlock.AXIS);
        // u, v e o eixo formam um sistema direito: girar no sentido positivo leva u para v
        Vector3f u = axis == Direction.Axis.X ? new Vector3f(0, 1, 0) : axis == Direction.Axis.Y ? new Vector3f(0, 0, 1) : new Vector3f(1, 0, 0);
        Vector3f v = axis == Direction.Axis.X ? new Vector3f(0, 0, 1) : axis == Direction.Axis.Y ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f w = new Vector3f(u).cross(v);
        BlockPos to = other.getBlockPos().subtract(pulley.getBlockPos());
        Vector3f far = new Vector3f(to.getX(), to.getY(), to.getZ());
        List<BeltLoop.Point> loop = BeltLoop.around(far.dot(u), far.dot(v), RADIUS);
        double total = loop.get(loop.size() - 1).along();
        float stretch = (float) (Math.max(1, Math.round(total)) / total); // a textura fecha a volta sem emenda
        double angle = MovingParts.SLOW * ClientMotion.of(pulley.getBlockPos()).shaft().angleAt(ClientMotion.time(partialTick));
        float scroll = (float) (angle * RADIUS * stretch % 1.0);
        int farLight = LevelRenderer.getLightColor(pulley.getLevel(), other.getBlockPos());

        poses.pushPose();
        poses.translate(0.5F, 0.5F, 0.5F);
        Ribbon ribbon = new Ribbon(buffers.getBuffer(pulley.kind() == BeltKind.CHAIN ? CHAIN : BELT), poses.last(), u, v, w, overlay);
        for (int i = 1; i < loop.size(); i++) {
            BeltLoop.Point a = loop.get(i - 1);
            BeltLoop.Point b = loop.get(i);
            float va = (float) a.along() * stretch + scroll;
            float vb = (float) b.along() * stretch + scroll;
            int la = a.x() == 0.0 && a.y() == 0.0 ? light : farLight;
            int lb = b.x() == 0.0 && b.y() == 0.0 ? light : farLight;
            float outer = RADIUS + THICKNESS;
            ribbon.quad(a, b, outer, -HALF_WIDTH, U0, outer, HALF_WIDTH, U1, va, vb, la, lb, 1.0F, 0.0F);
            ribbon.quad(a, b, RADIUS, -HALF_WIDTH, U0, RADIUS, HALF_WIDTH, U1, va, vb, la, lb, -1.0F, 0.0F);
            ribbon.quad(a, b, RADIUS, -HALF_WIDTH, U0, outer, -HALF_WIDTH, U0 + EDGE, va, vb, la, lb, 0.0F, -1.0F);
            ribbon.quad(a, b, RADIUS, HALF_WIDTH, U0, outer, HALF_WIDTH, U0 + EDGE, va, vb, la, lb, 0.0F, 1.0F);
        }
        poses.popPose();
    }

    /** Escreve faixas que seguem o contorno. */
    private record Ribbon(VertexConsumer out, PoseStack.Pose pose, Vector3f u, Vector3f v, Vector3f w, int overlay) {
        /**
         * Face entre dois pontos do contorno e duas beiradas, cada uma com raio, distancia lateral e coordenada na textura.
         *
         * @param outward parte da direcao da face que segue a normal do contorno
         * @param sideways parte que segue o eixo
         */
        private void quad(BeltLoop.Point a, BeltLoop.Point b, float r0, float side0, float u0, float r1, float side1, float u1,
                          float va, float vb, int la, int lb, float outward, float sideways) {
            vertex(a, r0, side0, u0, va, la, outward, sideways);
            vertex(b, r0, side0, u0, vb, lb, outward, sideways);
            vertex(b, r1, side1, u1, vb, lb, outward, sideways);
            vertex(a, r1, side1, u1, va, la, outward, sideways);
        }

        private void vertex(BeltLoop.Point p, float radius, float side, float textureU, float textureV, int light, float outward, float sideways) {
            Vector3f at = place((float) (p.x() + radius * p.normalX()), (float) (p.y() + radius * p.normalY()), side);
            Vector3f normal = place(outward * (float) p.normalX(), outward * (float) p.normalY(), sideways);
            out.addVertex(pose, at.x, at.y, at.z).setColor(-1).setUv(textureU, textureV).setOverlay(overlay).setLight(light)
                    .setNormal(pose, normal.x, normal.y, normal.z);
        }

        private Vector3f place(float x, float y, float z) {
            return new Vector3f(u).mul(x).add(new Vector3f(v).mul(y)).add(new Vector3f(w).mul(z));
        }
    }
}
