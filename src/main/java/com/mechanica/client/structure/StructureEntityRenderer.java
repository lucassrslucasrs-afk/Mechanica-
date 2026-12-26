package com.mechanica.client.structure;

import com.mechanica.client.render.LinkDrawer;
import com.mechanica.client.render.PartDrawer;
import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.StructureReplica;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3dc;

/** Desenha os blocos visiveis de uma estrutura com os modelos do proprio jogo, na pose suavizada. */
public final class StructureEntityRenderer extends EntityRenderer<StructureEntity> {
    /** Altura da tampa na celula. */
    private static final double LID = 0.95;

    private final Map<StructureEntity, StructureMesh> meshes = new WeakHashMap<>();

    public StructureEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(StructureEntity entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        StructureReplica replica = entity.replica();
        if (replica == null) {
            return; // os blocos ainda nao chegaram
        }
        // o jogo ja levou a origem ao centro de massa interpolado; falta girar e voltar ao canto da grade
        BodyState pose = replica.rendered(partialTick);
        Quaterniond q = pose.orientation();
        Vector3dc center = replica.mass().center();
        poses.pushPose();
        poses.mulPose(new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w));
        StructureMesh mesh = meshes.get(entity);
        if (mesh == null || !mesh.fits(entity.visibleBlocks())) {
            mesh = new StructureMesh(entity.visibleBlocks());
            meshes.put(entity, mesh);
        }
        double distance = Math.max(0.0, Math.sqrt(entityRenderDispatcher.distanceToSqr(entity)) - replica.halfExtents().length());
        mesh.draw(center, poses, buffers, light, distance);
        for (StructureEntity.VisibleBlock b : mesh.moving()) {
            poses.pushPose();
            poses.translate(b.pos().x() - center.x(), b.pos().y() - center.y(), b.pos().z() - center.z());
            PartDrawer.drawAt(b.state(), (b.pos().x() + b.pos().y() + b.pos().z()) % 2 != 0, entity.motions().angle(b.part(), partialTick),
                    entity.motions().angle(b.turn(), partialTick), entity.motions().angle(b.spring(), partialTick), poses, buffers, light, OverlayTexture.NO_OVERLAY, distance);
            poses.popPose();
        }
        for (StructureEntity.VisibleBelt b : entity.belts()) {
            poses.pushPose();
            poses.translate(b.from().x() - center.x(), b.from().y() - center.y(), b.from().z() - center.z());
            Vec3i to = new Vec3i(b.to().x() - b.from().x(), b.to().y() - b.from().y(), b.to().z() - b.from().z());
            LinkDrawer.draw(b.kind(), b.state(), b.other(), to, entity.motions().angle(b.part(), partialTick), poses, buffers, light, light, OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
        hold(entity.hold(), center, poses, buffers);
        poses.popPose();
        super.render(entity, yaw, partialTick, poses, buffers, light);
    }

    /** Tampa invisivel na boca do casco: o jogo desenha a agua depois, e ela nao passa por onde a tampa esta. O mesmo truque do bote. */
    private static void hold(List<GridPos> cells, Vector3dc center, PoseStack poses, MultiBufferSource buffers) {
        if (cells.isEmpty()) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.waterMask());
        PoseStack.Pose pose = poses.last();
        for (GridPos p : cells) {
            float x = (float) (p.x() - center.x());
            float y = (float) (p.y() + LID - center.y());
            float z = (float) (p.z() - center.z());
            out.addVertex(pose, x, y, z);
            out.addVertex(pose, x, y, z + 1.0F);
            out.addVertex(pose, x + 1.0F, y, z + 1.0F);
            out.addVertex(pose, x + 1.0F, y, z);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(StructureEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
